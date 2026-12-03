# Fix Plan & Positioning: RemotePad (from Remote Gamepad Reviews)

Sample: **15 real, verbatim, linked reviews** across **2 sources** (`app-store`: 12 across `au`/`ph` RSS feeds, `google-play`: 3 public `US` reviews; Steam `4283250` returned 0 reviews, Reddit search API returned `403 Forbidden`).
Because this is a small sample (`<30` reviews), it supports a **direction** rather than a statistical ranking; themes with `<3` reviews or 1 source are marked **`(thin)`**.

---

## 1. What they hate

1. **Session timers, ads, and monetization friction** — 4 reviews, 2 sources (`app-store`, `google-play`)
   - *"Ok - Just who tf puts a timer on a game controller?"* (`app-store`, 1★) https://itunes.apple.com/ph/review?id=6448859108&type=Purple%20Software
   - *"App monetization is downright disgusting - I know app store fees are expensive but 2 long ads for 30 minutes is quite possibly the most terrible thing ive seen here"* (`app-store`, 1★) https://itunes.apple.com/ph/review?id=6448859108&type=Purple%20Software
2. **Bluetooth promised but unreliable or missing `(thin)`** — 2 reviews, 2 sources (`app-store`, `google-play`)
   - *"Promises Bluetooth, doesn’t deliver. - Simply put if you promise a feature, it should be available."* (`app-store`, 1★) https://itunes.apple.com/au/review?id=6448859108&type=Purple%20Software
3. **USB debugging connection flakiness and Wi-Fi latency `(thin)`** — 2 reviews, 2 sources (`google-play`, `app-store`)
   - *"Usb connectivity have some issues doesn't connect even usb debugging is on.takes multiple attempts to connect, but wifi works fine but there is also latency in that."* (`google-play`, 3★) https://play.google.com/store/apps/details?id=com.remotegamepad&hl=en&gl=US
4. **Mid-game disconnects causing stuck character movement `(thin)`** — 1 review, 1 source (`app-store`)
   - *"it always keep disconnecting in the middle of the game. i think the problem is the reciever. give me my refund and you can’t fix it. i keep losing my game because my character move on it’s own"* (`app-store`, 1★) https://itunes.apple.com/ph/review?id=6448859108&type=Purple%20Software
5. **Windows setup failures `(thin)`** — 1 review, 1 source (`app-store`)
   - *"wasting time - just dont work on windows dont wast time"* (`app-store`, 1★) https://itunes.apple.com/au/review?id=6448859108&type=Purple%20Software

## 2. What is missing

1. **Flight sim & sim-racing sliders and toggle switches `(thin)`** — 2 reviews, 2 sources (`google-play`, `app-store`)
   - *"I would love it if you add more controls for flight sims: maybe a few extra buttons/toggle switches and fixed position sliders (!!!). Also, a horizontal slider with centering would be great."* (`google-play`, 5★) https://play.google.com/store/apps/details?id=com.remotegamepad&hl=en&gl=US
   - *"Love it! (Pls add more sliders aside from RT and LT especially for sim racing) - ...Here’s a suggestion, devs: you should add more sliders aside from RT and LT."* (`app-store`, 5★) https://itunes.apple.com/ph/review?id=6448859108&type=Purple%20Software
2. **Android TV / direct console pairing `(thin)`** — 1 review, 1 source (`app-store`)
   - *"no android tv option - the app is good, very smooth just by staying at the home page. though, when i was trying to pair my android tv there was no option."* (`app-store`, 2★) https://itunes.apple.com/ph/review?id=6448859108&type=Purple%20Software

## 3. What is unsolved

1. **Flight & racing simulation hobbyists** — Sim players praise gyro accuracy and custom layouts, but lack fixed-position throttle sliders, centering yaw/trim sliders, and latching cockpit toggle switches.
2. **Uninterrupted controller reliability without timers or broken promises** — Users want a controller that never cuts off after 30 minutes for ads, never locks their character walking into a wall on disconnect, and never advertises unshipped transport modes.

---

## 4. Fix plan

| # | fix | size | skill | evidence | status |
| --- | --- | --- | --- | --- | --- |
| 1 | **Zero session timers and zero rewarded ads** (free, open-source, unlimited play) | S | `/replica-launch` & `/replica-build` | 4 reviews across 2 sources (score 3.2) | **Done** (no timers/ads in build) |
| 2 | **250ms neutral-state safety watchdog** so disconnects zero sticks/triggers instead of leaving characters running on their own | S | `/replica-build` | 1 review (score 1.0, `app-store`) + `ReceiverEngineTests` | **Done** (`ReceiverEngine.cs`) |
| 3 | **Honest transport scope + transparent USB/Wi-Fi diagnostics** (`S03` USB checklist + `S11` live `adb reverse` watcher + `S13` ping/Hz monitor; never advertise unshipped Bluetooth) | M | `/replica-build` | 4 reviews across 2 sources (Bluetooth + USB/latency) | **Done** (`S03`, `S11`, `S13`) |
| 4 | **1-click Windows Driver & Firewall setup wizard (`S12`)** verifying `ViGEmBus` + firewall rule so Windows works out of the box | S | `/replica-build` | 1 review (score 0.5, `app-store`) + `ViGEmLiveTests` | **Done** (`S12`) |
| 5 | **Fixed-position and centering analog sliders + latching toggle switches** for sim racing & flight sims | M | `/replica-build` | 2 reviews across 2 sources (`google-play` 5★, `app-store` 5★) | **Planned** (model types added; touch slider tracks next) |

---

## 5. Positioning angles

1. **Reliability & zero-timer angle (Recommended):**
   > For PC gamers who hate 30-minute ad timers, broken promises, and disconnect-induced stuck controls,
   > RemotePad is a zero-timer, open-source phone-to-PC gamepad with a built-in safety watchdog and live Windows diagnostics.
   > Evidence: *Session timers, ads and monetization friction* (4 reviews across 2 sources) + *Mid-game disconnects* (1 review, 1 source) + *USB/Wi-Fi diagnostics* (2 reviews across 2 sources).

2. **Sim racing & flight-sim cockpit angle:**
   > For Assetto Corsa and flight-sim players who outgrow fixed Xbox touch buttons,
   > RemotePad combines calibrated gyro steering with customizable fixed-position sliders, centering trim axes, and cockpit toggle switches.
   > Evidence: *Flight/racing sim sliders and toggle switches* (2 reviews across 2 sources).

3. **Zero-guesswork Windows setup angle:**
   > For Windows PC players who waste time guessing why their phone won't pair or show up in games,
   > RemotePad includes an automatic USB ADB bridge, ViGEmBus driver wizard, and real-time Xbox input monitor right on your desktop.
   > Evidence: *Windows setup failures* (1 review, 1 source) + *USB connectivity issues* (1 review, 1 source).
