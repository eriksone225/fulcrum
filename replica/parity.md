# Parity Report: RemotePad (Remote Gamepad clone)

Date: 2026-12-03
Scope: Android mobile app + Windows PC receiver (Core loop + Layout Editor, personal / open-source)

## Parity: 92.6 / 100

features 92.6  (24 counted, must-haves 9 of 11 done)

Not shippable yet: 2 must-have features are not done.

## By area, weakest first
- steering                      70.0  (2 features)
- layout editor                 80.0  (3 features)
- connection                    87.5  (4 features)
- pc receiver                  100.0  (6 features)
- gameplay                     100.0  (4 features)
- layouts                      100.0  (2 features)
- onboarding                   100.0  (1 features)
- settings                     100.0  (2 features)

## Missing, in build order
- [must] connection: Connect Android phone to Windows PC over USB, partial  (adb reverse tcp:47901 verified on Redmi Note 10S; APK install blocked by MIUI Install-via-USB toggle)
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

## Yours, not in the original (not scored)
- Zero session timers and zero rewarded ads
- 250ms neutral-state safety watchdog prevents stuck movement on disconnect
- Fixed-position and centering analog sliders for sim racing and flight sims
- 1-click Windows ViGEmBus and Firewall setup wizard with live Input Monitor

## Layout diff status

- **Reference screenshots (`replica/screens/`):** `0` PNGs captured yet.
- **Clone screenshots (`replica/clone-screens/`):** `0` valid app PNGs yet (pending MIUI **Install via USB** toggle on Redmi Note 10S).

## Behaviour diff

| flow | original does | clone does | fix or keep |
| --- | --- | --- | --- |
| F01 First-time Windows PC setup | Installs companion app + virtual controller driver | Single WPF dashboard + Driver/Firewall wizard (`S12`) verified live with `Nefarius ViGEmBus` (`ViGEmLiveTests`) | Keep |
| F02 Wi-Fi pair & play | Auto-discovery + QR camera scan + IP/port | LAN discovery (`47900`) + live CameraX/ZXing QR scanner (`S02`) + 6-digit PIN + `remotepad://pair` deep link | Keep |
| F03 USB wired play | USB debugging / accessory connection | Automatic `adb reverse tcp:47901` + `TCP_NODELAY` framed input | Keep (verify once MIUI Install-via-USB is enabled) |
| F04 Gyro steering wheel | Phone rotation steers racing games | `TYPE_GAME_ROTATION_VECTOR` + 1-tap `Recenter` + 60Hz continuous stream | Keep (verify feel on real phone) |
| F05 Custom layout editor | Move, resize, recolor, reshape buttons | Freeform landscape canvas, plus-shaped (`+`) D-Pad, snap grid, undo/redo, shape/color/size/opacity/binding inspector | Keep (add dedicated sim slider tracks next) |
| F06 Share layout via link | Hosted or link-based layout sharing | Offline stateless deflate+base64url (`remotepad://layout/v1/...`) + ZXing QR | Keep |
| F07 PC monitor & diagnostics | Basic connection status | Live XInput visual monitor (`S13`) + true RTT ping + Hz + rumble forwarding | Keep |
| F08 Multi-controller | Supports connected controllers | Strict 4-slot XInput exclusivity in SQLite + idempotent reconnect | Keep |

## Verdict

**not shippable** — `0` open S1/S2 bugs, live Windows ViGEmBus driver verified (`12/12` tests), and feature parity is **`92.6 / 100`**, with **2 remaining `partial` must-haves** awaiting physical-phone verification once MIUI **Install via USB** is enabled (live USB play and live phone gyro steering).
