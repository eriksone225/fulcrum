# Component Specifications: RemotePad

Clean-room asset policy:
- **Icons:** Lucide (MIT) only — never trace or extract icons from Remote Gamepad.
- **Fonts:** `Inter` (sans, SIL OFL) and `JetBrains Mono` (mono, SIL OFL) for telemetry/IP/port strings.
- **Copy:** All labels, empty states, and tooltips are written fresh.
- **Accent color:** `accent` (`#60A5FA`) is a neutral placeholder role; `/replica-brand` swaps token values without changing role names.

---

```text
Button
  variants  primary, secondary, ghost, danger, icon
  sizes     sm 36px (desktop) / 48dp touch wrapper (mobile), md 40px / 48dp, lg 48px
  states    default, hover, active, focus-visible (2px ring, accent), disabled (opacity 0.45), loading
  tokens    primary: bg accent, text on-accent, radius md, font sm/600;
            secondary: bg surface-elevated, border border-input, text text;
            ghost: bg transparent, text text;
            danger: bg danger, text on-danger
  a11y      Android: minimum 48dp touch target, contentDescription on icon variant, stateDescription "Loading" while busy;
            Windows: real <Button>, Tab focusable, Enter/Space activation, loading keeps label for screen readers
  used on   all (S01-S14)

TouchControl
  variants  analog-stick, dpad, face-button (A/B/X/Y), bumper, trigger, system-button, pedal, paddle, toggle, slider
  sizes     sm 48dp, md 64dp, lg 96dp (sticks/dpad), custom width_pct/height_pct in Layout Editor
  states    idle, pressed (scale 0.96, bg pad-control-active), multi-touch-active (independent pointerId),
            selected-in-editor (2px dashed accent outline + resize handles), disabled, error (bounds/overlap warning: border danger)
  tokens    bg pad-control, border 1.5px pad-stroke, text text (or btn-a/btn-b/btn-x/btn-y for ABXY), shadow control, radius pill/md/sm
  a11y      Android: >= 48dp minimum hit area, multi-touch tracked strictly by pointerId, optional haptic feedback on press;
            in Layout Editor (S08): TalkBack announces binding, coordinates %, and resize/delete actions
  used on   S04, S05, S08

DeviceCard
  variants  discovered-wifi, recent-host, usb-device
  sizes     full-width card, min height 72dp, padding space-4 (16px)
  states    idle, hover, focus-visible (2px ring, accent), connecting (inline spinner), connected (border success),
            unreachable (border danger, muted metadata), empty (list shows "No PCs found on Wi-Fi" + manual connect action)
  tokens    bg surface, border border, text text, text-muted text-muted (mono IP:port), radius md, shadow card
  a11y      Single semantic clickable container on Android (min 48dp), announces host name, transport, and availability state;
            Windows/Keyboard: Enter connects or retries
  used on   S01

ConnectionStatusPill
  variants  wifi, usb, reconnecting, offline
  sizes     sm 28px (play overlay), md 32px (headers)
  states    connected-good (success), high-latency (warning), reconnecting (warning, pulsing dot), disconnected (danger)
  tokens    bg surface-elevated, border border, font xs/500 + mono ping readout (e.g. "9ms"), radius pill
  a11y      Live status region announces transport and transition changes ("Wi-Fi connected, 9 ms", "Reconnecting"); never color-only (includes Lucide icon + text label)
  used on   S01, S04, S05, S11

QrPairingCard
  variants  host-display (Windows S11), mobile-scanner (Android S02), share-layout (Android S09)
  sizes     QR quiet-zone square 180-220px, card padding space-4 (16px)
  states    ready (light qr-bg quiet-zone with qr-fg modules), scanning, permission-prompt, permission-denied (camera fallback to manual IP),
            expired/error (border danger + regenerate Button)
  tokens    outer bg surface, border border, inner QR frame bg qr-bg (#FFFFFF), modules qr-fg (#0B0E14), mono IP/port/token text text, radius lg
  a11y      High-contrast light quiet-zone preserved inside dark UI so optical scanners succeed reliably;
            explicit text copy button for LAN IP, port, and 6-digit pairing token for screen readers and non-camera users
  used on   S02, S09, S11

LayoutCanvasGrid
  variants  landscape-16x9, landscape-wide (with display-cutout safe-area guides)
  sizes     responsive full-bleed landscape viewport (16px safe-area padding)
  states    idle, snapping (8px/4% snap guide lines), bounds-warning (red edge highlight), safe-area-overlay, empty (blank canvas prompt)
  tokens    bg pad-canvas, grid lines border, safe-area guide accent (dashed), bounds warning danger, radius md
  a11y      Keyboard/TalkBack step-nudge controls (move 1% / resize 1%) available inside PropertyInspectorSheet so dragging is not the sole input method
  used on   S08

PropertyInspectorSheet
  variants  button-props, stick-props, gyro-props
  sizes     right-side drawer 300dp (landscape) or bottom sheet on compact screens
  states    hidden (no control selected), open, validation-error (invalid hex or out-of-bounds pct)
  tokens    bg surface, border border, text text, text-muted text-muted, shadow pop, radius lg
  a11y      Traps focus cleanly when modal on compact screens; Escape / Back closes without losing selected control; all inputs labeled
  used on   S08

SliderControl
  variants  sensitivity, deadzone, opacity, size, angle
  sizes     track height 6px, thumb 20px (48dp touch hit-area on Android), min width 160px
  states    default, hover, dragging, focus-visible (2px ring, accent), disabled
  tokens    track border, active fill accent, thumb text with 2px accent border, value readout mono sm, radius pill
  a11y      Android: TalkBack adjustable semantics + 48dp hit target; Windows: Left/Right arrow keys step value, Home/End jump min/max; numeric value always shown
  used on   S06, S08, S10

ToggleSwitch
  variants  standard
  sizes     track 44x24px (wrapped in 48dp touch target on Android)
  states    off (bg surface-elevated, border border-input), on (bg accent, thumb on-accent), hover, focus-visible (2px ring, accent), disabled
  tokens    off: bg surface-elevated, border border-input; on: bg accent, thumb on-accent, radius pill, motion fast
  a11y      Role="switch" / Toggleable semantics, announces checked/unchecked state and label together; Space/Enter toggles on Windows
  used on   S06, S10, S14

BottomSheet / Modal
  variants  confirm, setup-checklist, quick-menu, share-import
  sizes     compact modal max-width 420px; landscape quick-menu drawer max-width 360px
  states    closed, open, loading (action disabled with spinner), error (inline alert banner), empty
  tokens    bg surface-elevated, border border, backdrop bg at 70% opacity, shadow pop, radius lg
  a11y      Focus trapped inside dialog while open; Escape / system Back dismisses (unless destructive action in-flight); restores focus to trigger element
  used on   S02, S03, S06, S07, S08, S09

Toast / ReconnectBanner
  variants  info, warning, error, success
  sizes     toast max-width 420px; reconnect banner full-width top strip 44px
  states    visible, auto-dismissed (4s for info/success; persistent until resolved/dismissed for error/reconnect)
  tokens    bg surface-elevated, left accent bar (accent/warning/danger/success), text text, border border, shadow pop, radius md
  a11y      Polite live region for info/success, assertive alert role for disconnect/error; includes explicit retry/dismiss action >= 48dp on Android
  used on   all (S01-S14)

PlayerSlotCard
  variants  slot-1 (slot-1 color), slot-2 (slot-2), slot-3 (slot-3), slot-4 (slot-4)
  sizes     desktop card min-width 210px, padding space-4 (16px)
  states    empty (dashed border, "Waiting for Player N"), active-wifi (solid slot accent stripe, ping ms, Hz), active-usb (solid slot accent stripe, "USB"), reconnecting (warning badge)
  tokens    bg surface, border border, slot badge slot-1..4 on surface, mono telemetry text-muted, radius md, shadow card
  a11y      Windows: Tab navigable card with labeled Inspect (S13) and Disconnect (S11) buttons; slot number + status announced as text, not color alone
  used on   S11

InputVisualizer
  variants  xbox360-overlay, steering-gauge, telemetry-graph
  sizes     desktop panel min 480x280px
  states    idle (neutral center), live (sticks/triggers/buttons/steering arc animated), warning (high latency > 40ms or dropped frames), disconnected
  tokens    bg pad-canvas, surface pad-control, active fill accent / btn-a..y, warning warning, mono readouts text, radius lg
  a11y      Exposes tabular numeric readout alongside visual stick/trigger/steering graphics (LX, LY, RX, RY, LT, RT, Steer deg, Hz, Ping ms) for screen readers
  used on   S13

TrayMenu
  variants  windows-notification-tray
  sizes     context menu width 240px, item height 32px
  states    active (connected slot count), paused (listening/empty), driver-warning (ViGEmBus missing badge), hover, focus-visible
  tokens    bg surface-elevated, border border, text text, warning warning, danger danger, radius md, shadow pop
  a11y      Standard Windows keyboard-navigable context menu (Up/Down arrows, Enter to activate, Escape to close) with explicit status header item
  used on   S14
```
