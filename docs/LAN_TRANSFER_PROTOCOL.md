# Dropzone LAN transfer engine

## Discovery

Dropzone advertises `_dropzone._tcp.` using Android Network Service Discovery (DNS-SD/mDNS). The TXT attributes include a per-installation device ID, display name, and SHA-256 fingerprint of the device's locally generated TLS certificate. Discovery and the receiving socket run only while the app is open.

This first networking milestone is same-Wi-Fi/LAN only. It does not use a cloud relay, an external server, Bluetooth, Wi-Fi Direct, or cross-network rendezvous.

## Connection security

Each installation creates an RSA TLS identity in Android Keystore. The sender pins the receiver certificate fingerprint from the selected discovery record. The receiver also requires a TLS client certificate and checks its fingerprint against a currently discovered Dropzone service. Both ends therefore prove possession of the private key associated with the advertised certificate before the transfer protocol begins.

The receiving prompt uses the name from the resolved service record, not the sender-name field in the untrusted payload. No file bytes are accepted until the user approves the request. This is LAN discovery identity checking, not an out-of-band verified pairing system: a device on the same network can advertise its own Dropzone-looking service. Users should approve only devices they recognize.

## Transfer protocol

- Protocol marker: `DROPZONE-LAN-2`
- Header: sender display name and up to 128 file descriptors (display name and byte length).
- Payload: streamed in 1 MiB chunks; the app does not load the full file into memory.
- Integrity: SHA-256 digest per file; the receiver acknowledges only after verification.
- Size guard: 20 GiB maximum per file in this milestone.
- Receiver timeout for an unanswered offer: 90 seconds.
- Destination on Android 10+: `Downloads/Dropzone`.
- Older Android versions: app-specific external Downloads/Dropzone folder.

## Current limitations

- Both devices must run Dropzone and be on the same local Wi-Fi network.
- The app must remain open while advertising, discovering, and transferring.
- There is no account, cloud relay, off-LAN discovery, Wi-Fi Direct fallback, transfer queue persistence, pause/resume, or background transfer service yet.
- The device name is generated from the Android model by default; user-editable identity and cross-app account integration are separate future work.
- The current identity check binds a connection to an advertised LAN certificate, but it does not provide user-confirmed, out-of-band pairing or a persistent trusted-device registry.
- A real test across the user's phone and tablet is still required. CI compilation does not verify every router's mDNS behavior.

## Android local-network permissions

This project currently targets API 36. Android's current guidance says apps targeting API 36 or lower can use local-network access through the existing `INTERNET` permission. When the target is raised to API 37, Dropzone must implement the new local-network permission flow or adopt the NSD system-picker route. Do not bump target SDK to 37 without revisiting that requirement.
