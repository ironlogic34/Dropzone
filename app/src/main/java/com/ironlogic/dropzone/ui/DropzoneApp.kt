package com.ironlogic.dropzone.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironlogic.dropzone.ui.components.GlassPanel
import com.ironlogic.dropzone.ui.components.NavigationIsland
import com.ironlogic.dropzone.transfer.IncomingTransferOffer
import com.ironlogic.dropzone.transfer.LanTransferService
import com.ironlogic.dropzone.transfer.PeerDevice
import com.ironlogic.dropzone.transfer.TransferProgress

enum class AppSection(val label: String) {
    NEARBY("Nearby"),
    TRANSFERS("Transfers"),
    SETTINGS("Settings")
}

data class AppearancePrefs(
    val background: String = "Liquid",
    val palette: String = "Ocean",
    val glass: String = "Auto",
    val density: Float = 0.62f,
    val motion: String = "Smooth",
    val touch: String = "Glow",
    val transition: String = "Slide",
    val splash: String = "Classic",
    val accent: String = "Cyan",
    val cornerRadius: Float = 24f,
    val ambientGlow: Boolean = true,
    val haptics: Boolean = true,
    val navLabels: String = "Selected only",
    val navMarker: String = "Pill"
) {
    fun save(context: Context) {
        context.getSharedPreferences("dropzone_appearance", Context.MODE_PRIVATE)
            .edit()
            .putString("background", background)
            .putString("palette", palette)
            .putString("glass", glass)
            .putFloat("density", density)
            .putString("motion", motion)
            .putString("touch", touch)
            .putString("transition", transition)
            .putString("splash", splash)
            .putString("accent", accent)
            .putFloat("cornerRadius", cornerRadius)
            .putBoolean("ambientGlow", ambientGlow)
            .putBoolean("haptics", haptics)
            .putString("navLabels", navLabels)
            .putString("navMarker", navMarker)
            .apply()
    }

    companion object {
        fun load(context: Context): AppearancePrefs {
            val p = context.getSharedPreferences("dropzone_appearance", Context.MODE_PRIVATE)
            return AppearancePrefs(
                background = p.getString("background", "Liquid") ?: "Liquid",
                palette = p.getString("palette", "Ocean") ?: "Ocean",
                glass = p.getString("glass", "Auto") ?: "Auto",
                density = p.getFloat("density", 0.62f),
                motion = p.getString("motion", "Smooth") ?: "Smooth",
                touch = p.getString("touch", "Glow") ?: "Glow",
                transition = p.getString("transition", "Slide") ?: "Slide",
                splash = p.getString("splash", "Classic") ?: "Classic",
                accent = p.getString("accent", "Cyan") ?: "Cyan",
                cornerRadius = p.getFloat("cornerRadius", 24f),
                ambientGlow = p.getBoolean("ambientGlow", true),
                haptics = p.getBoolean("haptics", true),
                navLabels = p.getString("navLabels", "Selected only") ?: "Selected only",
                navMarker = p.getString("navMarker", "Pill") ?: "Pill"
            )
        }
    }
}

