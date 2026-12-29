# Dropzone

Native Android application built with Kotlin and Jetpack Compose.

## Current development branch

- Branch: `v0.1.0-vgpt`
- App ID: `com.ironlogic.dropzone`
- Initial app version: `0.1.0`
- Build output: signed Android APK from GitHub Actions

## v0.1.0 foundation

This milestone establishes the native app structure, responsive phone and tablet layouts, floating navigation island, appearance settings with local persistence, and multi-file selection through Android's system document picker.

The LAN engine advertises and discovers Dropzone peers with Android NSD, authenticates both ends of a TLS connection using the discovered device certificates, receives incoming requests with explicit user approval, and verifies each file with SHA-256 before publishing it. Both devices must have Dropzone open on the same Wi-Fi network for this initial implementation. This is not yet a persistent paired-device trust system. See [LAN transfer notes](docs/LAN_TRANSFER_PROTOCOL.md) for implementation details and limitations.

## Build

GitHub Actions builds a debug compile-check on each push to this branch. A signed release APK is produced after the four signing secrets described in [BUILD_AND_SIGNING.md](docs/BUILD_AND_SIGNING.md) are configured.

The release package ID and signing key must remain unchanged for Android to install later APKs as updates to the existing installation.
