package com.ironlogic.dropzone.transfer

import android.content.ContentValues
import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.math.BigInteger
import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.Date
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import javax.security.auth.x500.X500Principal

data class PeerDevice(
    val id: String,
    val name: String,
    val address: InetAddress,
    val port: Int,
    val fingerprint: String,
    val serviceInstance: String
)

data class IncomingFile(
    val name: String,
    val sizeBytes: Long
)

data class IncomingTransferOffer(
    val id: String,
    val senderName: String,
    val files: List<IncomingFile>
)

data class TransferProgress(
    val message: String,
    val bytesDone: Long,
    val totalBytes: Long
) {
    val fraction: Float
        get() = if (totalBytes <= 0L) 0f else (bytesDone.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
}

class LanTransferService(
    context: Context,
    private val listener: Listener
) {
    interface Listener {
        fun onDevicesChanged(devices: List<PeerDevice>)
        fun onIncomingOffer(offer: IncomingTransferOffer)
        fun onProgress(progress: TransferProgress)
        fun onFinished(message: String)
        fun onError(message: String)
    }

    companion object {
        private const val SERVICE_TYPE = "_dropzone._tcp."
        private const val PROTOCOL_MAGIC = "DROPZONE-LAN-2"
        private const val KEY_ALIAS = "dropzone_local_tls_identity"
        private const val MAX_FILES = 128
        private const val MAX_FILE_BYTES = 20L * 1024L * 1024L * 1024L
        private const val CHUNK_BYTES = 1024 * 1024
        private const val DECISION_TIMEOUT_SECONDS = 90L
    }

    private val appContext = context.applicationContext
    private val nsd = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val io = Executors.newCachedThreadPool()
    private val deviceId: String
    val localDeviceName: String
    private val deviceFingerprint: String
    private val sendInProgress = java.util.concurrent.atomic.AtomicBoolean(false)

    @Volatile private var started = false
    @Volatile private var multicastLock: WifiManager.MulticastLock? = null
    @Volatile private var serverSocket: SSLServerSocket? = null
    @Volatile private var registrationListener: NsdManager.RegistrationListener? = null
    @Volatile private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val peers = linkedMapOf<String, PeerDevice>()
    private val peerLock = Any()
    private val offerLock = Any()
    private var pendingDecision: PendingDecision? = null

    private data class FileDescriptor(val name: String, val size: Long)
    private class PendingDecision(val id: String) {
        val latch = CountDownLatch(1)
        @Volatile var accepted = false
    }

    init {
        val preferences = appContext.getSharedPreferences("dropzone_identity", Context.MODE_PRIVATE)
        deviceId = preferences.getString("device_id", null) ?: UUID.randomUUID().toString().replace("-", "").also {
            preferences.edit().putString("device_id", it).apply()
        }
        val model = Build.MODEL.orEmpty().replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "Android" }
        localDeviceName = preferences.getString("device_name", null) ?: ("Dropzone-" + model.take(20)).also {
            preferences.edit().putString("device_name", it).apply()
        }
        deviceFingerprint = loadOrCreateTlsIdentity()
    }

    fun start() {
        if (started) return
        started = true
        acquireMulticastLock()
        startDiscovery()
        io.execute {
            try {
                val context = loadServerTlsContext()
                val server = context.serverSocketFactory.createServerSocket(0) as SSLServerSocket
                server.reuseAddress = true
                server.needClientAuth = true
                serverSocket = server
                registerService(server.localPort)
                while (started) {
                    try {
                        val socket = server.accept() as SSLSocket
                        io.execute { handleIncomingConnection(socket) }
                    } catch (e: IOException) {
                        if (started) postError("Local receiving service stopped: " + (e.message ?: "network error"))
                        break
                    }
                }
            } catch (e: Exception) {
                if (started) postError("Could not start local receiving: " + (e.message ?: e.javaClass.simpleName))
            }
        }
    }

    fun stop() {
        if (!started) return
        started = false
        try {
            discoveryListener?.let { nsd.stopServiceDiscovery(it) }
        } catch (_: Exception) {
        }
        discoveryListener = null
        try {
            registrationListener?.let { nsd.unregisterService(it) }
        } catch (_: Exception) {
        }
        registrationListener = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        try {
            multicastLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        multicastLock = null
        synchronized(peerLock) {
            peers.clear()
        }
        synchronized(offerLock) {
            pendingDecision?.latch?.countDown()
            pendingDecision = null
        }
        postDevices()
    }

    fun respondToIncoming(offerId: String, accept: Boolean) {
        synchronized(offerLock) {
            val pending = pendingDecision
            if (pending != null && pending.id == offerId) {
                pending.accepted = accept
                pending.latch.countDown()
            }
        }
    }

    fun sendFiles(peer: PeerDevice, uris: List<Uri>) {
        if (uris.isEmpty()) {
            postError("Choose at least one file first.")
            return
        }
        if (!sendInProgress.compareAndSet(false, true)) {
            postError("Another outgoing transfer is already in progress.")
            return
        }
        io.execute {
            try {
                val descriptors = uris.map { describeUri(it) }
                if (descriptors.size > MAX_FILES) throw IOException("A single transfer can contain at most " + MAX_FILES + " files.")
                val total = descriptors.sumOf { it.size }
                if (descriptors.any { it.size < 0L || it.size > MAX_FILE_BYTES }) {
                    throw IOException("A selected file is too large or has an unknown size.")
                }

                postProgress("Connecting to " + peer.name, 0L, total)
                val clientContext = createPinnedClientContext(peer.fingerprint)
                val socket = clientContext.socketFactory.createSocket() as SSLSocket
                socket.connect(InetSocketAddress(peer.address, peer.port), 12_000)
                socket.soTimeout = 90_000
                socket.use { tlsSocket ->
                    tlsSocket.startHandshake()
                    val input = DataInputStream(BufferedInputStream(tlsSocket.inputStream))
                    val output = DataOutputStream(BufferedOutputStream(tlsSocket.outputStream))
                    output.writeUTF(PROTOCOL_MAGIC)
                    output.writeUTF(localDeviceName)
                    output.writeInt(descriptors.size)
                    descriptors.forEach {
                        output.writeUTF(it.name)
                        output.writeLong(it.size)
                    }
                    output.flush()

                    if (!input.readBoolean()) throw IOException("The receiving device declined or timed out.")
                    var transferred = 0L
                    uris.forEachIndexed { index, uri ->
                        val descriptor = descriptors[index]
                        postProgress("Sending " + descriptor.name, transferred, total)
                        val digest = MessageDigest.getInstance("SHA-256")
                        appContext.contentResolver.openInputStream(uri)?.use { source ->
                            val buffer = ByteArray(CHUNK_BYTES)
                            var remaining = descriptor.size
                            while (remaining > 0L) {
                                val requested = minOf(buffer.size.toLong(), remaining).toInt()
                                val count = source.read(buffer, 0, requested)
                                if (count < 0) throw IOException("The source file ended before the advertised size.")
                                if (count == 0) continue
                                output.write(buffer, 0, count)
                                digest.update(buffer, 0, count)
                                remaining -= count.toLong()
                                transferred += count.toLong()
                                postProgress("Sending " + descriptor.name, transferred, total)
                            }
                        } ?: throw IOException("Could not open " + descriptor.name)
                        output.write(digest.digest())
                        output.flush()
                        if (!input.readBoolean()) throw IOException("Integrity verification failed for " + descriptor.name)
                    }
                    postFinished("Sent " + descriptors.size + " file(s) to " + peer.name)
                }
            } catch (e: Exception) {
                postError("Transfer failed: " + (e.message ?: e.javaClass.simpleName))
            } finally {
                sendInProgress.set(false)
            }
        }
    }

    private fun describeUri(uri: Uri): FileDescriptor {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "shared-file"
        var size = -1L
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
        val safeName = name.replace(Regex("[\\\\/\\u0000-\\u001F]"), "_").take(180).ifBlank { "shared-file" }
        if (size < 0L) throw IOException("Could not determine the size of " + safeName)
        return FileDescriptor(safeName, size)
    }

    @Suppress("DEPRECATION")
    private fun acquireMulticastLock() {
        try {
            val wifi = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val lock = wifi.createMulticastLock("Dropzone-mDNS")
            lock.setReferenceCounted(false)
            if (!lock.isHeld) lock.acquire()
            multicastLock = lock
        } catch (e: Exception) {
            postError("Multicast discovery support is unavailable: " + (e.message ?: "unknown error"))
        }
    }

    private fun startDiscovery() {
        val discovery = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                postError("Device discovery could not start (code " + errorCode + ").")
                try { nsd.stopServiceDiscovery(this) } catch (_: Exception) {}
            }
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!started || !serviceInfo.serviceName.startsWith("Dropzone")) return
                try {
                    nsd.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                            Unit
                        }
                        override fun onServiceResolved(info: NsdServiceInfo) {
                            if (!started) return
                            val attributes = info.attributes
                            val remoteId = attributes["uid"]?.toString(Charsets.UTF_8) ?: info.serviceName
                            if (remoteId == deviceId) return
                            val fingerprint = attributes["fp"]?.toString(Charsets.UTF_8)?.lowercase().orEmpty()
                            val name = attributes["name"]?.toString(Charsets.UTF_8) ?: info.serviceName
                            val address = info.host
                            if (address == null || info.port <= 0 || fingerprint.length != 64) return
                            val peer = PeerDevice(remoteId, name, address, info.port, fingerprint, info.serviceName)
                            synchronized(peerLock) { peers[remoteId] = peer }
                            postDevices()
                        }
                    })
                } catch (_: Exception) {
                    Unit
                }
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                synchronized(peerLock) {
                    val key = peers.entries.firstOrNull { it.value.serviceInstance == serviceInfo.serviceName }?.key
                    if (key != null) peers.remove(key)
                }
                postDevices()
            }
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                try { nsd.stopServiceDiscovery(this) } catch (_: Exception) {}
            }
        }
        discoveryListener = discovery
        try {
            nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discovery)
        } catch (e: Exception) {
            postError("Could not scan the local network: " + (e.message ?: "unknown error"))
        }
    }

    private fun registerService(port: Int) {
        val info = NsdServiceInfo().apply {
            serviceName = "Dropzone-" + deviceId.take(8)
            serviceType = SERVICE_TYPE
            setPort(port)
            setAttribute("uid", deviceId)
            setAttribute("name", localDeviceName)
            setAttribute("fp", deviceFingerprint)
        }
        val registration = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                postError("Could not advertise this device (code " + errorCode + ").")
            }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                postError("Could not stop advertising this device (code " + errorCode + ").")
            }
        }
        registrationListener = registration
        try {
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, registration)
        } catch (e: Exception) {
            postError("Could not advertise this device: " + (e.message ?: "unknown error"))
        }
    }

    private fun handleIncomingConnection(socket: SSLSocket) {
        socket.use { tlsSocket ->
            try {
                tlsSocket.soTimeout = 90_000
                tlsSocket.startHandshake()
                val authenticatedCertificate = tlsSocket.session.peerCertificates
                    .firstOrNull() as? X509Certificate
                    ?: throw IOException("The sending device did not prove its Dropzone identity.")
                val authenticatedFingerprint = certificateFingerprint(authenticatedCertificate)
                val authenticatedPeer = synchronized(peerLock) {
                    peers.values.firstOrNull {
                        it.fingerprint.equals(authenticatedFingerprint, ignoreCase = true)
                    }
                } ?: throw IOException("The sending device is no longer a discovered Dropzone peer.")
                val input = DataInputStream(BufferedInputStream(tlsSocket.inputStream))
                val output = DataOutputStream(BufferedOutputStream(tlsSocket.outputStream))
                if (input.readUTF() != PROTOCOL_MAGIC) throw IOException("Unsupported Dropzone transfer protocol.")
                input.readUTF() // Ignore the untrusted name in the payload; use the discovered device identity.
                val senderName = authenticatedPeer.name.take(80)
                val count = input.readInt()
                if (count !in 1..MAX_FILES) throw IOException("Invalid file count.")
                val descriptors = ArrayList<FileDescriptor>(count)
                repeat(count) {
                    val name = input.readUTF().replace(Regex("[\\\\/\\u0000-\\u001F]"), "_").take(180).ifBlank { "received-file" }
                    val size = input.readLong()
                    if (size < 0L || size > MAX_FILE_BYTES) throw IOException("Invalid file size.")
                    descriptors.add(FileDescriptor(name, size))
                }

                val offerId = UUID.randomUUID().toString()
                val decision = PendingDecision(offerId)
                synchronized(offerLock) {
                    if (pendingDecision != null) {
                        output.writeBoolean(false)
                        output.flush()
                        return
                    }
                    pendingDecision = decision
                }
                val offer = IncomingTransferOffer(
                    offerId,
                    senderName,
                    descriptors.map { IncomingFile(it.name, it.size) }
                )
                mainHandler.post { listener.onIncomingOffer(offer) }
                val approved = decision.latch.await(DECISION_TIMEOUT_SECONDS, TimeUnit.SECONDS) && decision.accepted
                synchronized(offerLock) {
                    if (pendingDecision?.id == offerId) pendingDecision = null
                }
                output.writeBoolean(approved)
                output.flush()
                if (!approved) return

                val total = descriptors.sumOf { it.size }
                var received = 0L
                descriptors.forEach { descriptor ->
                    val temp = File.createTempFile("dropzone-", ".part", appContext.cacheDir)
                    try {
                        val digest = MessageDigest.getInstance("SHA-256")
                        FileOutputStream(temp).use { fileOut ->
                            val buffer = ByteArray(CHUNK_BYTES)
                            var remaining = descriptor.size
                            while (remaining > 0L) {
                                val requested = minOf(buffer.size.toLong(), remaining).toInt()
                                input.readFully(buffer, 0, requested)
                                fileOut.write(buffer, 0, requested)
                                digest.update(buffer, 0, requested)
                                remaining -= requested.toLong()
                                received += requested.toLong()
                                postProgress("Receiving " + descriptor.name, received, total)
                            }
                        }
                        val expectedDigest = ByteArray(32)
                        input.readFully(expectedDigest)
                        val valid = MessageDigest.isEqual(expectedDigest, digest.digest())
                        if (!valid) {
                            output.writeBoolean(false)
                            output.flush()
                            throw IOException("File integrity check failed for " + descriptor.name)
                        }
                        saveToDownloads(temp, descriptor.name)
                        output.writeBoolean(true)
                        output.flush()
                    } finally {
                        temp.delete()
                    }
                }
                postFinished("Received " + descriptors.size + " file(s) from " + senderName)
            } catch (e: Exception) {
                postError("Incoming transfer failed: " + (e.message ?: e.javaClass.simpleName))
            }
        }
    }

    private fun saveToDownloads(source: File, displayName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Dropzone")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = appContext.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create the received file in Downloads.")
            try {
                appContext.contentResolver.openOutputStream(uri, "w")?.use { output ->
                    FileInputStream(source).use { input -> input.copyTo(output, CHUNK_BYTES) }
                } ?: throw IOException("Could not write the received file.")
                val completed = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                appContext.contentResolver.update(uri, completed, null, null)
            } catch (e: Exception) {
                appContext.contentResolver.delete(uri, null, null)
                throw e
            }
        } else {
            val folder = File(appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Dropzone")
            if (!folder.exists() && !folder.mkdirs()) throw IOException("Could not create the received files folder.")
            val cleanName = displayName.ifBlank { "received-file" }
            var destination = File(folder, cleanName)
            var suffix = 1
            while (destination.exists()) {
                val base = cleanName.substringBeforeLast('.', cleanName)
                val extension = cleanName.substringAfterLast('.', "")
                val nextName = if (extension.isBlank()) base + " (" + suffix + ")" else base + " (" + suffix + ")." + extension
                destination = File(folder, nextName)
                suffix++
            }
            FileInputStream(source).use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output, CHUNK_BYTES) }
            }
        }
    }

    private fun loadOrCreateTlsIdentity(): String {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            val now = System.currentTimeMillis()
            val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(2048)
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_PKCS1)
                .setCertificateSubject(X500Principal("CN=Dropzone Device"))
                .setCertificateSerialNumber(BigInteger.valueOf(now))
                .setCertificateNotBefore(Date(now - 60_000L))
                .setCertificateNotAfter(Date(now + 10L * 365L * 24L * 60L * 60L * 1000L))
                .build()
            generator.initialize(spec)
            generator.generateKeyPair()
        }
        val certificate = keyStore.getCertificate(KEY_ALIAS) as X509Certificate
        return certificateFingerprint(certificate)
    }

    private fun createLocalKeyManagers(): Array<javax.net.ssl.KeyManager> {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
        factory.init(keyStore, null)
        return factory.keyManagers
    }

    private fun certificateFingerprint(certificate: X509Certificate): String =
        MessageDigest.getInstance("SHA-256")
            .digest(certificate.encoded)
            .joinToString("") { byte -> "%02x".format(byte) }

    private fun loadServerTlsContext(): SSLContext {
        val trustManager = object : X509TrustManager {
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()

            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {
                if (chain.isEmpty()) {
                    throw CertificateException("The sending device did not provide a certificate.")
                }
                val fingerprint = certificateFingerprint(chain[0])
                val isDiscoveredPeer = synchronized(peerLock) {
                    peers.values.any { it.fingerprint.equals(fingerprint, ignoreCase = true) }
                }
                if (!isDiscoveredPeer) {
                    throw CertificateException("The sending device is not a currently discovered Dropzone peer.")
                }
            }

            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                throw CertificateException("This device only accepts incoming client certificates.")
            }
        }
        return SSLContext.getInstance("TLS").apply {
            init(createLocalKeyManagers(), arrayOf<TrustManager>(trustManager), SecureRandom())
        }
    }

    private fun createPinnedClientContext(expectedFingerprint: String): SSLContext {
        val trustManager = object : X509TrustManager {
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {
                throw CertificateException("Client certificates are not accepted.")
            }
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                if (chain.isEmpty()) throw CertificateException("The remote device did not provide a certificate.")
                val actual = certificateFingerprint(chain[0])
                if (!actual.equals(expectedFingerprint, ignoreCase = true)) {
                    throw CertificateException("The selected device identity could not be verified.")
                }
            }
        }
        return SSLContext.getInstance("TLS").apply {
            init(createLocalKeyManagers(), arrayOf<TrustManager>(trustManager), SecureRandom())
        }
    }

    private fun postDevices() {
        val snapshot = synchronized(peerLock) { peers.values.toList() }
        mainHandler.post { listener.onDevicesChanged(snapshot) }
    }

    private fun postProgress(message: String, done: Long, total: Long) {
        mainHandler.post { listener.onProgress(TransferProgress(message, done, total)) }
    }

    private fun postFinished(message: String) {
        mainHandler.post { listener.onFinished(message) }
    }

    private fun postError(message: String) {
        mainHandler.post { listener.onError(message) }
    }
}
