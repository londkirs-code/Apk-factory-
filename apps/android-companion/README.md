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
- `app/src/main/java/com/bluetoothmanager/companion/service/ScreenCaptureService.kt` — `MediaProjection` foreground service with persistent notification & **"עצור שיתוף"** kill-switch action, JPEG compression (adaptive for Bluetooth), SHA-256 skip-identical-frame check.
- `app/src/main/java/com/bluetoothmanager/companion/service/RemoteControlAccessibilityService.kt` — `AccessibilityService` translating normalized `RemoteInputEvent` into `dispatchGesture` taps/swipes and Back/Home/Recents actions.
- `app/src/main/java/com/bluetoothmanager/companion/ui/Theme.kt` — Material 3 light/dark theme aligned with Windows Fluent blue accent (`#0078D7`).
- `app/src/main/java/com/bluetoothmanager/companion/MainActivity.kt` — RTL Hebrew UI: paired PC selector, **צפייה במסך** / **שליטה בלבד** / **צפייה + שליטה** buttons, live JPEG viewer with touch-to-input, approval dialogs, floating session bar (**בקש שליטה**, **כבה שליטה**, **עצור הכל**), and runtime permission buttons.

## Build & Finishing Checklist for the Android Agent
1. Open `AndroidCompanion/` in Android Studio (AGP 8.7.3, Kotlin 2.0.21, JDK 17) and sync Gradle (generates `gradlew` if missing).
2. Add launcher icon assets under `res/mipmap-*` (Bluetooth circle `#0078D7` matching the Windows app).
3. Wire `MediaProjectionManager.createScreenCaptureIntent()` launcher in `MainActivity` to start `ScreenCaptureService` when the PC requests `View` permission on the phone.
4. Add `MouseDown` → `MouseUp` drag/swipe buffering in `RemoteControlAccessibilityService` if smoother dragging is desired (basic tap & swipe are already implemented).
5. Test on a real Android device paired with the Windows `BluetoothManager` app over Bluetooth.
6. Build release/debug APK (`./gradlew assembleDebug`).
