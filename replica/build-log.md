# Build Log: RemotePad

- **S01** | 2026-12-03 | done | Built `HomeScreen.kt` with Wi-Fi LAN UDP discovery, recent hosts from SQLite, Wi-Fi/USB tabs, empty/scanning/error/connected states.
- **S02** | 2026-12-03 | partial | Built `ManualConnectModal.kt` with IP/port/6-digit PIN validation and `remotepad://pair?...` URI parser; live CameraX viewfinder omitted in favor of URI/QR paste for offline builds without Play Services ML Kit.
- **S03** | 2026-12-03 | partial | Built `UsbConnectSheet.kt` with `127.0.0.1:47901` socket probe and checklist paired with Windows `UsbAdbBridgeService`; needs physical Android USB debugging smoke test.
- **S04** | 2026-12-03 | done | Built `GamepadPlayScreen.kt` with confirmed Xbox Standard default preset (LT/LB top-left, RT/RB top-right, Left Stick upper-left, D-Pad lower-left, ABXY upper-right, Right Stick lower-right), multi-touch `pointerId` tracking, haptics, and reconnect banner.
- **S05** | 2026-12-03 | partial | Built `GyroSteeringScreen.kt` + `GyroSteeringController.kt` with `TYPE_GAME_ROTATION_VECTOR`, steering arc gauge, and 1-tap recenter; needs real-device sensor verification.
- **S06** | 2026-12-03 | done | Built `QuickMenuOverlay.kt` for switching layouts, recentering gyro, toggling haptics, opening editor, and disconnecting mid-game.
- **S07** | 2026-12-03 | done | Built `LayoutLibraryScreen.kt` with SQLite-backed built-in presets, custom/imported layouts, duplicate, delete confirmation, share, and import triggers.
- **S08** | 2026-12-03 | partial | Built `LayoutEditorScreen.kt` with freeform drag, snap grid, undo/redo, color/shape/size/opacity/binding inspector, and unsaved-changes guard; `toggle`/`slider` sim controls render as standard buttons until dedicated slider track is added.
- **S09** | 2026-12-03 | done | Built `ShareImportLayoutSheet.kt` + `LayoutShareCodec.kt` (`remotepad://layout/v1/...` deflate+base64url + ZXing QR bitmap) with bounded inflate and incoming preview.
- **S10** | 2026-12-03 | done | Built `SettingsScreen.kt` persisting haptics, stick/gyro deadzones & sensitivity, keep-awake, immersive mode, and preferred slot 1–4.
- **S11** | 2026-12-03 | partial | Built Windows WPF Dashboard (`MainWindow.xaml`) with `QRCoder` pairing card, PIN regeneration, USB bridge card, 4 `PlayerSlotCard`s, and driver warning banner; live ViGEmBus plug-in requires ViGEmBus driver on host PC.
- **S12** | 2026-12-03 | done | Built Driver & Firewall Wizard (`MainWindow.xaml`) probing ViGEmBus availability, linking official driver release, and checking/adding `netsh` Windows Firewall rules.
- **S13** | 2026-12-03 | done | Built Live Input Monitor (`MainWindow.xaml`) visualizing Left/Right sticks, LT/RT trigger bars, buttons, gyro steering bar, Hz, and ping ms at 20fps UI refresh.
- **S14** | 2026-12-03 | done | Built Settings & System Tray (`MainWindow.xaml` + `TrayService.cs`) with minimize-to-tray, HKCU Run auto-start, Xbox 360 / DS4 mode, USB bridge toggle, and port configuration.
