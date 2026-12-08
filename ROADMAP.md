# Development roadmap — Android first

## Target

Flash official MeshCore firmware from an Android phone directly over USB OTG, without a PC. Initial board: Heltec WiFi LoRa 32 V2 (ESP32/SX1276). Initial preset: Repeater. Windows follows the Android MVP.

All milestones are planned, not completed. Version numbers are proposed integer milestones, not dates.

| Milestone | Deliverable | Exit gate |
|---|---|---|
| V1 | Android USB proof of concept | Real phone enumerates board, obtains permission, opens serial and reads ESP32 ROM identity without writing flash |
| V2 | Official firmware discovery and presets | Select exact Heltec V2 repeater release asset, download and validate image |
| V3 | Android flashing engine | Flash a verified merged image, verify written data and demonstrate boot on real hardware |
| V4 | Android MVP APK | Guided connect-to-flash workflow with recovery instructions; repeatable end-to-end tests |
| V5 | Windows flasher | Equivalent preset and firmware policy, tested on the same board |
| V6 | Expansion | Additional verified boards and firmware roles |

## V1 — Android hardware feasibility (first priority)

- [ ] Create minimal Android application and debug APK. Proposed default: native Kotlin and Android USB Host API; select dependencies after reviewing compatibility and licenses.
- [ ] Detect USB attach/detach, request permission, enumerate VID/PID and interfaces, and identify the actual serial bridge on the test board.
- [ ] Open serial connection and test control lines; validate automatic ESP32 bootloader entry where supported and document manual PRG/RESET fallback.
- [ ] Implement read-only ROM sync, chip identity and flash capacity query.
- [ ] Distinguish chip identification from exact board identification; require manual board confirmation when ambiguous.
- [ ] Test with actual phone and cable (OTG/host support, data cable, adequate power). No firmware writes in V1.

## V2 — Firmware catalog and presets

- [ ] Query https://api.github.com/repos/meshcore-dev/MeshCore/releases (handle pagination, rate limits, offline errors).
- [ ] Map board + role to exact approved asset naming and image type. Initial preset: Heltec WiFi LoRa 32 V2 / Repeater.
- [ ] Offer latest compatible stable release and optional older compatible versions; never assume the global latest release is a repeater release.
- [ ] Download directly from upstream asset URLs; show version, asset, size and progress. Validate length, format and trusted digest when supplied; distinguish checksum verification from authenticity.
- [ ] Confirm upstream flash layout, offsets and erase policy before enabling writes. Reject mismatched or ambiguous assets. Cache only completed validated downloads.

## V3 — Flashing and recovery

- [ ] Evaluate a compatible Android ESP32 ROM flashing implementation or library; test sync, erase/write, retries, timeouts and verification against the actual board.
- [ ] Explicitly confirm destructive operations; warn about settings and partitions. Do not default to full-chip erase unless required by the verified procedure.
- [ ] Report real transfer progress; handle disconnect, permission loss and interrupted operations without claiming success.
- [ ] Verify flashed content where supported, reset, then separately check boot using serial output or device behavior.
- [ ] Demonstrate recovery after an interrupted flash on the test board.

## V4 — Android MVP

Single guided screen: Connect → Confirm device → Select preset/version → Download → Flash → Verify.

- [ ] Clear status, progress, errors and expandable technical logs.
- [ ] Keep flash session alive across supported UI lifecycle transitions; prevent concurrent flashing.
- [ ] Test successful flash, wrong board/asset, offline download, denied USB permission, detach and retry.
- [ ] Publish debug/test APK and then a signed release APK with release notes, supported hardware and limitations.
- [ ] Acceptance: a user can install the APK and flash official Heltec V2 repeater firmware with only a supported Android phone and USB data cable, with no PC required.

## V5 — Windows

Reuse the device-profile schema, preset rules, release selection and validation tests. Choose Windows implementation after Android MVP; support USB serial detection, flash progress and recovery with equivalent safety behavior.

## V6 — Expansion

Add companion and room-server presets and other hardware only after board-specific image mapping and physical testing. No automatic assumption of support from chip family or USB VID/PID.

## Architecture boundaries

Keep UI, USB transport, ESP flashing protocol, firmware catalog/downloader, device profiles and verification/logging separate. Prefer a portable data-driven profile format (proposed JSON); share fixtures and behavioral contracts across platforms rather than forcing identical runtime code.

## Current blockers / unknowns

Actual Android phone USB host support, Heltec V2 serial bridge and bootloader control behavior, compatible flashing library, verified upstream image offsets and real-device results remain untested. No dates or Android minimum OS version are committed until feasibility is established.
