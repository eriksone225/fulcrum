# Test plan: RemotePad (Remote Gamepad clone)

Build: 4045d6c  Date: 2026-12-03  Env: local, SQLite seed + localhost TCP/UDP sockets

| case | flow | type | steps | expected | auto | result |
| --- | --- | --- | --- | --- | --- | --- |
| F01-H1 | F01 Windows PC setup | happy | Launch `RemotePad.Windows.exe`, open Driver & Firewall (`S12`), check status | Dashboard (`S11`) renders QR/PIN/IP; Wizard reports ViGEmBus & firewall status | manual | MANUAL |
| F01-E1 | F01 Windows PC setup | edge: hot-swap driver | Start `ReceiverEngine` on simulated backend, pair slot 1, call `SwapBackend(newBackend)` (`RecheckDriver_Click`) | Existing slot 1 plugged into new backend; UDP inputs & rumble flow through new backend | e2e (xUnit) | PASS |
| F01-N1 | F01 Windows PC setup | negative: admin denied | Click "Allow Ports in Firewall" without admin elevation | Graceful error message shown; app does not crash | manual | MANUAL |
| F02-H1 | F02 Wi-Fi pair & play | happy | Send UDP `:47900 DISCOVER_REQ`, pair over TCP `:47901` with valid PIN, stream UDP `:47902` | Host responds with `DISCOVER_RES`; Slot 1 leased; buttons & sticks reach virtual backend | e2e (xUnit + JUnit) | PASS |
| F02-H2 | F02 Wi-Fi pair & play | happy: QR URI | Parse `remotepad://pair?ip=192.168.1.42&port=47901&pin=482910` via `PairUriParser` | Extracts IP, port, and 6-digit PIN cleanly and opens `S02` pre-filled | e2e (JUnit) | PASS |
| F02-E1 | F02 Wi-Fi pair & play | edge: main-thread UDP | Call `RemotePadClient.sendInputFrame` from caller thread after pairing | Returns immediately; 32B HMAC packet arrives off-thread without `NetworkOnMainThreadException` | e2e (JUnit) | PASS |
| F02-E2 | F02 Wi-Fi pair & play | edge: silence watchdog | Stream active button press, then stop sending frames for `>250ms` | Virtual controller resets all axes/triggers/buttons to neutral | e2e (xUnit) | PASS |
| F02-E3 | F02 Wi-Fi pair & play | edge: out-of-order UDP | Send sequence `10` then stale sequence `8` | Stale packet `8` ignored; state stays on packet `10` | e2e (xUnit) | PASS |
| F02-N1 | F02 Wi-Fi pair & play | negative: wrong PIN | Pair with invalid 6-digit PIN | PC returns `invalid_pair_token`; Android stays on `S02` showing error with inputs intact | e2e (xUnit) | PASS |
| F03-H1 | F03 USB wired play | happy | Connect phone over USB (`adb reverse`), pair with `transport="usb"`, send `/input/frame` | Virtual controller receives exact buttons, triggers, and sticks over TCP fallback | e2e (xUnit) | PASS |
| F03-E1 | F03 USB wired play | edge: unauthorized phone | Plug phone with USB debugging RSA prompt pending (`7PW4HUMBE6YX4HZ9`) | `UsbAdbBridgeService` reports `UnauthorizedDevice` prompt guidance; once authorized `adb reverse tcp:47901` succeeds | manual | PASS (adb reverse verified on 7PW4HUMBE6YX4HZ9; APK install needs MIUI Install-via-USB) |
| F03-N1 | F03 USB wired play | negative: unplugged cable | Disconnect USB cable during play | Input pauses cleanly, watchdog neutralizes slot, reconnect banner appears | manual | MANUAL |
| F04-H1 | F04 Gyro steering | happy | Switch to `Racing Wheel (Gyro)` (`S05`), tilt phone without touching buttons, tap `Recenter` | 60Hz transmitter streams live `gyroSteer` axis; recenter zeroes angle; PC switches mode | e2e (xUnit + JUnit) | PASS |
| F04-E1 | F04 Gyro steering | edge: held gas + tilt | Hold throttle pedal steady `>300ms` while tilting steering | 60Hz heartbeat keeps throttle pressed; watchdog never resets mid-corner | e2e (JUnit + code) | PASS |
| F04-N1 | F04 Gyro steering | negative: no gyro sensor | Open `S05` on device with `sensorAvailable = false` | Clear warning shown; no crash | manual | MANUAL |
| F05-H1 | F05 Layout editor | happy | Verify default `Xbox Standard` quadrants (`LT/LB` top-left, `RT/RB` top-right, `LS/D-Pad`, `ABXY/RS`) and edit controls | All 16 Xbox controls present in confirmed positions; editor saves custom copy | e2e (JUnit) | PASS |
| F05-E1 | F05 Layout editor | edge: emoji & 60+ char name | Encode/save layout named `"Drift 🏎️ Café — 60+ chars..."` | Preserves UTF-8 emoji/accents and truncates cleanly at 48 chars without crash | e2e (JUnit) | PASS |
| F05-N1 | F05 Layout editor | negative: discard guard | Edit layout and press Back without saving | Discard confirmation modal prevents accidental data loss | manual | MANUAL |
| F06-H1 | F06 Share & import layout | happy | Export `Xbox Standard` via `LayoutShareCodec.encode`, decode on recipient | Exact round-trip of layout name, gyro flag, and all 16 controls under `8192` chars | e2e (JUnit) | PASS |
| F06-E1 | F06 Share & import layout | edge: 64-control max | Encode and decode a 64-control custom layout | Succeeds within `8192` char cap and `64 KB` inflate cap | e2e (JUnit) | PASS |
| F06-N1 | F06 Share & import layout | negative: malformed / >8KB | Decode `https://evil.example/foo`, bad base64, 0-control JSON, or `>8192` char URL | All rejected cleanly with `Result.isFailure` | e2e (JUnit) | PASS |
| F07-H1 | F07 PC monitor & rumble | happy | Send heartbeat with `ping_ms`, trigger backend rumble | PC reports exact RTT `PingMs` and sends `RUMBLE_EVENT` over TCP to phone | e2e (xUnit) | PASS |
| F07-E1 | F07 PC monitor & rumble | edge: skewed clocks | Send `client_ts_ms` skewed 60s behind PC clock alongside `ping_ms = 11` | `PingMs` stays `11`, not `60000` | e2e (xUnit) | PASS |
| F08-H1 | F08 4-player couch co-op | happy | Pair 4 phones concurrently (`phone-1..4`), disconnect slot 2, pair `phone-5` | Slots 1–4 isolated; `phone-5` takes freed slot 2 without disrupting 1, 3, or 4 | e2e (xUnit) | PASS |
| F08-E1 | F08 4-player couch co-op | edge: idempotent reconnect | Reconnect `phone-2` with same `client_device_id` | Reclaims existing slot 2 session instead of leaking a new slot | e2e (xUnit) | PASS |
| F08-N1 | F08 4-player couch co-op | negative: 5th phone | Pair 5th phone when all 4 slots are active | Host rejects 5th phone cleanly; slots 1–4 remain unaffected | e2e (xUnit) | PASS |