@Composable
fun DropzoneApp() {
    val context = LocalContext.current
    var section by remember { mutableStateOf(AppSection.NEARBY) }
    var prefs by remember { mutableStateOf(AppearancePrefs.load(context)) }
    var selectedFiles by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        selectedFiles = uris
        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // The picker grant remains valid for this app session even if it is not persistable.
            }
        }
    }

    var discoveredDevices by remember { mutableStateOf<List<PeerDevice>>(emptyList()) }
    var selectedDeviceId by remember { mutableStateOf<String?>(null) }
    var transferProgress by remember { mutableStateOf<TransferProgress?>(null) }
    var transferMessage by remember { mutableStateOf<String?>(null) }
    var incomingOffer by remember { mutableStateOf<IncomingTransferOffer?>(null) }

    val transferService = remember(context) {
        LanTransferService(context, object : LanTransferService.Listener {
            override fun onDevicesChanged(devices: List<PeerDevice>) {
                discoveredDevices = devices
            }
            override fun onIncomingOffer(offer: IncomingTransferOffer) {
                incomingOffer = offer
            }
            override fun onProgress(progress: TransferProgress) {
                transferProgress = progress
                transferMessage = progress.message
            }
            override fun onFinished(message: String) {
                transferProgress = null
                transferMessage = message
            }
            override fun onError(message: String) {
                transferProgress = null
                transferMessage = message
            }
        })
    }
    DisposableEffect(transferService) {
        transferService.start()
        onDispose { transferService.stop() }
    }
    val selectedPeer = discoveredDevices.firstOrNull { it.id == selectedDeviceId }

    val names = selectedFiles.mapIndexed { index, uri ->
        uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Selected file " + (index + 1)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush(prefs))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Header()
            Spacer(Modifier.height(14.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (maxWidth >= 840.dp) {
                    TabletWorkspace(
                        section = section,
                        prefs = prefs,
                        onPrefsChange = {
                            prefs = it
                            it.save(context)
                        },
                        selectedFiles = names,
                        devices = discoveredDevices,
                        selectedDeviceId = selectedDeviceId,
                        onSelectDevice = { selectedDeviceId = it },
                        onSendFiles = { selectedPeer?.let { peer -> transferService.sendFiles(peer, selectedFiles) } },
                        transferProgress = transferProgress,
                        transferMessage = transferMessage,
                        onPickFiles = { picker.launch(arrayOf("*/*")) }
                    )
                } else if (maxWidth >= 600.dp && maxHeight > maxWidth) {
                    TabletPortraitWorkspace(
                        section = section,
                        prefs = prefs,
                        onPrefsChange = {
                            prefs = it
                            it.save(context)
                        },
                        selectedFiles = names,
                        devices = discoveredDevices,
                        selectedDeviceId = selectedDeviceId,
                        onSelectDevice = { selectedDeviceId = it },
                        onSendFiles = { selectedPeer?.let { peer -> transferService.sendFiles(peer, selectedFiles) } },
                        transferProgress = transferProgress,
                        transferMessage = transferMessage,
                        onPickFiles = { picker.launch(arrayOf("*/*")) }
                    )
                } else {
                    PhoneWorkspace(
                        section = section,
                        prefs = prefs,
                        onPrefsChange = {
                            prefs = it
                            it.save(context)
                        },
                        selectedFiles = names,
                        devices = discoveredDevices,
                        selectedDeviceId = selectedDeviceId,
                        onSelectDevice = { selectedDeviceId = it },
                        onSendFiles = { selectedPeer?.let { peer -> transferService.sendFiles(peer, selectedFiles) } },
                        transferProgress = transferProgress,
                        transferMessage = transferMessage,
                        onPickFiles = { picker.launch(arrayOf("*/*")) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            NavigationIsland(
                selected = section,
                onSelect = { section = it },
                labelMode = prefs.navLabels,
                markerMode = prefs.navMarker,
                cornerRadius = prefs.cornerRadius,
                glassEnabled = prefs.glass != "Off"
            )
            Spacer(Modifier.height(5.dp))
        }
        incomingOffer?.let { offer ->
            AlertDialog(
                onDismissRequest = {
                    transferService.respondToIncoming(offer.id, false)
                    incomingOffer = null
                },
                title = { Text("Incoming transfer request") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(offer.senderName + " wants to send " + offer.files.size + " file(s).")
                        offer.files.forEach { file ->
                            Text(
                                file.name + " · " + formatBytes(file.sizeBytes),
                                color = Color(0xFFB4C3D8),
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            "The connection is encrypted. Accept only if you recognize this device.",
                            color = Color(0xFF91DFFF),
                            fontSize = 12.sp
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        transferService.respondToIncoming(offer.id, true)
                        incomingOffer = null
                    }) { Text("Accept") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        transferService.respondToIncoming(offer.id, false)
                        incomingOffer = null
                    }) { Text("Decline") }
                }
            )
        }
    }
}

@Composable
private fun TransferProgressLine(progress: TransferProgress) {
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction.coerceIn(0f, 1f),
        label = "dropzone-transfer-progress"
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(progress.message, color = Color(0xFF91DFFF), fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text((progress.fraction * 100).toInt().toString() + "%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .background(Color(0xFF55C6EE), CircleShape)
            )
        }
        Text(
            formatBytes(progress.bytesDone) + " / " + formatBytes(progress.totalBytes),
            color = Color(0xFFB4C3D8),
            fontSize = 10.sp
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return bytes.toString() + " B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = "B"
    for (candidate in units) {
        value /= 1024.0
        unit = candidate
        if (value < 1024.0) break
    }
    return String.format(java.util.Locale.US, "%.1f %s", value, unit)
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp, start = 3.dp, end = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Dropzone", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Your devices. Your files. Direct.", color = Color(0xFFB5C5DA), fontSize = 12.sp)
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0x5530D6A0))
                .border(1.dp, Color(0x6630D6A0), CircleShape)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(7.dp).background(Color(0xFF68E0B0), CircleShape))
            Text("LOCAL-FIRST", color = Color(0xFFB6F2D9), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PhoneWorkspace(
    section: AppSection,
    prefs: AppearancePrefs,
    onPrefsChange: (AppearancePrefs) -> Unit,
    selectedFiles: List<String>,
    devices: List<PeerDevice>,
    selectedDeviceId: String?,
    onSelectDevice: (String) -> Unit,
    onSendFiles: () -> Unit,
    transferProgress: TransferProgress?,
    transferMessage: String?,
    onPickFiles: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        when (section) {
            AppSection.NEARBY -> NearbyPhone(selectedFiles, onPickFiles, devices, selectedDeviceId, onSelectDevice, onSendFiles, transferProgress, transferMessage)
            AppSection.TRANSFERS -> TransfersPhone(selectedFiles, transferMessage, transferProgress)
            AppSection.SETTINGS -> {
                SettingsControls(prefs, onPrefsChange)
                AppearancePreview(prefs)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun NearbyPhone(
    selectedFiles: List<String>,
    onPickFiles: () -> Unit,
    devices: List<PeerDevice>,
    selectedDeviceId: String?,
    onSelectDevice: (String) -> Unit,
    onSendFiles: () -> Unit,
    transferProgress: TransferProgress?,
    transferMessage: String?
) {
    GlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.WifiTethering, null, tint = Color(0xFF83D9FF))
            Spacer(Modifier.width(9.dp))
            Text("Nearby devices", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Find devices connected to the same local network.",
            color = Color(0xFFB4C3D8),
            fontSize = 13.sp
        )
        Spacer(Modifier.height(18.dp))
        Text(
            if (devices.isEmpty()) "Scanning this Wi-Fi network…" else devices.size.toString() + " device(s) found",
            color = Color(0xFF91DFFF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(8.dp))
        NearbyDeviceList(devices, selectedDeviceId, onSelectDevice)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onPickFiles,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF347FA4))
        ) {
            Icon(Icons.Outlined.FolderOpen, null)
            Spacer(Modifier.width(8.dp))
            Text("Choose files")
        }
        Spacer(Modifier.height(7.dp))
        Button(
            onClick = onSendFiles,
            modifier = Modifier.fillMaxWidth(),
            enabled = selectedDeviceId != null && selectedFiles.isNotEmpty() && transferProgress == null,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF246B8B))
        ) {
            Icon(Icons.Outlined.ArrowForward, null)
            Spacer(Modifier.width(8.dp))
            Text("Send to selected device")
        }
        if (transferProgress != null) {
            Spacer(Modifier.height(8.dp))
            TransferProgressLine(transferProgress)
        } else if (!transferMessage.isNullOrBlank()) {
            Text(transferMessage, color = Color(0xFFB6F2D9), fontSize = 12.sp)
        }
        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Info, null, tint = Color(0xFFB4C3D8), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Keep both devices open on the same Wi-Fi network.", color = Color(0xFFB4C3D8), fontSize = 11.sp)
        }
    }

    GlassPanel {
        Text("Selected files", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        if (selectedFiles.isEmpty()) {
            Text("Choose files above to prepare a local send selection.", color = Color(0xFFB4C3D8), fontSize = 13.sp)
        } else {
            Text(selectedFiles.size.toString() + " file(s) selected", color = Color(0xFF91DFFF), fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(7.dp))
            selectedFiles.take(5).forEach { name ->
                Text("• " + name, color = Color(0xFFDCE7F7), fontSize = 12.sp, modifier = Modifier.padding(vertical = 3.dp))
            }
            if (selectedFiles.size > 5) {
                Text("and " + (selectedFiles.size - 5) + " more", color = Color(0xFFB4C3D8), fontSize = 12.sp)
            }
            Text("Ready to send to a selected Dropzone device.", color = Color(0xFFB6F2D9), fontSize = 11.sp)
        }
    }

    GlassPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lock, null, tint = Color(0xFF8DE4C0))
            Spacer(Modifier.width(9.dp))
            Text("Local-first by design", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "The initial transfer design targets direct device-to-device communication. No cloud upload is part of this starter build.",
            color = Color(0xFFB4C3D8),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun NearbyDeviceList(
    devices: List<PeerDevice>,
    selectedDeviceId: String?,
    onSelectDevice: (String) -> Unit
) {
    if (devices.isEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x332D83A8))
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Devices, null, tint = Color(0xFF91DFFF))
            Spacer(Modifier.width(9.dp))
            Column {
                Text("No Dropzone devices found", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("Open Dropzone on another device using this Wi-Fi network.", color = Color(0xFFB4C3D8), fontSize = 11.sp)
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            devices.forEach { device ->
                val selected = device.id == selectedDeviceId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) Color(0x66347FA4) else Color(0x3320334B))
                        .border(
                            1.dp,
                            if (selected) Color(0xFF83D9FF) else Color.White.copy(alpha = 0.07f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectDevice(device.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Devices, null, tint = Color(0xFF91DFFF))
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(device.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(device.address.hostAddress ?: "Local device", color = Color(0xFFB4C3D8), fontSize = 10.sp)
                    }
                    if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = Color(0xFF8DE4C0))
                }
            }
        }
    }
}

