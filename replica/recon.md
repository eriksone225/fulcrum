# Recon map: Remote Gamepad (Android + Windows PC)

Scope: Core loop + Layout Editor (Wi-Fi/USB virtual gamepad, gyro steering, custom layouts & link sharing)
For: Personal / open-source project
Date: 2026-12-03

## Sources

| # | source | URL | notes |
| --- | --- | --- | --- |
| 1 | marketing site | https://remotegamepad.com/ | Positioning, core loop, supported devices, layout editor & link sharing, controller forwarding, freemium trial/ads/premium model, privacy policy link |
| 2 | pc companion page | https://remotegamepad.com/pc/ | Windows 10/11, Linux (x64/ARM64), macOS, and Steam installers; iOS USB dependency notes (`Apple Devices` / `iTunes` / `AppleMobileDeviceSupport`) |
| 3 | google play listing | https://play.google.com/store/apps/details?id=com.remotegamepad | Android 9+ requirement, feature pitch, 3.8 rating / 5.17K reviews, Oct 2026 update, public user feedback (Wi-Fi latency, USB debugging reliability, ~$1 one-time Pro unlock, physical controller forwarding, flight-sim slider/toggle requests) |
| 4 | apple app store listing | https://apps.apple.com/us/app/remote-gamepad/id6448859108 | Cross-check of mobile feature copy and parity across platforms |
| 5 | steam store listing | https://store.steampowered.com/app/4283250/Remote_Gamepad/ | Windows 10 x64+ receiver requirements and auto-Pro unlock behavior |
| 6 | clean-room compliance note | https://remotegamepad.com/ | Public sources only; no binary/JS bundle inspection, no private protocol capture, and no account-gated ToS issues |

## Core loop

Turn an Android phone into a low-latency virtual Xbox/PC game controller over Wi-Fi or USB—with customizable touch layouts and tilt-to-steer gyro controls—to play controller-supported Windows PC games without buying a physical gamepad.

## Screens

| ID | screen | route / how to reach | purpose | key components | states seen |
| --- | --- | --- | --- | --- | --- |
| S01 | Mobile Home / Device Discovery | Android launch screen | Discover and select a Windows PC receiver over Wi-Fi or switch to USB | DeviceCard, ConnectionStatusPill, Wi-Fi/USB tab switcher, QR/manual IP Button | empty, scanning, filled, error/offline |
| S02 | Manual Connect & QR Scanner Modal | From `S01` QR/manual IP button | Pair with a PC when LAN auto-discovery is unavailable or blocked | QrPairingCard scanner view, IP/port inputs, optional pairing PIN input, Button | permission prompt, permission denied, scanning, filled form, invalid/timeout error |
| S03 | USB Setup & Connection Sheet | From `S01` USB tab | Guide cable/USB bridge setup and establish a wired Android-to-PC link | BottomSheet, step checklist, live USB bridge indicator, retry Button | cable unplugged, permission pending, connected, error |
| S04 | Active Gamepad Play Screen | From `S01` after pairing | Full-screen multi-touch virtual Xbox 360 controller during gameplay | TouchControl (dual analog sticks, D-pad, ABXY, LB/RB/LT/RT, Start/Back/Guide), ConnectionStatusPill, quick-menu handle | connected/active, pressed multi-touch, reconnecting banner, disconnected modal |
| S05 | Steering Wheel / Gyro Play Screen | From `S04`/`S06` or racing preset | Use phone tilt/rotation as a steering wheel with pedals and shift paddles | Live steering angle gauge, TouchControl (throttle/brake pedals, shift paddles), Recenter Button, ConnectionStatusPill | active/calibrated, steering left/right, recentering, sensor unavailable error, reconnecting |
| S06 | In-Game Quick Menu Overlay | Edge drawer from `S04`/`S05` | Switch layouts, recenter gyro, adjust opacity/haptics, open editor, or disconnect mid-game | BottomSheet / side drawer, layout quick-picker, SliderControl, ToggleSwitch, Button | open, collapsed, disconnected |
| S07 | Layout Library | From `S01` or `S06` | Browse built-in presets and manage custom touch layouts | Layout card list, create/duplicate/rename/delete/share/import actions, Toast | presets only, filled, importing, invalid link error, delete confirm |
| S08 | Layout Editor | From `S07` or `S06` | Create or customize button positions, sizes, shapes, colors, and bindings | LayoutCanvasGrid, control palette, PropertyInspectorSheet, undo/redo/preview/save Button | blank canvas, editing, control selected, bounds/overlap warning, unsaved-changes confirm |
| S09 | Share / Import Layout Sheet | From `S07`/`S08` or deep link | Export a custom layout as a shareable link/QR or preview an incoming shared layout | QrPairingCard / share link box, layout preview card, copy/import Button | ready to copy/share, incoming preview, malformed/incompatible schema error, saved |
| S10 | Mobile Settings | From `S01` settings icon | Configure transport defaults, haptics, gyro/stick tuning, and player slot preference | ToggleSwitch, SliderControl, gyro calibration button, preferred slot selector | default, modified, calibrating |
| S11 | Windows PC Receiver Dashboard | Desktop app main window | Display pairing info, driver health, and connected Android player slots (1–4) | QrPairingCard (LAN IP/port + QR), USB bridge status, ViGEmBus health badge, PlayerSlotCard (1–4) | driver missing warning, empty/waiting, 1–4 connected, port/firewall error |
| S12 | Windows Driver & Firewall Setup Wizard | First run or from `S11` warning banner | Verify or guide ViGEmBus virtual controller driver and Windows Firewall local rule setup | Step checklist, driver check/install Button, firewall check Button, virtual Xbox 360 test status | checking, driver missing, installing, verified, admin-elevation denied error |
| S13 | Windows Live Input Monitor | From `S11` slot inspect action | Verify virtual Xbox 360 stick, trigger, button, and steering inputs in real time | InputVisualizer, packet rate Hz readout, ping ms gauge, Button | idle, live input, high-latency warning, disconnected |
| S14 | Windows Settings & System Tray Menu | From `S11` settings or Windows tray icon | Manage tray minimize, auto-start, ports, virtual controller type, and USB bridge | TrayMenu, ToggleSwitch, port input, Xbox 360 / DualShock 4 selector, firewall check Button | open, tray-minimized, port-in-use error |

