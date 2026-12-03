# Architecture: RemotePad (a rebuild of Remote Gamepad's core features)

## Stack

| layer | choice | why |
| --- | --- | --- |
| android app | Kotlin + Jetpack Compose (Android 9+ / API 28+) | Native zero-bridge multi-touch (`pointerInput` / `MotionEvent`), direct `DatagramSocket` UDP, native `SensorManager` gyro fusion, and Android SDK is installed locally |
| windows pc receiver | C# / .NET 8 (`net8.0-windows`) + WPF + `NotifyIcon` | .NET 8.0 SDK is installed locally; built-in Windows tray support, low-GC sockets, and first-class ViGEmBus bindings |
| virtual gamepad driver | ViGEmBus + `Nefarius.ViGEm.Client` (NuGet) | Standard open-source Windows kernel driver for native XInput Xbox 360 (4 slots) and DualShock 4 emulation with rumble callbacks |
| transport & discovery | LAN UDP Broadcast (`47900`) + Local TCP JSON (`47901`) + Binary UDP input stream (`47902`) + `adb reverse` USB bridge | Sub-15ms Wi-Fi input latency and zero extra USB Android drivers via `adb reverse` over loopback |
| local database | SQLite (Room on Android, `Microsoft.Data.Sqlite` on Windows) | One embedded relational schema (`replica/schema.sql`), 100% offline-first, zero cloud server required |
| layout sharing | Stateless deflate + base64url deep link (`remotepad://layout/v1/<payload>`) + QR code | Zero hosting cost and works offline via any messaging app or QR scan |
| qr & camera | CameraX + ML Kit Barcode Scanning (Android) / `QRCoder` (Windows) | Reliable offline QR generation on PC and scanning on Android |
| auth / payments / email / cloud hosting | None (local-first open-source) | Paired via ephemeral LAN QR/6-digit session token; no monetization or cloud accounts in scope |

## Schema

Tables: 7. Access rules: Data-layer repository checks + OS per-user storage sandbox + LAN pairing-token guard on every TCP/UDP control and input message.