@Composable
private fun TransfersPhone(
    selectedFiles: List<String>,
    transferMessage: String?,
    transferProgress: TransferProgress?
) {
    GlassPanel {
        Text("Transfer activity", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        if (transferProgress != null) {
            TransferProgressLine(transferProgress)
        } else {
            Text(transferMessage ?: "No active transfer. Select a nearby device and send files to start one.", color = Color(0xFFB4C3D8), fontSize = 13.sp)
        }
        Spacer(Modifier.height(15.dp))
        EmptyStateRow(
            icon = Icons.Outlined.ArrowForward,
            title = "Outgoing selection",
            detail = selectedFiles.size.toString() + " file(s) currently selected on Nearby"
        )
        Spacer(Modifier.height(10.dp))
        EmptyStateRow(
            icon = Icons.Outlined.CheckCircle,
            title = "Transfer history",
            detail = "Completed and failed transfers are not saved as persistent history yet."
        )
    }
    GlassPanel {
        Text("Transfer security", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Direct same-Wi-Fi transfer · mutual TLS device-certificate checks · explicit incoming approval · SHA-256 verification for every file.",
            color = Color(0xFFB4C3D8),
            fontSize = 12.sp
        )
        Spacer(Modifier.height(7.dp))
        Text(
            "The app must remain open. Pause/resume, background transfers, and a persistent trusted-device list are future work.",
            color = Color(0xFFB4C3D8),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun EmptyStateRow(icon: ImageVector, title: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x331F3550))
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color(0xFF91DFFF))
        Spacer(Modifier.width(11.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Color(0xFFB4C3D8), fontSize = 11.sp)
        }
    }
}

