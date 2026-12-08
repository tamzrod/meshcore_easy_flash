# firmware

## Scope
Firmware provenance, matching and flash safety, not transport implementation.

## Facts
Official source meshcore-dev/MeshCore releases; direct upstream assets, explicit device/role/image matching, stable compatible release rather than global latest. Initial role Repeater. README documents Heltec_v2_repeater merged and application image examples; this map does not independently verify current upstream assets. Validate length, format, trusted digest if supplied; distinguish authenticity. Verify offsets/erase policy before writes, require authorization for hardware writes, avoid default full erase, verify content and boot separately. M1 no writes.

## Unknown
Actual upstream layout, exact offsets, erase policy, compatible library, live release metadata and real-device verification. Evidence: README.md firmware policy; ROADMAP.md M2/M3.