## Flows

```
F01 First-time Windows PC setup
    S12 -> S11
    happy path clicks: 3
    edge: ViGEmBus not installed, UAC elevation denied, Windows Firewall blocks local UDP/TCP port

F02 Pair Android over Wi-Fi and play
    S01 -> [S02] -> S04
    happy path clicks: 2 (auto-discovery) / 3 (QR scan)
    edge: phone and PC on different subnets, AP isolation enabled, camera permission denied for QR scan, PC port blocked

F03 Connect Android over USB
    S01 -> S03 -> S04
    happy path clicks: 3
    edge: charge-only USB cable, USB debugging disabled or unauthorized RSA prompt, Windows ADB/accessory bridge busy

F04 Switch to Gyro Steering Wheel & recenter
    S04 -> S06 -> S05
    happy path clicks: 3
    edge: device lacks gyroscope sensor, drift after rotation requiring 1-tap recenter, screen rotation lock mismatch

F05 Create and customize a touch layout
    S01 -> S07 -> S08 -> S04
    happy path clicks: 6
    edge: overlapping controls, control dragged off-screen or into notch cutout, navigating away with unsaved edits

F06 Share and import a custom layout via link
    S07 -> S09 -> [recipient opens link] -> S09 -> S07
    happy path clicks: 3 (sender) / 2 (recipient)
    edge: truncated or malformed URL payload, incompatible layout schema version, duplicate layout name collision

F07 Verify controller inputs & diagnose latency on PC
    S11 -> S13 -> S14
    happy path clicks: 2
    edge: game ignores second controller slot, Wi-Fi jitter spikes, port conflict with another local app

F08 Local couch co-op with 2-4 phones
    S11 + multiple S01 -> S04
    happy path clicks: 2 per additional player
    edge: all 4 XInput slots occupied, one player disconnects mid-match and reconnects to retain slot
```

## Components

| component | variants | states | used on |
| --- | --- | --- | --- |
| Button | primary, secondary, ghost, danger, icon | default, hover, focus, pressed, disabled, loading | all |
| TouchControl | analog-stick, dpad, face-button, bumper, trigger, system-button, pedal, paddle | idle, pressed, multi-touch-active, selected-in-editor, disabled | S04, S05, S08 |
| DeviceCard | discovered-wifi, recent-host, usb-device | idle, connecting, connected, unreachable | S01 |
| ConnectionStatusPill | wifi, usb, reconnecting, offline | connected-good, high-latency, reconnecting, disconnected | S01, S04, S05, S11 |
| QrPairingCard | host-display, mobile-scanner, share-layout | ready, scanning, permission-denied, expired/error | S02, S09, S11 |
| LayoutCanvasGrid | landscape-16x9, landscape-wide | idle, snapping, bounds-warning, safe-area-overlay | S08 |
| PropertyInspectorSheet | button-props, stick-props, gyro-props | hidden, open, validation-error | S08 |
| SliderControl | sensitivity, deadzone, opacity, size, angle | default, dragging, disabled | S06, S08, S10 |
| ToggleSwitch | standard | on, off, disabled | S06, S10, S14 |
| BottomSheet / Modal | confirm, setup-checklist, quick-menu, share-import | closed, open, loading | S02, S03, S06, S07, S08, S09 |
| Toast / ReconnectBanner | info, warning, error, success | visible, auto-dismissed | all |
| PlayerSlotCard | slot-1, slot-2, slot-3, slot-4 | empty, active-wifi, active-usb, reconnecting | S11 |
| InputVisualizer | xbox360-overlay, steering-gauge, telemetry-graph | idle, live, warning | S13 |
| TrayMenu | windows-notification-tray | active, paused, driver-warning | S14 |