@Composable
private fun TabletPortraitWorkspace(
    section: AppSection,
    prefs: AppearancePrefs,
    onPrefsChange: (AppearancePrefs) -> Unit,
    selectedFiles: List<String>,
    devices: List<PeerDevice>,
    selectedDeviceId: String?,
    onSelectDevice: (String) -> Unit,
    onSendFiles: () -> Unit,
    transferProgress: TransferProgress?,
    transferMessage: String?,
    onPickFiles: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                AppSection.NEARBY -> NearbyPhone(selectedFiles, onPickFiles, devices, selectedDeviceId, onSelectDevice, onSendFiles, transferProgress, transferMessage)
                AppSection.TRANSFERS -> TransfersPhone(selectedFiles, transferMessage, transferProgress)
                AppSection.SETTINGS -> SettingsControls(prefs, onPrefsChange)
            }
        }
        Column(
            modifier = Modifier
                .weight(0.85f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                AppSection.NEARBY -> {
                    GlassPanel {
                        Text("Connection panel", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (devices.isEmpty()) "Scanning this Wi-Fi network…" else devices.size.toString() + " device(s) found",
                            color = Color(0xFF91DFFF),
                            fontWeight = FontWeight.Medium
                        )
                        NearbyDeviceList(devices, selectedDeviceId, onSelectDevice)
                    }
                    GlassPanel {
                        Text("Selected files", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(7.dp))
                        Text(
                            selectedFiles.size.toString() + " file(s) queued for selection",
                            color = Color(0xFF91DFFF),
                            fontSize = 12.sp
                        )
                        selectedFiles.take(8).forEach {
                            Text(it, color = Color(0xFFDCE7F7), fontSize = 11.sp, modifier = Modifier.padding(vertical = 3.dp))
                        }
                    }
                }
                AppSection.TRANSFERS -> {
                    GlassPanel {
                        Text("Transfer details", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        if (transferProgress != null) {
                            TransferProgressLine(transferProgress)
                        } else {
                            Text(transferMessage ?: "No active transfer.", color = Color(0xFF91DFFF), fontWeight = FontWeight.Medium)
                        }
                        Text(
                            "Transfers use an encrypted same-network connection and verify each received file.",
                            color = Color(0xFFB4C3D8),
                            fontSize = 12.sp
                        )
                    }
                }
                AppSection.SETTINGS -> AppearancePreview(prefs)
            }
        }
    }
}

