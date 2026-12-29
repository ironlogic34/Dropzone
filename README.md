# Dropzone

Native Android application built with Kotlin and Jetpack Compose.

## Current development branch

- Branch: `v0.1.0-vgpt`
- App ID: `com.ironlogic.dropzone`
- Initial app version: `0.1.0`
- Build output: signed Android APK from GitHub Actions

## v0.1.0 foundation

This milestone establishes the native app structure, responsive phone and tablet layouts, floating navigation island, appearance settings with local persistence, and multi-file selection through Android's system document picker.

The device-discovery and transfer engines are not implemented in this UI foundation. The screens identify those as upcoming work; selecting files does not send or upload them.

## Build

GitHub Actions builds a debug compile-check on each push to this branch. A signed release APK is produced after the four signing secrets described in [BUILD_AND_SIGNING.md](docs/BUILD_AND_SIGNING.md) are configured.

The release package ID and signing key must remain unchanged for Android to install later APKs as updates to the existing installation.
