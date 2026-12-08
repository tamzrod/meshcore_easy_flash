# Android M1 diagnostic app

Read-only USB feasibility build for the Heltec WiFi LoRa 32 V2 (ESP32 + SX1276).
It lists USB devices, requests USB permission, opens a serial transport, and
reads the ESP32 chip magic, base MAC and flash JEDEC ID. It never erases or
writes flash.

## Build

Requirements: JDK 17 or newer, Android SDK platform 34 and build-tools 34.0.0.
The Gradle wrapper pins Gradle 8.9.

```sh
export JAVA_HOME=/path/to/jdk
export ANDROID_HOME=/path/to/android-sdk
./gradlew test :app:assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

A prebuilt copy of the current debug build is committed at
`dist/meshcore-easy-flash-0.1.0-m1-debug.apk` with `dist/SHA256SUMS`. It is a
debug build for owner testing, not a release.

Install on a phone with USB debugging enabled:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Use

1. Connect the board with a USB data cable. A charge-only cable will not work.
2. Open the app and grant USB access when asked.
3. Tap `Read identity`.

Expected for the initial board: a Silicon Labs CP210x bridge (`10C4:EA60`),
ESP32 chip magic `0x00F01D83`, a base MAC, and a Winbond or GigaDevice JEDEC ID.
A bridge ID only identifies the USB chip; it does not prove the board model.

If ROM sync fails, use the manual bootloader fallback: hold BOOT (GPIO0), tap
RESET (EN), release BOOT, then tap `Read identity` again.

## Modules

- `core` is a plain Kotlin/JVM library: SLIP framing, ESP32 ROM command client,
  flash ID decoding and USB bridge classification. Its tests run without a device.
- `app` is the Android UI and USB host integration. `usb-serial-for-android`
  provides the CP210x, CH34x, FTDI and CDC-ACM transports.

## Verification status

Unit tests and APK assembly pass in the build container. No phone, cable or
board was attached, so USB permission, enumeration, serial transport, control
lines and ROM reads are NOT_RUN physical tests. The M1 gate stays open until the
owner runs this APK on real hardware. No firmware write is implemented.
