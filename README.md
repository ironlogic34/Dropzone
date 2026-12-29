# Dropzone

Native Android application built with Kotlin and Jetpack Compose.

## Current development branch

- Branch: `v0.1.0-vgpt`
- App ID: `com.ironlogic.dropzone`
- Initial app version: `0.1.0`
- Build output: signed Android APK from GitHub Actions

## v0.1.0 foundation

This milestone establishes the native app structure, responsive phone and tablet layouts, floating navigation island, appearance settings with local persistence, and multi-file selection through Android's system document picker.

The LAN engine now advertises and discovers Dropzone peers with Android NSD, receives incoming requests with explicit user approval, and transfers selected files over a certificate-pinned TLS connection. Each received file is checked with SHA-256 before it is published. Both devices must have Dropzone open on the same Wi-Fi network for this initial implementation. See [LAN transfer notes](docs/LAN_TRANSFER_PROTOCOL.md) for implementation details and current limitations.

## Build

GitHub Actions builds a debug compile-check on each push to this branch. A signed release APK is produced after the four signing secrets described in [BUILD_AND_SIGNING.md](docs/BUILD_AND_SIGNING.md) are configured.

The release package ID and signing key must remain unchanged for Android to install later APKs as updates to the existing installation.
