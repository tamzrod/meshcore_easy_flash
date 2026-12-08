# Development roadmap — Android first / CWAL V2

## Intent and constraints

Build a simple, beginner-friendly Android app that flashes official MeshCore firmware over USB OTG without a PC. Windows follows the Android MVP. Initial physical test board: Heltec WiFi LoRa 32 V2 (ESP32/SX1276); initial firmware role: Repeater.

This roadmap is a planning document, not execution authority or runtime state. All objectives below are planned and unpromoted. Product milestone IDs M1–M6 correspond to the original proposed V1–V6 product milestones; they are distinct from CWAL workflow version 2.

## Development defaults

Prefer native Kotlin, Android Studio/Gradle, a simple single-screen UI (Compose if appropriate), Android USB Host API and a suitable USB serial library. These are reversible proposals, not fixed technology mandates. Choose the smallest working implementation. No backend, accounts, database or unnecessary abstractions. Keep USB transport, ESP protocol, firmware catalog/download, profiles and UI separate; use portable JSON profiles if useful. Produce a testable debug APK at each Android milestone where applicable. Document discoveries in concise, evidence-linked notes; the owner is learning Android development.

## Ordered objectives

| ID | Objective | Depends on | Milestone exit evidence |
|---|---|---|---|
| M1 | Android USB feasibility | None | Real phone and Heltec V2: USB permission, serial connection, ROM identity and flash capacity; no flash writes |
| M2 | Firmware catalog and preset | M1 | Exact upstream Heltec V2 repeater asset downloaded and validated; documented flash layout |
| M3 | Android flash engine | M2 | Authorized real-board write, content verification, separate boot check and recovery evidence |
| M4 | Android MVP | M3 | Repeatable phone-only workflow, debug APK, error-path tests and release candidate |
| M5 | Windows | M4 | Same preset and verified flash workflow on Windows |
| M6 | Expansion | M5, unless owner reprioritizes | Each added board/role has its own compatibility evidence and physical test |

### M1 — Android USB feasibility

Ordered candidate objectives (not executable tasks):

- M1.1 — Inspect development environment: JDK, Android SDK, Gradle, available tooling and build path. Identify gaps without installing software or accessing external systems beyond granted authority.
- M1.2 — Build minimal diagnostic app and debug APK; record reproducible build command and artifact path.
- M1.3 — Detect USB attach/detach, enumerate VID/PID/interfaces, request permission; show clear status.
- M1.4 — Open serial transport, identify actual bridge, test control lines and document manual PRG/RESET fallback.
- M1.5 — Read-only ESP32 ROM sync, chip identity and flash capacity. Distinguish chip from exact board identification; ask for board confirmation if ambiguous.
- M1.6 — Owner-assisted phone/cable/board test and milestone evidence review. No erase or firmware writes anywhere in M1.

### M2 — Firmware discovery and presets

- M2.1 — Discover official release metadata from https://api.github.com/repos/meshcore-dev/MeshCore/releases; handle pagination, rate limits and offline errors.
- M2.2 — Map exact board/role/asset/image type; select compatible stable release, not global latest; optionally allow older compatible releases.
- M2.3 — Download directly from official release asset URLs with progress; validate length, image format and trusted digest where supplied; distinguish checksum from authenticity. Cache only complete validated files.
- M2.4 — Verify upstream image layout, offsets and erase policy; reject ambiguous or incompatible images. No writes until verified and separately authorized.

### M3 — Flash engine and recovery

- M3.1 — Evaluate Android-compatible ESP32 flashing implementation/library and licenses; test protocol in isolation.
- M3.2 — Implement bounded write workflow, confirmation, warnings, retries, timeouts and real progress. No automatic full-chip erase.
- M3.3 — With explicit physical-device authorization, flash verified image; verify content where supported, reset and independently observe boot.
- M3.4 — Test interruption/recovery on authorized test hardware; handle detach, permission loss and partial writes without false success.

### M4 — Android MVP

- M4.1 — Integrate Connect → Confirm device → Preset/version → Download → Flash → Verify; clear errors and expandable technical logs.
- M4.2 — Handle supported UI lifecycle transitions and prevent concurrent flashing.
- M4.3 — Test successful workflow and negative cases: wrong board/asset, offline, denied permission, detach and retry.
- M4.4 — Produce release candidate APK, instructions, limitations and test evidence. Signed APK publication requires separate owner authorization; do not commit signing secrets.
- Exit: user can flash official Heltec V2 repeater using a supported Android phone and USB data cable, without a PC.

### M5 — Windows

Select implementation after Android MVP. Reuse profile schema, release selection, validation fixtures and behavior contracts. Verify USB detection, writes, progress, boot and recovery on the same board.

### M6 — Expansion

Add Companion, Room Server and other devices through individually verified profiles and physical tests; never infer board support from chip family or VID/PID alone.

## CWAL execution contract

- Use root AGENTS.md and versions/v2/ROUTER.md. Planning and implementation follow PLAN.md, STATE.md and EXECUTE.md; do not change upstream CWAL rules.
- Reconcile actual repository, branch, HEAD, local overlay and existing workflow state before authorized work. Use ICC only if available and verified; initialize/update it only with authority under MAP.md.
- The roadmap is stable intent and dependency order. Runtime authority, CURRENT, queued objectives, status, checkpoints and counters belong only in workflow/v2/state.md. Latest progress belongs in workflow/v2/handoff.md; task/evidence records use CWAL paths and templates.
- Elaborate only the next eligible objective into one bounded microtask when authorized. Define allowed paths, role, acceptance, tests, dependencies and expected evidence before implementation. Do not promote the whole roadmap or invent a fixed future task list.
- Checkpoint after every significant discovery, decision, implementation slice, test result, blocker or transition. Record build command, exit status, APK path/hash where available, relevant source revision/overlay, environment and physical test evidence. Keep logs bounded; distinguish PASS, FAIL, NOT_RUN and unknown evidence.
- Preserve independent verification boundaries. A build passing is not a physical USB test; successful transfer is not verified boot. Do not mark a milestone complete until its original gate is satisfied.
- Default failure threshold 3 and maximum split depth 3 per CWAL. Record attempts and counters in authoritative state; split only meaningful unfinished work under PLAN.md; genuine external blockers stop immediately. Do not change thresholds without owner authority.
- Local implementation/test delegation does not authorize commits, pushes, releases, deployment, physical firmware writes, destructive operations, secret access or independent self-certification. Ask only when material permission or evidence is missing.
- If hardware is unavailable, record BLOCKED or NOT_RUN as applicable; do not manufacture a pass or bypass gates. Independently useful diagnostics may proceed only under CWAL rules.

## First safe action

When the owner authorizes implementation, reconcile state and elaborate M1.1 only using the official microtask template. Establish the local build environment before creating an app. If the owner instead invokes BLACK SHEEP WALL, follow MAP.md as a separate authorized operation.

## Known unknowns

Android phone USB host support, actual serial bridge, bootloader control, minimum Android OS, available SDK/toolchain, flashing library and upstream image offsets are unverified. No schedule, runtime state, package promotion or hardware test is implied by this roadmap.
