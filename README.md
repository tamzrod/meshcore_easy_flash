# MeshCore Easy Flash

An open-source, beginner-friendly firmware flasher for MeshCore devices on **Windows and Android**.

**Goal:** Connect a supported device, detect its hardware, offer compatible MeshCore firmware presets, download the selected image directly from the official upstream release, and flash it with clear progress and verification.

## Project identity

- **Repository:** https://github.com/tamzrod/meshcore_easy_flash
- **Platforms:** Android first (USB OTG / USB serial; Type-C-to-Type-C where supported), Windows second (USB serial)
- **Initial test device:** Heltec WiFi LoRa 32 V2 (ESP32 / SX1276), not Heltec V3 or a different Heltec V2 product
- **Initial use case:** MeshCore repeater firmware
- **Official upstream:** https://github.com/meshcore-dev/MeshCore
- **Firmware releases:** https://github.com/meshcore-dev/MeshCore/releases
- **Status:** M1 diagnostic Android app (USB discovery and read-only ESP32 identity); firmware flashing is not implemented or verified. Build and test notes: [docs/ANDROID-M1.md](docs/ANDROID-M1.md).

## Intended user experience

1. Connect the board over USB.
2. Detect the serial interface and identify hardware when possible. If USB identifiers are ambiguous, ask the user to confirm the exact board.
3. Show only verified-compatible presets for the selected board and role (start with **Heltec WiFi LoRa 32 V2 — Repeater**).
4. Discover upstream MeshCore release assets from GitHub, download the appropriate firmware and verify its download integrity when a trusted digest is available.
5. Confirm device/firmware selection and warn about erase/partition changes or lost settings.
6. Flash with progress, meaningful errors, and safe recovery instructions.
7. Verify the flash and reboot result where technically possible. Never equate a successful transfer with a verified boot.

## Firmware policy

- Fetch release metadata and firmware binary **directly from official MeshCore GitHub releases**.
- Do not bundle or silently substitute third-party firmware.
- Resolve firmware by an explicit **device model + firmware role + release asset** compatibility mapping, not a loose name substring.
- Distinguish full/merged factory images from update-only application images; choose offsets and erase strategy based on upstream documentation and the image format.
- Display upstream release tag, asset name, source link, and integrity information when available.
- Cache downloads optionally; do not require the user's own repository to mirror firmware.

For example, the official `repeater-v1.19.0` upstream release publishes `Heltec_v2_repeater-...-merged.bin` and `Heltec_v2_repeater-....bin`. Verify board identity, image layout, and flashing procedure before enabling either preset.

## Scope

| Phase | Goal |
| --- | --- |
| 1 | Project identity, verified Heltec V2 compatibility map, upstream firmware discovery |
| 2 | Android USB OTG feasibility, firmware discovery, guided flashing and MVP APK |
| 3 | Windows USB serial detection, guided flashing and verification |
| 4 | Additional devices, roles, recovery and optional advanced settings |

See [ROADMAP.md](ROADMAP.md) for the Android-first milestones and acceptance gates.

## Design principles

- **Flash and play:** Simple default experience; advanced options are separate.
- **Presets first:** The user should not need to know flash addresses, chip modes or release asset names.
- **Safety:** Require hardware confirmation when identification is uncertain; never auto-flash.
- **Cross-platform:** Keep device profiles, GitHub release handling, and flashing policy consistent across both frontends.
- **Traceability:** Show exact firmware source and record a useful local flash result.

This project is an independent flasher that consumes upstream MeshCore firmware releases; it is not presented as an official MeshCore application.
