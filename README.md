# Dropzone

Native Android file-sharing application built with Kotlin and Jetpack Compose.

## Current development branch

- Branch: `dropzone-v0.2.0-dev`
- App ID: `com.ironlogic.dropzone`
- Development version: `0.2.0`
- Build output: Android APK from GitHub Actions

## Product direction

Dropzone is an independent, server-free, account-free device-to-device sharing app. Core features must work without internet access, a hosted backend, a domain, cloud upload, paid services, or Veyra installed.

Veyra may provide a few optional extras through local Android app-to-app integration in a later version. It is not a dependency and does not host Dropzone data or networking.

## v0.1.0 foundation

- Responsive phone, tablet-portrait, and tablet-landscape workspaces.
- Floating navigation island and live appearance settings.
- Android system document picker for multi-file selection.
- Same-Wi-Fi peer discovery with Android NSD.
- Mutual TLS certificate checks, explicit incoming-transfer approval, and SHA-256 file verification.
- Files stream through a 1 MiB buffer rather than being loaded into memory in full.
- Stable per-installation UID and generated display name advertised on the local network.

## v0.2.0 development

- Configurable navigation labels and active marker styles.
- Navigation appearance follows the app's glass and corner-radius preferences.
- Veyra-inspired visual surfaces and motion controls remain Dropzone-native.
- LastWave-inspired skin/navigation customization is implemented as native settings, not copied application code.

See [feature integration plan](docs/FEATURE_INTEGRATION.md), [architecture principles](docs/ARCHITECTURE_PRINCIPLES.md), [LAN protocol notes](docs/LAN_TRANSFER_PROTOCOL.md), and [build/signing guide](docs/BUILD_AND_SIGNING.md).

## Important limitations

Both devices currently need Dropzone open on the same local Wi-Fi network. User-editable identity, verified pairing, persistent trusted-device management, transfer history/queue, resumable transfers, peer chat, background transfers, and Wi-Fi Direct are not implemented yet. The 64-chunk group proposal is a future protocol design; the current data buffer remains 1 MiB.

A development source commit is not proof of a successful APK build. Check the GitHub Actions result and test transfers between the actual phone and tablet before treating a build as verified.
