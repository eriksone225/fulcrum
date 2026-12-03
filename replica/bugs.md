# Bug Reports: RemotePad

### BUG-001: Android Wi-Fi UDP input sends execute on UI Main thread

- Severity: S1
- Flow / case: F02 / F02-E1
- Screen: S04, S05
- Build: ed2f8d4  Device: Android 9+ (API 28+)
- Steps
1. Pair Android app to Windows PC over Wi-Fi (`S02` -> `S04`).
2. Touch any button or drag an analog stick on `S04`.
- Expected: UDP `INPUT_FRAME` packet is transmitted asynchronously off the Main thread to `:47902`.
- Actual: `RemotePadClient.sendInputFrame` calls `DatagramSocket.send(...)` synchronously inside Compose `pointerInput` on the Main thread, causing `NetworkOnMainThreadException` (silently swallowed by `runCatching`).
- Evidence: `android/app/src/main/java/com/remotepad/core/network/RemotePadClient.kt:197-201`
- Suspected cause: Missing background single-thread executor/dispatcher for UDP packet transmission.
- Status: fixed in 4045d6c

### BUG-002: Held touch inputs time out on 250ms watchdog and tilt-only steering sends zero frames

- Severity: S1
- Flow / case: F04 / F04-E1
- Screen: S04, S05
- Build: ed2f8d4  Device: Android 9+ (API 28+)
- Steps
1. Hold a button or throttle pedal steady on `S04`/`S05` for `>300ms` without moving your finger, or tilt the phone in `S05` without touching the screen.
2. Observe Windows Input Monitor (`S13`).
- Expected: Phone maintains ~60Hz packet transmission so held buttons stay active and pure gyro tilt steers smoothly.
- Actual: `GamepadPlayScreen` only invokes `onPacketUpdate` inside pointer events, so held controls reset to neutral after `250ms` and tilt-only gyro sends zero frames.
- Evidence: `android/app/src/main/java/com/remotepad/ui/screens/GamepadPlayScreen.kt:95-109`
- Suspected cause: No continuous 60Hz `LaunchedEffect` transmitter loop tracking latest touch + gyro snapshot.
- Status: fixed in 4045d6c

### BUG-003: Rechecking ViGEmBus driver in Windows Wizard does not update ReceiverEngine backend

- Severity: S2
- Flow / case: F01 / F01-E1
- Screen: S12 -> S11
- Build: ed2f8d4  Device: Windows 10/11 (.NET 8 WPF)
- Steps
1. Launch `RemotePad.Windows.exe` without ViGEmBus installed (`SimulatedGamepadBackend` active).
2. Install ViGEmBus and click "Re-check Driver" on `S12`.
- Expected: `ReceiverEngine` switches to the newly created `ViGEmGamepadBackend` and plugs any active slots into it.
- Actual: `MainWindow.RecheckDriver_Click` assigns `_backend = probe`, while `ReceiverEngine._backend` is `readonly` and continues using the disposed old backend.
- Evidence: `windows/RemotePad.Windows/MainWindow.xaml.cs:319-332`, `windows/RemotePad.Core/Networking/ReceiverEngine.cs:48`
- Suspected cause: `ReceiverEngine` lacked a thread-safe `SwapBackend(IVirtualGamepadBackend)` method.
- Status: fixed in ccd30b1

### BUG-004: Heartbeat RTT calculation compares unsynchronized phone and PC wall clocks

- Severity: S3
- Flow / case: F07 / F07-E1
- Screen: S11, S13
- Build: ed2f8d4  Device: Windows + Android
- Steps
1. Pair a phone whose system clock differs from the Windows PC clock by even 500ms.
2. Wait 1 second for `/heartbeat` and inspect `PingMs` on `S11`/`S13`.
- Expected: `PingMs` reflects actual network round-trip latency (e.g., `1–15 ms` on LAN).
- Actual: `ReceiverEngine.HandleHeartbeat` computes `Math.Abs(DateTimeOffset.UtcNow.ToUnixTimeMilliseconds() - req.ClientTsMs)`, recording clock skew instead of RTT.
- Evidence: `windows/RemotePad.Core/Networking/ReceiverEngine.cs:350-355`
- Suspected cause: Android measures true RTT from echoed `server_ts_ms` but did not forward `ping_ms` in `/heartbeat` for the PC to display.
- Status: fixed in ccd30b1 + 4045d6c

### BUG-005: Manual Connect loses typed fields on wrong PIN and ignores remotepad://pair deep links

- Severity: S3
- Flow / case: F02 / F02-H2, F02-N1
- Screen: S02
- Build: ed2f8d4  Device: Android 9+
- Steps
1. Open `S02`, enter valid IP/port and wrong 6-digit PIN, tap `Pair & Play`; or open a `remotepad://pair?...` intent link.
- Expected: Failed pairing keeps user on `S02` with inline error and preserved fields; `remotepad://pair?...` pre-fills `S02`.
- Actual: `MainActivity` navigates back to `Home` on pairing failure, and `handleIncomingIntent` ignores `remotepad://pair` links.
- Evidence: `android/app/src/main/java/com/remotepad/MainActivity.kt:186-188, 336-341`
- Suspected cause: Missing `isConnecting` / `connectionError` feedback on `S02` and missing `PairUriParser` hook in `MainActivity`.
- Status: fixed in 4045d6c

---

## To check (manual hardware pass)

- Live `ViGEmBus` kernel driver plug-in and Xbox 360 enumeration in `joy.cpl` on Windows.
- Physical Android phone USB debugging authorization (`7PW4HUMBE6YX4HZ9` currently `authorizing`) and `adb reverse` wired play.
- Physical device `TYPE_GAME_ROTATION_VECTOR` gyroscope tilt-to-steer feel and 1-tap recenter on a real phone.
