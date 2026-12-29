# Dropzone architecture principles

## Non-negotiable independence

Dropzone is a standalone Android application. Core functionality must not depend on:
- A hosted backend, cloud database, or relay server.
- A paid plan, subscription, domain, or developer-operated infrastructure.
- A Dropzone account, email login, or cloud identity provider.
- Veyra being installed or running.
- Continuous internet access.

A normal same-network session is device-to-device: Android NSD discovers peers on the local network, then the devices communicate directly over an authenticated TLS socket. Data is not uploaded to a Dropzone server.

## Local identity

- Each installation has a stable random installation UID stored locally.
- Each installation has a locally stored display name, initially generated from the Android model.
- The TLS private key is stored in Android Keystore.
- The advertised certificate fingerprint binds a peer connection to the discovered TLS identity.
- User-editable names, QR/manual fingerprint pairing, and a local trusted-device registry are planned; they are not implemented in the current milestone.

A stable UID identifies an installation, not a person or an online account. Reinstalling the app may create a new UID if app data is removed.

## Connectivity policy

1. Same-Wi-Fi/LAN is the baseline and must continue working offline.
2. Wi-Fi Direct may be evaluated as a second direct transport.
3. There will be no hosted relay fallback or cloud rendezvous requirement.
4. Cross-network delivery is not a promised feature. Without a direct connection path, devices cannot magically find each other across unrelated networks.

## Veyra integration policy

Veyra integration is optional and later. Prefer Android-native local integration such as intents, content URIs, or a small explicit interface. Check that Veyra is installed and supports the requested capability before offering the action. Dropzone's main navigation, discovery, transfer engine, identity, and settings must remain fully functional when Veyra is absent.

No shared account, shared backend, or remote service should be introduced for this integration.

## Transfer protocol guardrails

- Keep streaming data in bounded memory.
- Current transfer buffer: 1 MiB.
- File integrity uses SHA-256.
- Incoming transfers require explicit user approval.
- A future 64-chunk group is a logical checkpoint/resume window, not a request to buffer all chunks in memory.
- Trusting a device must not imply accepting every file it offers.

## User data

Device identity, appearance preferences, transfer history, pairing records, and message history should be stored locally. Any later export/import or cross-device migration should be explicit and user-controlled.
