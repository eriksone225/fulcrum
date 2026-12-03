# Fulcrum

Open-source, ad-free Android-to-Windows virtual Xbox 360 and DualShock 4 controller with ultra-low-latency Wi-Fi and USB transport, gyro steering, CameraX QR pairing, and a full layout editor.

## Downloads

Prebuilt binaries for Windows and Android are published on the [GitHub Releases](https://github.com/eriksone225/fulcrum/releases/latest) page:

| Platform | Artifact | Notes |
| -------- | -------- | ----- |
| **Windows PC Receiver** | `Fulcrum-v1.0.2-windows-x64.exe` | Standalone Windows 10/11 x64 executable (no `.NET` install needed; requires [ViGEmBus](https://github.com/nefarius/ViGEmBus/releases)) |
| **Android Controller** | `Fulcrum-v1.0.2-android.apk` | Sideloadable APK for Android 9+ (`minSdk 28`) |

## Features

- **Virtual Xbox 360 & DualShock 4 Emulation**: Powered by ViGEmBus on Windows for native plug-and-play XInput and DirectInput support across up to 4 concurrent player slots.
- **Ultra-Low-Latency Transport**: 32-byte HMAC-SHA256 authenticated binary UDP input packets (`:47902`) paired with JSON/TCP control (`:47901`), LAN UDP discovery (`:47900`), and USB `adb reverse` fallback.
- **250 ms Neutral-State Watchdog**: Automatically resets axes and buttons to neutral if the connection drops mid-session.
- **Xbox-Style Plus D-Pad & Arcade Violet UI**: Ergonomic tactile Xbox default layout featuring a dedicated `PlusDpad`, triggers/bumpers, sticks, and face buttons in a dark `#0B0A14` / `#A78BFA` theme.
- **Live Camera QR Pairing**: Built-in CameraX + ZXing QR code scanner on Android pairs instantly with the Windows tray server's pairing QR code.
- **Gyro Steering & 1-Tap Recenter**: Uses Android `TYPE_GAME_ROTATION_VECTOR` to steer smoothly with instant zeroing.
- **Freeform Layout Editor & Share Links**: Drag, resize, add, and share custom controller layouts via compact stateless `remotepad://layout/v1/...` links.

## Repository Structure

```text
├── windows/    # .NET 8 tray host, protocol core, ViGEmBus driver bridge, SQLite store, xUnit tests
├── android/    # Kotlin + Jetpack Compose Android controller app, CameraX QR scanner, JUnit tests
└── replica/    # Architecture, design tokens, brand guidelines, test plans, and parity reports
```

## Requirements

### Windows Host
- Windows 10 / 11
- [.NET 8 SDK](https://dotnet.microsoft.com/download/dotnet/8.0)
- [ViGEmBus driver](https://github.com/nefarius/ViGEmBus/releases) installed on the host machine

### Android Client
- Android 9+ (`minSdk 28`)
- JDK 17 or 21 (e.g., Android Studio JBR) and Android SDK to build from source

## Getting Started

### 1. Run & Test the Windows Host

```powershell
# Run unit and live ViGEmBus integration tests
dotnet test windows/RemotePad.sln

# Build the Windows tray application
dotnet build windows/RemotePad.Windows/RemotePad.Windows.csproj --configuration Release
```

Launch the built tray executable to display the pairing PIN, QR code, and player slot status.

### 2. Build & Test the Android App

```powershell
cd android
./gradlew testDebugUnitTest assembleDebug
```

Install the generated APK (`android/app/build/outputs/apk/debug/app-debug.apk`) onto your Android device, scan the Windows tray QR code (or connect via LAN discovery / USB `adb reverse`), and start playing.

## Network Ports

| Port | Protocol | Purpose |
| ---- | -------- | ------- |
| `47900` | UDP | LAN host discovery |
| `47901` | TCP | JSON pairing & control channel (also supported over USB `adb reverse`) |
| `47902` | UDP | 32-byte HMAC-SHA256 authenticated binary input stream |

## License

Released under the [MIT License](LICENSE).
