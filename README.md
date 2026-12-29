# Dropzone

Native Android file-sharing application built with Kotlin and Jetpack Compose.

## Current development branch

- Branch: `dropzone-v0.2.0-dev`
- App ID: `com.ironlogic.dropzone`
- Development version: `0.2.0`
- Build output: Android APK from GitHub Actions

## Product direction

Dropzone is a local-first device-to-device sharing app. The goal is to combine a simple device-discovery and transfer flow with a lightweight peer conversation layer, without requiring a paid server, domain, cloud upload, or mandatory account.

## v0.1.0 foundation

- Responsive phone, tablet-portrait, and tablet-landscape workspaces.
- Floating navigation island and live appearance settings.
- Android system document picker for multi-file selection.
- Same-Wi-Fi peer discovery with Android NSD.
- Mutual TLS certificate checks, explicit incoming-transfer approval, and SHA-256 file verification.
- Files stream through a 1 MiB buffer rather than being loaded into memory in full.

## v0.2.0 development

- Configurable navigation labels and active marker styles.
- Navigation appearance follows the app's glass and corner-radius preferences.
- Veyra-inspired visual surfaces and motion controls remain Dropzone-native.
- LastWave-inspired skin/navigation customization is implemented as native settings, not copied application code.

See [feature integration plan](docs/FEATURE_INTEGRATION.md), [LAN protocol notes](docs/LAN_TRANSFER_PROTOCOL.md), and [build/signing guide](docs/BUILD_AND_SIGNING.md).

## Important limitations

Both devices currently need Dropzone open on the same local Wi-Fi network. Persistent trusted-device pairing, transfer history/queue, resumable transfers, peer chat, background transfers, and cross-network connectivity are not implemented yet. The 64-chunk group proposal is a future protocol design; the current data buffer remains 1 MiB.

A development source commit is not proof of a successful APK build. Check the GitHub Actions result and test transfers between the actual phone and tablet before treating a build as verified.
