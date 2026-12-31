# Android Companion for Windows BluetoothManager

## Overview
This is a complete Kotlin + Jetpack Compose (Material 3, RTL Hebrew) foundation designed to pair with the Windows 10 **BluetoothManager** desktop app over **Bluetooth RFCOMM only** (no Wi-Fi required).

## Android SDK Choices
- **`minSdk = 24` (Android 7.0 Nougat)**
  - Earliest version with `AccessibilityService.dispatchGesture` (required for remote tap/swipe control without root).
  - Supports `MediaProjection` (screen capture) and full Jetpack Compose + Material 3.
- **`compileSdk / targetSdk = 35` (Android 15)**
  - Includes Android 12+ `BLUETOOTH_CONNECT`/`BLUETOOTH_SCAN` and Android 14+ `FOREGROUND_SERVICE_MEDIA_PROJECTION`.

## Exact Binary Protocol (MUST stay byte-for-byte compatible with Windows `RemoteSessionService.cs`)
- **RFCOMM Service UUID:** `8c7f3a10-5b2e-4f9d-9e6a-1b4c2d8f0a51`
- **Packet Framing:** `[1 byte: RemoteMessageType][4 bytes: Little-Endian Int32 payload length][payload bytes]`
- **Max packet size:** `8 MB`
- **Message Types (`RemoteMessageType`):**
  - `1` = `SessionRequest` (UTF-8 JSON `RemoteControlMessage`)
  - `2` = `SessionResponse` (UTF-8 JSON `RemoteControlMessage`)
  - `3` = `PermissionRequest` (UTF-8 JSON `RemoteControlMessage` — mid-session escalation, e.g. request `Control` while viewing)
  - `4` = `PermissionUpdate` (UTF-8 JSON `RemoteControlMessage` — revoke/update permissions live)
  - `5` = `SessionStop` (UTF-8 JSON `RemoteControlMessage` — immediate stop from either side)
  - `6` = `InputEvent` (UTF-8 JSON `RemoteInputEvent` — normalized `X`/`Y` in `0.0..1.0`)
  - `7` = `ScreenFrame` (raw JPEG bytes)
- **Permissions bitmask (`RemotePermission`):**
  - `0` = `None`
  - `1` = `View`
  - `2` = `Control`
  - `3` = `ViewAndControl`

## Project Structure
- `app/src/main/java/com/bluetoothmanager/companion/model/RemoteSessionModels.kt` — Protocol enums & JSON serialization helpers (`org.json`, zero extra deps).
- `app/src/main/java/com/bluetoothmanager/companion/bluetooth/RemoteSessionManager.kt` — RFCOMM client (connect to PC) & server (accept PC), framing, approval callbacks, dynamic permission update/request, immediate stop.
- `app/src/main/java/com/bluetoothmanager/companion/service/ScreenCaptureService.kt` — `MediaProjection` foreground service with callback lifecycle handling, persistent stop action, JPEG compression and SHA-256 duplicate-frame suppression.
- `app/src/main/java/com/bluetoothmanager/companion/service/RemoteControlAccessibilityService.kt` — `AccessibilityService` translating normalized remote input into taps, completed drag/swipe gestures, focused-field text insertion and Back/Home/Recents actions.
- `app/src/main/java/com/bluetoothmanager/companion/ui/Theme.kt` — Material 3 light/dark theme aligned with Windows Fluent blue accent (`#0078D7`).
- `app/src/main/java/com/bluetoothmanager/companion/MainActivity.kt` — RTL Hebrew UI with paired-device favorites and recent-use sorting, live screen viewer, zoom/pan-aware mouse input, screenshot saving, keyboard/special-key bar, session approval and permission controls.
- The screen-share consent result is checked against the still-active session permission before capture starts. If Android ends a projection, only View is revoked; an existing Control permission is preserved.
- Screenshot saving uses MediaStore on Android 10+ and requests legacy storage permission on Android 7–9.
- The accessibility service can retrieve the currently focused editable field to insert incoming text. This requires the user to explicitly enable the app's accessibility service.

## Remaining integration and validation
1. The Android project currently builds with Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21 and JDK 17. The repository's dedicated GitHub Actions workflow builds, signs and publishes a standalone APK.
2. The Windows `BluetoothManager` counterpart is not included in this Android source archive. Its protocol implementation must recognize `RemoteInputKind.TEXT_INPUT = 6` and the optional `Text` JSON field before the Android keyboard's free-text Send button can be considered end-to-end compatible.
3. Validate the complete RFCOMM session, permission escalation/revocation, MediaProjection start/stop, screenshot saving, accessibility taps/drags/text and install-over-update on real Android devices. CI compilation and APK signature verification do not replace real-device testing.
4. The accessibility service requests window-content access only to locate the focused editable field for text insertion. Users must explicitly enable this capability in Android Settings.