@Composable
private fun TabletWorkspace(
    section: AppSection,
    prefs: AppearancePrefs,
    onPrefsChange: (AppearancePrefs) -> Unit,
    selectedFiles: List<String>,
    devices: List<PeerDevice>,
    selectedDeviceId: String?,
    onSelectDevice: (String) -> Unit,
    onSendFiles: () -> Unit,
    transferProgress: TransferProgress?,
    transferMessage: String?,
    onPickFiles: () -> Unit
) {
    var leftCollapsed by remember(section) { mutableStateOf(false) }
    var middleCollapsed by remember(section) { mutableStateOf(false) }
    var rightCollapsed by remember(section) { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AdaptivePane(
            title = when (section) {
                AppSection.NEARBY -> "Devices"
                AppSection.TRANSFERS -> "Queue"
                AppSection.SETTINGS -> "Categories"
            },
            icon = Icons.Outlined.Devices,
            collapsed = leftCollapsed,
            onToggle = { leftCollapsed = !leftCollapsed },
            modifier = if (leftCollapsed) Modifier.width(62.dp) else Modifier.weight(0.95f)
        ) {
            when (section) {
                AppSection.NEARBY -> {
                    Text("DISCOVERY", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(9.dp))
                    Text(devices.size.toString() + " nearby device(s)", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(7.dp))
                    NearbyDeviceList(devices, selectedDeviceId, onSelectDevice)
                }
                AppSection.TRANSFERS -> {
                    Text("SELECTED FILES", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(9.dp))
                    Text(selectedFiles.size.toString() + " selected file(s)")
                    selectedFiles.take(8).forEach { name ->
                        Text(name, color = Color(0xFFDCE7F7), fontSize = 11.sp, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
                AppSection.SETTINGS -> {
                    listOf("Appearance", "Effects", "Navigation", "Performance").forEach {
                        Text(it, modifier = Modifier.padding(vertical = 9.dp), color = Color(0xFFDCE7F7))
                    }
                }
            }
        }

        AdaptivePane(
            title = when (section) {
                AppSection.NEARBY -> "Session"
                AppSection.TRANSFERS -> "Activity"
                AppSection.SETTINGS -> "Controls"
            },
            icon = Icons.Outlined.WifiTethering,
            collapsed = middleCollapsed,
            onToggle = { middleCollapsed = !middleCollapsed },
            modifier = if (middleCollapsed) Modifier.width(62.dp) else Modifier.weight(1.3f)
        ) {
            when (section) {
                AppSection.NEARBY -> {
                    Text("READY TO CONNECT", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (selectedDeviceId == null) "Select a device" else "Ready to send",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Both devices must have Dropzone open on the same Wi-Fi network.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onPickFiles, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.FolderOpen, null)
                        Spacer(Modifier.width(7.dp))
                        Text("Choose files")
                    }
                    Spacer(Modifier.height(7.dp))
                    Button(
                        onClick = onSendFiles,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = selectedDeviceId != null && selectedFiles.isNotEmpty() && transferProgress == null
                    ) { Text("Send to selected device") }
                    Spacer(Modifier.height(10.dp))
                    Text(selectedFiles.size.toString() + " selected file(s)", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                    transferProgress?.let {
                        Text(it.message + " · " + (it.fraction * 100).toInt() + "%", color = Color(0xFF91DFFF), fontSize = 11.sp)
                    }
                    if (!transferMessage.isNullOrBlank()) Text(transferMessage, color = Color(0xFFB6F2D9), fontSize = 11.sp)
                }
                AppSection.TRANSFERS -> {
                    Text("LIVE ACTIVITY", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    if (transferProgress != null) {
                        TransferProgressLine(transferProgress)
                    } else {
                        Text(transferMessage ?: "No active sessions", fontSize = 13.sp, color = Color(0xFFB4C3D8))
                    }
                    Text("Data streams in 1 MiB chunks; each file is checked before it is saved.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                }
                AppSection.SETTINGS -> SettingsControls(prefs, onPrefsChange)
            }
        }

        AdaptivePane(
            title = when (section) {
                AppSection.NEARBY -> "Details"
                AppSection.TRANSFERS -> "Transfer details"
                AppSection.SETTINGS -> "Preview"
            },
            icon = Icons.Outlined.Info,
            collapsed = rightCollapsed,
            onToggle = { rightCollapsed = !rightCollapsed },
            modifier = if (rightCollapsed) Modifier.width(62.dp) else Modifier.weight(1f)
        ) {
            when (section) {
                AppSection.NEARBY -> {
                    Text("DEVICE DETAILS", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    val selected = devices.firstOrNull { it.id == selectedDeviceId }
                    Text(selected?.name ?: "Select a discovered device", fontWeight = FontWeight.SemiBold)
                    Text(
                        selected?.address?.hostAddress ?: "Device identity and connection details appear here.",
                        color = Color(0xFFB4C3D8),
                        fontSize = 12.sp
                    )
                    if (selected != null) {
                        Spacer(Modifier.height(6.dp))
                        Text("Certificate advertised by this device", color = Color(0xFF8DE4C0), fontSize = 11.sp)
                    }
                }
                AppSection.TRANSFERS -> {
                    Text("TRANSFER DETAILS", color = Color(0xFF83D9FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (transferProgress == null) "Ready for a transfer" else transferProgress.message,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("TLS client and server certificates are checked against the discovered device records. SHA-256 is verified per file.", color = Color(0xFFB4C3D8), fontSize = 12.sp)
                }
                AppSection.SETTINGS -> AppearancePreview(prefs)
            }
        }
    }
}

@Composable
private fun AdaptivePane(
    title: String,
    icon: ImageVector,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassPanel(modifier.fillMaxHeight()) {
        if (collapsed) {
            IconButton(onClick = onToggle) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Expand " + title)
            }
            Icon(icon, contentDescription = null, tint = Color(0xFF83D9FF), modifier = Modifier.padding(top = 8.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Color(0xFF83D9FF))
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggle) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Collapse " + title)
                }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsControls(
    prefs: AppearancePrefs,
    onChange: (AppearancePrefs) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text("Appearance", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Text("Changes save automatically and apply across the app.", color = Color(0xFFB4C3D8), fontSize = 12.sp)

        ChoiceGroup("Background", listOf("Liquid", "Aurora", "Plain", "AMOLED"), prefs.background) {
            onChange(prefs.copy(background = it))
        }
        ChoiceGroup("Liquid palette", listOf("Theme", "Ocean", "Lava", "Forest", "Candy", "Ink"), prefs.palette) {
            onChange(prefs.copy(palette = it))
        }
        ChoiceGroup("Glass", listOf("Auto", "Full", "Light", "Off"), prefs.glass) {
            onChange(prefs.copy(glass = it))
        }
        Text("Glass intensity", color = Color(0xFFCFD9E8), fontSize = 12.sp)
        Slider(value = prefs.density, onValueChange = { onChange(prefs.copy(density = it)) })
        ChoiceGroup("Accent", listOf("Cyan", "Violet", "Mint", "Amber"), prefs.accent) {
            onChange(prefs.copy(accent = it))
        }
        ChoiceGroup("Motion", listOf("Smooth", "Snappy", "Bouncy", "Minimal"), prefs.motion) {
            onChange(prefs.copy(motion = it))
        }
        ChoiceGroup("Touch response", listOf("Water", "Glow", "Press", "Off"), prefs.touch) {
            onChange(prefs.copy(touch = it))
        }
        ChoiceGroup("Page transition", listOf("Slide", "Fade", "Scale"), prefs.transition) {
            onChange(prefs.copy(transition = it))
        }
        ChoiceGroup("Navigation labels", listOf("Never", "Selected only", "Always"), prefs.navLabels) {
            onChange(prefs.copy(navLabels = it))
        }
        ChoiceGroup("Active navigation marker", listOf("Pill", "Dot", "Line", "Glow", "None"), prefs.navMarker) {
            onChange(prefs.copy(navMarker = it))
        }
        ChoiceGroup("Splash", listOf("Classic", "Minimal", "Off"), prefs.splash) {
            onChange(prefs.copy(splash = it))
        }
        Text("Button corner radius", color = Color(0xFFCFD9E8), fontSize = 12.sp)
        Slider(
            value = prefs.cornerRadius,
            onValueChange = { onChange(prefs.copy(cornerRadius = it)) },
            valueRange = 8f..36f
        )
        PreferenceSwitch("Ambient glow", prefs.ambientGlow) {
            onChange(prefs.copy(ambientGlow = it))
        }
        PreferenceSwitch("Haptic feedback", prefs.haptics) {
            onChange(prefs.copy(haptics = it))
        }
        Text("Plain, AMOLED, Light glass, and Minimal motion are intended as lower-overhead modes.", color = Color(0xFFB4C3D8), fontSize = 11.sp)
    }
}

@Composable
private fun ChoiceGroup(
    title: String,
    choices: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = Color(0xFFCFD9E8), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            choices.forEach { choice ->
                FilterChip(
                    selected = choice == selected,
                    onClick = { onSelect(choice) },
                    label = { Text(choice, fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = Color(0xFFCFD9E8), fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AppearancePreview(prefs: AppearancePrefs) {
    GlassPanel {
        Text("Live preview", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text(prefs.background + " · " + prefs.palette, color = Color(0xFF91DFFF), fontSize = 12.sp)
        Text("Glass: " + prefs.glass + " · Motion: " + prefs.motion, color = Color(0xFFB4C3D8), fontSize = 11.sp)
        Spacer(Modifier.height(15.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(prefs.cornerRadius.dp))
                .background(Brush.linearGradient(listOf(accentColor(prefs.accent), Color(0xFF493F83))))
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.FolderOpen, null, tint = Color.White)
            Spacer(Modifier.width(9.dp))
            Column {
                Text("Dropzone surface", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Accent and shape preview", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun backgroundBrush(prefs: AppearancePrefs): Brush {
    return when (prefs.background) {
        "AMOLED" -> Brush.verticalGradient(listOf(Color.Black, Color(0xFF050505)))
        "Plain" -> Brush.verticalGradient(listOf(Color(0xFF111827), Color(0xFF090F1C)))
        "Aurora" -> Brush.linearGradient(listOf(Color(0xFF101D38), Color(0xFF29335A), Color(0xFF17152F)))
        else -> Brush.linearGradient(listOf(Color(0xFF0B172A), Color(0xFF172D48), Color(0xFF171A35)))
    }
}

private fun accentColor(accent: String): Color {
    return when (accent) {
        "Violet" -> Color(0xFF9C8AFF)
        "Mint" -> Color(0xFF69D7B0)
        "Amber" -> Color(0xFFFFC477)
        else -> Color(0xFF45B6E8)
    }
}