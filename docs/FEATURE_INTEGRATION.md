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

## Added in v0.2.0 development

- Configurable navigation labels: Never, Selected only, Always.
- Configurable active marker: Pill, Dot, Line, Glow, None.
- Navigation appearance follows the existing glass and corner-radius settings.
- Navigation choices persist with the rest of the appearance preferences.

## Recommended Dropzone product direction

Dropzone should stay local-first and account-light. A stable installation UID plus an editable display name is a better first identity layer than introducing passwords and a hosted account system. A future optional account/sync layer should not be required for LAN transfers.

Prioritized next milestones:

1. **Identity and trusted devices:** editable profile/device name, stable UID, user-confirmed pairing, persistent trusted-device labels. Keep per-transfer approval available.
2. **Transfer activity:** persistent history, queued transfers, clear progress, retry, and cancellation.
3. **Resumable transfer protocol:** preserve the current 1 MiB streaming unit; add explicit file IDs, chunk indices, checksums, and a bounded group/window model. The proposed 64-chunk group is a protocol concept, not yet implemented.
4. **Device conversations:** direct peer-to-peer text messages over authenticated local connections, with local message history. No cloud relay required on the same LAN.
5. **Hybrid connectivity:** LAN first; evaluate Wi-Fi Direct and an optional relay only after the direct protocol is stable. Do not imply cross-network delivery without a rendezvous path.
6. **Polish:** sound/haptic preferences, reduced-motion support, accessible contrast, and a separate tablet landscape composition.

## Compatibility and security notes

- Do not copy Veyra or LastWave application code into Dropzone. Rebuild the design patterns with Dropzone's own components and dependencies.
- Keep the 1 MiB transfer buffer until profiling demonstrates a reason to change it. A 64 MiB group should be a logical resume/checkpoint window, not a 64 MiB in-memory allocation.
- A discovered LAN certificate proves possession of a key, but discovery alone is not out-of-band pairing. Persistent trust must be based on a user-confirmed fingerprint exchange.
- Keep explicit consent before receiving files. Trust should label a device, not silently approve arbitrary transfers.
- Keep LAN transfers functional without sign-in, internet access, paid hosting, or a domain.
- The Android app must remain foregrounded in this milestone; background transfer service work is separate.

## Build status

This branch is a development branch. A successful source update is not a successful APK build. The GitHub Actions run must complete before calling the branch build-verified, followed by real phone/tablet LAN testing.