See [schema.sql](file:///C:/Users/ASUS/.gemini/antigravity/scratch/remote-gamepad-clone/replica/schema.sql) for the full SQLite 3 schema (`PRAGMA foreign_keys = ON;`), UTC ISO-8601 timestamps, `ON DELETE` rules, and indexes.

Hard database constraints:
- **Slot exclusivity (`ux_active_player_slot`)**: partial unique index on `pairing_sessions (profile_id, player_slot) where status in ('pairing', 'connected', 'reconnecting')` guarantees two phones can never claim the same XInput player slot (1–4) simultaneously.
- **Idempotent device reconnect (`ux_active_client_device`)**: partial unique index on `pairing_sessions (profile_id, client_device_id) where status in ('pairing', 'connected', 'reconnecting')` ensures a reconnecting phone reclaims its existing session instead of leaking slots.
- **Single default layout (`ux_layouts_single_default`)**: partial unique index on `layouts (profile_id) where is_default = 1`.
- **Import deduplication (`ux_shared_layout_history_dedup`)**: unique index on `shared_layout_history (profile_id, direction, payload_hash)`.

## API

14 protocol, local IPC, and deep-link routes across flows `F01`–`F08`:

| method path | does | who | input | output | flow |
| --- | --- | --- | --- | --- | --- |
| `UDP :47900 DISCOVER_REQ` | Broadcasts LAN host lookup | Android client | `{proto_v, client_id}` | `DISCOVER_RES` | F02 |
| `UDP :47900 DISCOVER_RES` | Announces host name, IP, ports, free slots | Windows host | `{host_id, name, tcp_port, udp_port, free_slots}` | Discovered host card | F02 |
| `TCP :47901 /pair` | Authenticates token & leases player slot 1–4 | Android client (Wi-Fi or USB `127.0.0.1`) | `{client_id, device_name, pair_token, preferred_slot?, transport}` | `{session_id, player_slot, udp_port, session_key, emulation_mode}` | F02, F03, F08 |
| `TCP :47901 /heartbeat` | Keeps session alive & measures RTT ping ms | Android client | `{session_id, client_ts_ms}` | `{server_ts_ms, player_slot, status}` | F02, F03, F07 |
| `TCP :47901 /session/config` | Updates active slot emulation mode or recenter metadata | Android client | `{session_id, emulation_mode?, gyro_enabled?}` | `{ok, player_slot}` | F04, F07 |
| `TCP :47901 /disconnect` | Releases player slot & unplugs virtual gamepad cleanly | Android client or Windows host | `{session_id, reason}` | `{ok}` | F02, F08 |
| `UDP :47902 INPUT_FRAME (32B)` | Streams 60–125Hz controller & gyro state to ViGEmBus | Paired Android client | `magic(2) ver(1) slot(1) seq(4) ts(4) btn(2) lx(2) ly(2) rx(2) ry(2) lt(1) rt(1) steer(2) mac(6)` | None (fire-and-forget; fed to XInput) | F02, F03, F04, F08 |
| `TCP :47901 /input/frame` | Fallback framed input over USB `adb reverse` (`TCP_NODELAY`) | Paired Android client (USB) | Same 32B frame length-prefixed | None | F03 |
| `LOCAL vigem.check_install` | Detects ViGEmBus driver & launches guided installer | Windows UI (`S12`) | `{}` | `{installed, version, test_slot_ok}` | F01 |
| `LOCAL firewall.ensure_rule` | Checks/adds Windows Defender inbound rule for 47900–47902 | Windows UI (`S12`, `S14`) | `{tcp_port, udp_port}` | `{allowed, requires_elevation}` | F01, F07 |
| `LOCAL usb.adb_bridge` | Detects USB Android devices & runs `adb reverse tcp:47901 tcp:47901` | Windows USB watcher | `{serial}` | `{bridged, serial, state}` | F03 |
| `LOCAL monitor.subscribe` | Streams live XInput state, Hz, and ping ms to PC UI | Windows UI (`S13`) | `{player_slot}` | In-process state stream | F07 |
| `LOCAL layout.save` | Persists layout & controls transactionally in Android Room DB | Android UI (`S07`, `S08`) | `Layout + LayoutControl[]` | `{layout_id, updated_at}` | F05 |
| `URI remotepad://layout/v1/<payload>` | Encodes/decodes deflate+base64url shared layout (`<= 8 KB`) | Android OS Intent / QR (`S09`) | Encoded payload string | Validated `Layout` preview | F06 |

Push events (PC -> Phone):
- `TCP :47901 RUMBLE_EVENT`: forwards ViGEmBus `FeedbackReceived` (`large_motor`, `small_motor`, `duration_ms`) to Android `VibratorManager`.
- `TCP :47901 SLOT_REVOKED`: notifies phone immediately when disconnected from `S11` or when the Windows receiver shuts down.

Background jobs / loops:
- `lan_discovery_listener` (continuous UDP `:47900` on Windows): listens for `DISCOVER_REQ` and replies with `DISCOVER_RES`.
- `input_watchdog` (every `50ms` on Windows): zeros analog axes/triggers if a connected slot goes `>250ms` without input frames, and unplugs the virtual controller after `10s` of missed heartbeats.
- `usb_device_poller` (every `2s` on Windows when USB bridge is enabled): runs `adb devices` and establishes `adb reverse` automatically when an Android phone connects.
- `heartbeat_loop` (every `1s` on Android while paired): measures RTT ping ms and triggers the auto-reconnect banner on network drops.

## The parts that bite

- **Real-time UDP latency & out-of-order packets**: Drop packets whose `seq <= last_seq` (with 32-bit wrap-around handling) so stale Wi-Fi frames never overwrite newer button/stick states; set `TCP_NODELAY` on the USB TCP fallback.
- **Neutral-state watchdog on disconnect**: If the phone crashes or Wi-Fi drops mid-turn, stuck sticks/triggers ruin the game; the `50ms` `input_watchdog` forces neutral inputs after `250ms` silence and unplugs ViGEmBus after `10s`.
- **Race conditions (slot claiming & multi-touch)**: Concurrent `/pair` requests are serialized by SQLite `ux_active_player_slot` inside a transaction; on Android, track multi-touch controls strictly by `pointerId` so lifting a thumb off ABXY never cancels an active analog stick.
- **Idempotency**: Reconnecting the same `client_device_id` reuses its leased `player_slot` (`ux_active_client_device`); importing the same `payload_hash` twice is deduplicated via `ux_shared_layout_history_dedup` or prompts to save as a copy.
- **Windows ViGEmBus & game detection**: Some PC games only enumerate XInput controllers at startup; keep the virtual controller plugged in during brief Wi-Fi reconnect windows (`10s` grace) so games do not lose controller focus.
- **Android USB reliability**: `adb reverse` requires USB debugging and user RSA authorization; `S03` must surface clear live states (`cable unplugged`, `authorize RSA prompt on phone`, `bridged`) instead of failing silently.
- **Gyro drift & landscape orientation**: Fuse `TYPE_GAME_ROTATION_VECTOR` (magnetometer-free to avoid magnetic interference) relative to a stored zero-reference quaternion updated on 1-tap `Recenter`, locked to sensor-landscape coordinates.
- **Offline limits & payload bounds**: Shared `remotepad://layout/v1/<payload>` links are capped at `8192` characters, decompressed with strict inflate-size bounds (`64 KB` max), and validated against allowed enum bindings/shapes/ranges before previewing on `S09`.
- **LAN security**: No unauthenticated virtual input injection—pairing requires an ephemeral QR/6-digit `pair_token` (or physical USB trust), and UDP input frames carry a truncated 6-byte HMAC keyed by `session_key`.
- **Clocks & timestamps**: Store database records in UTC ISO-8601 strings, but compute packet rate, RTT ping, and watchdog timeouts strictly from monotonic clocks (`SystemClock.elapsedRealtimeNanos` / `Stopwatch.GetTimestamp`).

## Build order

1. **Vertical slice** (`S01`, `S04`, `S11`; tables `local_profiles`, `host_devices`, `pairing_sessions`; routes `TCP :47901 /pair`, `UDP :47902 INPUT_FRAME`, `ViGEmBus` Slot 1): Ugly end-to-end proof—launch PC receiver, connect Android by IP, press touch buttons/stick, verify `<15ms` live Xbox 360 input in Windows `joy.cpl`.
2. **Must-haves** (by area from `features.csv`):
   - *2a Connection, Discovery & USB* (`S01`, `S02`, `S03`, `S11`; `host_devices`, `pairing_sessions`; `UDP DISCOVER_REQ/RES`, `TCP /pair`, `/heartbeat`, `/disconnect`, `/input/frame`, `LOCAL usb.adb_bridge`): LAN auto-discovery, QR scanner, `adb reverse` USB bridge, and auto-reconnect watchdog.
   - *2b Touch Gamepad, Gyro Steering & Presets* (`S04`, `S05`, `S07`; `layouts`, `layout_controls`; `TCP /session/config`): Multi-touch standard Xbox layout, built-in presets (Xbox, Racing Wheel, Retro D-Pad), and sensor-fused gyro tilt-to-steer with 1-tap recenter.
   - *2c Custom Layout Editor & Link Sharing* (`S07`, `S08`, `S09`; `layouts`, `layout_controls`, `shared_layout_history`; `LOCAL layout.save`, `URI remotepad://layout/v1/<payload>`): Drag/resize/reshape/recolor/rebind canvas editor with snap grid, QR/URL export, and incoming preview/import.
3. **Should-haves** (`S06`, `S10`, `S12`, `S13`, `S14`; `app_settings`; `LOCAL vigem.check_install`, `firewall.ensure_rule`, `monitor.subscribe`): 4-player couch co-op slots, Windows driver/firewall wizard, live input monitor, system tray & auto-start, in-game quick menu overlay, and stick/gyro deadzone + haptic tuning.
4. **Could-haves & fixes from `/replica-entrepreneur`** (`TCP RUMBLE_EVENT`, `DS4` mode, keep-awake/immersive lock, per-control opacity & notch safe-area snapping, extra flight/driving sim toggle & centering slider controls, plus any prioritized complaint fixes once `/replica-entrepreneur` runs).
