# Parity Report: RemotePad (Remote Gamepad clone)

Date: 2026-12-03
Scope: Android mobile app + Windows PC receiver (Core loop + Layout Editor, personal / open-source)

## Parity: 87.0 / 100

features 87.0  (24 counted, must-haves 7 of 11 done)

Not shippable yet: 4 must-have features are not done.

## By area, weakest first
- steering                      70.0  (2 features)
- connection                    75.0  (4 features)
- layout editor                 80.0  (3 features)
- pc receiver                   88.5  (6 features)
- gameplay                     100.0  (4 features)
- layouts                      100.0  (2 features)
- onboarding                   100.0  (1 features)
- settings                     100.0  (2 features)

## Missing, in build order
- [must] connection: Connect Android phone to Windows PC over USB, partial  (adb reverse tcp:47901 verified on Redmi Note 10S; APK install blocked by MIUI Install-via-USB toggle)
- [must] connection: Connect via QR code or manual IP and port over Wi-Fi, partial  (Manual IP/PIN and remotepad://pair QR URI parsing built; live camera scanner view deferred)
- [must] pc receiver: Emulate virtual Xbox 360 controller on Windows (XInput), partial  (ViGEmGamepadBackend built with SimulatedGamepadBackend fallback; needs live ViGEmBus driver install test on PC)
- [must] steering: Gyroscope tilt-to-steer racing mode with recenter, partial  (SensorManager game-rotation steering and 1-tap recenter built; needs real device gyro test)
- [could] layout editor: Extra sim controls (toggle switches and centering sliders), partial  (TOGGLE and SLIDER types exist in schema/editor model; dedicated continuous slider touch track pending)
- [could] layout editor: Per-control opacity and display-cutout safe-area snapping, partial  (Per-control opacity and edge bounds warning built; cutout-inset snap guide partial)

## Left out on purpose (not scored)
- iOS and iPadOS mobile app: out of scope: Android + Windows PC slice selected
- macOS and Linux PC receiver apps: out of scope: Android + Windows PC slice selected
- Google TV and Android TV client support: out of scope: Android phone/tablet + Windows PC slice selected
- Generic Bluetooth HID controller mode (BETA): out of scope: Wi-Fi and USB transports selected for v1
- Forward physical mobile controllers plugged into phone: out of scope: deferred outside core + layout editor slice
- Freemium trial timer rewarded ads and Pro/Steam paywall: out of scope: personal / open-source project without monetization
- Multi-store distribution (Amazon Appstore Huawei AppGallery Steam): out of scope: personal / open-source project

## Layout diff status

- **Reference screenshots (`replica/screens/`):** `0` PNGs captured yet.
- **Clone screenshots (`replica/clone-screens/`):** `0` valid app PNGs yet. On Redmi Note 10S (`7PW4HUMBE6YX4HZ9`), `adb reverse tcp:47901 tcp:47901` succeeded and `android.sensor.game_rotation_vector(15)` was detected, but `adb install` failed with `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user` (MIUI **Install via USB** toggle required in Developer Options).
- Once reference PNGs are placed in `replica/screens/` and clone PNGs are captured in `replica/clone-screens/`, run:
  ```bash
  python C:\Users\ASUS\.agents\skills\replica-diff\imgdiff.py replica/screens/S04.png replica/clone-screens/S04.png --out replica/diffs/S04.png
  ```

## Behaviour diff

| flow | original does | clone does | fix or keep |
| --- | --- | --- | --- |
| F01 First-time Windows PC setup | Installs companion app + virtual controller driver | Single WPF dashboard + Driver/Firewall wizard (`S12`) with monitor-mode fallback | Keep (already cleaner; add ViGEmBus installer verification) |
| F02 Wi-Fi pair & play | Auto-discovery + QR camera scan + IP/port | LAN discovery (`47900`) + 6-digit PIN + QR URI paste (`remotepad://pair`), no live camera viewfinder yet | Fix: add CameraX QR scanner to `S02` |
| F03 USB wired play | USB debugging / accessory connection | Automatic `adb reverse tcp:47901` + `TCP_NODELAY` framed input | Keep (verify end-to-end once MIUI Install-via-USB is enabled) |
| F04 Gyro steering wheel | Phone rotation steers racing games | `TYPE_GAME_ROTATION_VECTOR` + 1-tap `Recenter` + 60Hz continuous stream | Keep (verify steering feel on real phone) |
| F05 Custom layout editor | Move, resize, recolor, reshape buttons | Freeform landscape canvas, snap grid, undo/redo, shape/color/size/opacity/binding inspector | Keep (add dedicated slider/toggle touch tracks later) |
| F06 Share layout via link | Hosted or link-based layout sharing | Offline stateless deflate+base64url (`remotepad://layout/v1/...`) + ZXing QR | Keep (zero server dependency, already better) |
| F07 PC monitor & diagnostics | Basic connection status | Live XInput visual monitor (`S13`) + true RTT ping + Hz + rumble forwarding | Keep (already better than original) |
| F08 Multi-controller | Supports connected controllers | Strict 4-slot XInput exclusivity in SQLite + idempotent reconnect | Keep |

## Verdict

**not shippable** — `0` open S1/S2 bugs, and feature score is `87.0 / 100`, **but 4 of 11 must-have features remain `partial`** pending live hardware/UI verification (ViGEmBus driver plug-in, CameraX live QR scanner, real-phone USB APK install & play, and real-phone gyro tilt test).

## Top 5 things to do next

1. **Enable MIUI "Install via USB" on `7PW4HUMBE6YX4HZ9`** (Developer Options -> Install via USB), install `app-debug.apk`, and verify live USB `S04` touch & `S05` gyro play against `RemotePad.Windows.exe`.
2. **Install ViGEmBus driver on Windows (`S12`)** and verify virtual Xbox 360 Controller enumeration in Windows `joy.cpl` and a PC game.
3. **Add live CameraX / ZXing QR viewfinder to `S02` (`ManualConnectModal.kt`)** so scanning the PC's QR code takes 1 tap instead of pasting a URI.
4. **Capture clone + reference screenshots (`S01`, `S04`, `S05`, `S08`, `S11`)** and run `imgdiff.py` + `parity.py --visual` for layout verification.
5. **Add dedicated continuous touch slider & latching toggle widgets (`S04`/`S08`)** and display-cutout safe-area inset snapping.
