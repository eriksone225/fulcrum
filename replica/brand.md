# Brand Guide: Fulcrum

Chosen name: **Fulcrum**
Palette: **Arcade Violet** (`#A78BFA` accent on deep carbon `#0B0A14`)
Angle (from [fixes.md](file:///C:/Users/ASUS/.gemini/antigravity/scratch/remote-gamepad-clone/replica/fixes.md)): *For PC gamers who hate 30-minute ad timers, broken promises, and disconnect-induced stuck controls, Fulcrum is a zero-timer, open-source phone-to-PC gamepad with a built-in safety watchdog and live Windows diagnostics.*

---

## Step 1: Name candidates & finalists

Generated 20 candidates across 5 naming styles:
- **Descriptive:** `TouchPadPC`, `StickDeck`, `PhoneXInput`, `PocketXInput`
- **Compound:** `GripBridge`, `WireLatch`, `SnapTrigger`, `AxisLink`
- **Invented:** `Veltro`, `Kova`, `Tactra`, `Zynpad`
- **Metaphor:** `Fulcrum`, `AnchorStick`, `Gimbal`, `Pivot`
- **Verb:** `Latch`, `Steer`, `Bridge`, `Drive`

Filtered to **5 finalists** (distinct in sound, look, and meaning from Remote Gamepad; short, spellable, aligned with steady zero-drop control):
1. **Fulcrum** *(selected)* — metaphor for mechanical center-pivot balance, zero-drift calibration, and steady input control.
2. **GripBridge** — compound describing bridging mobile grip/touch to PC XInput.
3. **WireLatch** — compound highlighting locked-in USB/LAN reliability and watchdog safety.
4. **StickDeck** — descriptive compound evoking custom virtual controller decks.
5. **Veltro** — punchy invented/motorsport name for gyro steering and racing sims.

## Step 2: Screening checks

*Disclaimer: Web and store searches below are screening checks run on `2026-12-03`, not legal clearance. Consult a trademark attorney before commercial registration.*

| check | Fulcrum | GripBridge | WireLatch | StickDeck | Veltro |
| --- | --- | --- | --- | --- | --- |
| US trademark (`tmsearch.uspto.gov`, class 9 & 42) | to run | to run | to run | to run | to run |
| EU trademark (`euipo.europa.eu` / TMview) | to run | to run | to run | to run | to run |
| Canada (`ised-isde.canada.ca`) | to run | to run | to run | to run | to run |
| Global (WIPO Global Brand Database) | to run | to run | to run | to run | to run |
| Domain (`whois` / registrar) | to run | to run | to run | to run | to run |
| App Store & Google Play (2026-12-03) | No virtual PC gamepad app found; distinct from ambient sound/field tools | No gamepad app found | No gamepad app found | No gamepad app found | Ski game only; no gamepad app |
| Handles (X, Instagram, TikTok, GitHub) | to run | to run | to run | to run | to run |
| Web search `"<name> gamepad controller"` (2026-12-03) | Clean in mobile-to-PC virtual gamepad category | Clean (`PadForge`/`Steam Controller Bridge` unrelated) | Clean (`wirelatch.dev` is agent gateway) | Clean | Clean |

## Step 3: Palette — Arcade Violet

Remote Gamepad uses crimson red (`#bb1614`) on white/slate (`#111827`). **Fulcrum** uses **Arcade Violet** (`#A78BFA`) on deep carbon (`#0B0A14`) across the exact token roles from `replica-design`:

| role | value | job |
| --- | --- | --- |
| `bg` | `#0B0A14` | Primary dark carbon viewport background |
| `surface` | `#141224` | Cards, panels, and settings containers |
| `surface-elevated` | `#1F1C34` | Modals, quick menu, tray menu, status pills |
| `border` | `#2E2A4A` | Hairline dividers and card outlines |
| `border-input` | `#756E9E` | Input borders and toggle outlines (`>= 3:1` UI contrast) |
| `text` | `#F5F3FF` | Primary high-contrast body and heading copy |
| `text-muted` | `#ACA6C8` | Secondary hints and mono telemetry labels |
| `accent` | `#A78BFA` | Primary Arcade Violet CTAs, active rings, Player 1 accent |
| `on-accent` | `#0B0A14` | Dark text/icon ink on `accent` |
| `danger` / `success` / `warning` | `#FB7185` / `#34D399` / `#FBBF24` | Status alerts and semantic ABXY face accents |
| `pad-canvas` / `pad-control` | `#06050B` / `#1B1830` | Fullscreen touch canvas and resting controls |
| `qr-bg` / `qr-fg` | `#FFFFFF` / `#0B0A14` | High-contrast optical QR quiet-zone |

Verified with `contrast.py`: **41 pairs, 0 failing AA** (exit code `0`).

## Step 4: Logo brief

- **Concept (1 line):** A precision geometric balance triangle supporting a centered horizontal rocker bar (`—▲—`), symbolizing zero-drift center equilibrium and steady link lock.
- **Mark type:** Symbol + clean geometric sans wordmark (`Fulcrum`).
- **Scaling:** Bold 2-primitive silhouette (triangle + bar with generous `>= 12%` negative gap) legible at `16x16` Windows tray/favicon and crisp at `1024x1024` app icon.
- **Deliverables:** Vector `.svg`, `1024x1024` opaque PNG icon (no transparency), Android adaptive foreground/background XML layers, Windows multi-size `.ico`, and `1200x630` social card on `#0B0A14` with `#A78BFA` mark.
- **Anti-resemblance rule:** Must never include a D-pad silhouette, controller outline, or crimson red (`#bb1614`) used by Remote Gamepad.

## Step 5: Voice guide

**Three words:**
- **Steady** — not stiff (calm under connection drops, reassuring without robotic jargon)
- **Direct** — not blunt (clear 1-line actions for IP, USB, and driver fixes)
- **Honest** — not cold (never promises missing transports; surfaces exact ping, Hz, and failure causes)

**Five Do / Don't pairs:**
1. **Do:** `"No Windows PC found on Wi-Fi yet."` / **Don't:** `"Error 404: Host discovery timed out."`
2. **Do:** `"Signal dropped — holding neutral while reconnecting..."` / **Don't:** `"Connection lost! Tap OK."`
3. **Do:** `"Scan the QR code in Fulcrum Receiver."` / **Don't:** `"Open the companion client and follow wizard step 2."`
4. **Do:** `"ViGEmBus driver missing. Install it so games see Xbox controllers."` / **Don't:** `"Driver initialization failed (0xE000020B)."`
5. **Do:** `"Play without timers or ads."` / **Don't:** `"Watch 2 ads to unlock 30 more minutes!"`

**10 most-seen strings (rewritten fresh):**
1. App title: `Fulcrum` / `Fulcrum PC Receiver`
2. Empty LAN scan: `No Windows PC on Wi-Fi yet. Start Fulcrum Receiver on the same network, or scan its QR code.`
3. Primary pair CTA: `Connect to PC`
4. USB setup headline: `Wired USB Play (ADB Bridge)`
5. QR connect title: `Connect by QR or IP`
6. Reconnect banner: `Signal dropped — holding neutral while reconnecting...`
7. Layout share title: `Share Fulcrum Layout`
8. Driver warning: `ViGEmBus driver missing. Install ViGEmBus so games see live Xbox 360 controllers.`
9. Empty player slot: `Waiting for Player 1–4...`
10. Wrong PIN error: `PIN didn't match the code shown in Fulcrum Receiver.`

## Step 6: Sweep

Configured in `replica/brand.json`. Run after `dotnet clean`:
```bash
python sweep.py . --config replica/brand.json
```
Expected result: exit code `0` (`Clean. Nothing of the original's name, domain or colours found.`).