## Inferred data model

```
HostDevice            id, name, lan_ip, udp_port, tcp_port, usb_serial, last_seen_at,
                      supports_xinput (bool), supports_ds4 (bool)
                      evidence: S01 discovered PC list, S02 manual IP:port, S11 pairing info
                      confidence: high

PairingSession        id, host_id, device_name, transport (wifi | usb), player_slot (1..4),
                      status (pairing | connected | reconnecting | disconnected),
                      ping_ms, packet_rate_hz, connected_at
                      evidence: S01/S03 connection flow, S04/S11 latency & slot status
                      confidence: high

GamepadInputPacket    seq (uint32), timestamp_ms, player_slot (1..4), buttons_mask (uint16),
                      left_stick_x, left_stick_y, right_stick_x, right_stick_y,
                      left_trigger, right_trigger, gyro_steering_angle
                      evidence: S04/S05 touch & gyro controls, S11/S13 Windows XInput output
                      confidence: medium (clean-room standard XInput + gyro frame; not inspected from original binary)

Layout                id, name, category (builtin | custom | imported), orientation (landscape),
                      gyro_enabled (bool), gyro_max_angle_deg, created_at, updated_at, schema_version
                      evidence: S07 layout library, S08 editor, S09 sharing
                      confidence: high

LayoutControl         id, layout_id, control_type (stick | dpad | button | trigger | pedal | paddle),
                      binding (A | B | X | Y | LB | RB | LT | RT | LS | RS | DPAD | START | BACK | GUIDE | STEER),
                      x_pct, y_pct, width_pct, height_pct, shape (circle | rect | pill),
                      color_hex, opacity, label
                      evidence: remotegamepad.com layout editor description (position, size, color, shape), S08
                      confidence: high

SharedLayoutPayload   schema_version, compressed_json, share_url, imported_at
                      evidence: S09 share/import via link, remotegamepad.com marketing copy
                      confidence: medium (stateless compressed URL payload vs hosted short link is an architectural choice)

AppSettings           mobile_haptics_enabled, mobile_haptics_strength, stick_deadzone,
                      gyro_sensitivity, gyro_deadzone, gyro_invert, keep_screen_awake,
                      immersive_mode, pc_port, pc_minimize_to_tray, pc_auto_start, pc_emulation_mode
                      evidence: S10 mobile tuning, S14 Windows receiver settings
                      confidence: medium
```

Relationships: `HostDevice 1-n PairingSession`, `Layout 1-n LayoutControl`, `Layout 0-1 SharedLayoutPayload`, `PairingSession 1-n GamepadInputPacket`.

## Feature matrix

See `features.csv`. Must: 11, should: 8, could: 5, skip: 7.

## Out of scope (cannot or should not be cloned)

- **iOS and iPadOS mobile app (`skip`)**: out of scope for the selected Android + Windows PC slice.
- **macOS and Linux PC receiver apps (`skip`)**: out of scope for the selected Android + Windows PC slice.
- **Google TV and Android TV client support (`skip`)**: out of scope for the selected Android phone/tablet + Windows PC slice.
- **Generic Bluetooth HID controller mode (`skip`)**: out of scope; Wi-Fi and USB transports selected for v1.
- **Forward physical mobile controllers plugged into phone (`skip`)**: deferred outside the core + layout editor slice.
- **Freemium trial timer, rewarded ads, and Pro/Steam paywall (`skip`)**: out of scope for a personal / open-source project.
- **Multi-store distribution (Amazon Appstore, Huawei AppGallery, Steam) (`skip`)**: out of scope for a personal / open-source project.

## Size

Screens 14, flows 8, entities 7. Hard parts: sub-15ms Wi-Fi UDP & reliable Android USB transport, Windows virtual gamepad driver (ViGEmBus) lifecycle across 4 XInput slots, multi-touch + sensor-fused gyro steering and aspect-ratio-safe custom layout rendering. Size: M (a few weeks).
