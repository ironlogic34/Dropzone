# Dropzone feature integration plan

## Reference comparison

Veyra and LastWave are different kinds of apps, so neither is a universal winner. Their reusable value is in their interaction and presentation systems, not in transplanting their media-player features.

| Reference | Strongest ideas for Dropzone | Do not transplant |
|---|---|---|
| Veyra | Glass surfaces, restrained gradients, touch feedback, motion profiles, live appearance controls, deliberate phone/tablet layouts | Video-player controls, study pins, media-library concepts |
| LastWave Native | Configurable navigation, active indicators, skin/preset architecture, reusable appearance tokens, clear empty/loading/error states | Music playback, lyrics, audio DSP, music-provider integrations |

**Recommendation:** use Veyra as the primary visual language and LastWave as the customization/navigation reference. Implement Dropzone-native components and keep the transfer protocol independent from the UI.

## What is already present in the v0.1.0 foundation

- Native Kotlin + Jetpack Compose application.
- Separate phone, tablet-portrait, and tablet-landscape workspaces.
- Floating navigation island.
- Liquid, Aurora, Plain, and AMOLED backgrounds.
- Glass intensity, accent, touch response, motion, transitions, haptics, and live preview controls.
- Same-Wi-Fi discovery through Android NSD.
- Mutual TLS identity checks, explicit incoming-transfer approval, 1 MiB streaming buffers, and SHA-256 verification.
- A stable per-installation UID and a generated local display name are already created and advertised by the transfer service. User editing and trusted pairing are not yet exposed in the UI.

## Added in v0.2.0 development

- Configurable navigation labels: Never, Selected only, Always.
- Configurable active marker: Pill, Dot, Line, Glow, None.
- Navigation appearance follows the existing glass and corner-radius settings.
- Navigation choices persist with the rest of the appearance preferences.

## Product and architecture rules

Dropzone is an independent, server-free, account-free, device-to-device application. Its core features must work without internet access, a hosted backend, a domain, cloud storage, paid services, or Veyra being installed.

Veyra may be connected in a later version for a small set of optional extras. That connection must be local app-to-app integration (for example, Android intents or content URIs) and must be capability-checked. Dropzone must never require Veyra to launch, discover peers, send files, receive files, or use its core features.

## Prioritized next milestones

1. **Local identity and pairing:** expose the existing stable installation UID, let the user set a display name, add a user-confirmed QR/manual fingerprint pairing flow, and maintain a local trusted-device list. Pairing labels a device; it must not silently approve incoming files.
2. **Transfer activity:** persistent local history, clear sent/received states, queued transfers, progress, retry, and cancellation.
3. **Resumable transfers:** preserve the current 1 MiB streaming buffer; introduce explicit file IDs, chunk indices, checksums, and a bounded checkpoint/window design. The proposed 64-chunk group is not implemented yet and must never mean allocating 64 MiB in RAM.
4. **Device conversations:** direct peer-to-peer text messages over the authenticated local connection, with message history stored locally. Same-LAN delivery only in the first version; no cloud relay.
5. **Direct-connect expansion:** evaluate Wi-Fi Direct as an optional server-free transport when ordinary same-Wi-Fi discovery is unavailable. Do not promise cross-network delivery without a direct connection path that actually exists.
6. **Optional Veyra extras:** add a small, explicit local integration surface only after Dropzone's standalone flows are stable. No shared backend, shared account, or mandatory dependency.
7. **Polish:** sound/haptic preferences, reduced-motion support, accessible contrast, and a separate tablet landscape composition.

## Compatibility and security notes

- Do not copy Veyra or LastWave application code into Dropzone. Rebuild the design patterns with Dropzone's own components and dependencies.
- Keep the 1 MiB transfer buffer until profiling demonstrates a reason to change it. A 64 MiB group should be a logical checkpoint window, not a 64 MiB in-memory allocation.
- A discovered LAN certificate proves possession of a key, but discovery alone is not out-of-band pairing. Persistent trust must be based on a user-confirmed fingerprint exchange.
- Keep explicit consent before receiving files. Trust should label a device, not silently accept arbitrary transfers.
- Local transfers must remain functional without sign-in, internet access, paid hosting, a domain, or Veyra.
- The current app must remain foregrounded in this milestone; background transfer service work is separate.

## Build status

The v0.2.0 development branch has a successful GitHub Actions debug compilation and an uploaded debug-preview artifact. Release signing was skipped because repository signing secrets are not configured. A real phone/tablet LAN transfer test is still required.
