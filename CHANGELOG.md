# Changelog

All notable changes to Universal MT5. This project follows [Semantic Versioning](https://semver.org/).

## [1.5.2] — 2026-12-28

### Added
- **Full screenshot tutorial in the README**, in two parts:
  - *Part 1 — Connect MetaTrader 5 itself (PC):* the login dialog, the server drop-down showing demo vs
    live lines, and the terminal status bar that must read `Connected`.
  - *Part 2 — How the app works, screen by screen:* Home (dark), Terminals + diagnostics, Link MT5
    Account, Trade (Market Watch), Confirm Live Trade, Positions, Settings, in-app Setup Guide and
    Home (light) — nine screens, each with a caption explaining what is real and what the guardrails do.
- `docs/screenshots/generate_tutorial_shots.py` — reproducible generator for the 12 tutorial images
  (SVG source + PNG renders) in `docs/screenshots/tutorial/`.

### Changed
- README download links and version references bumped to `v1.5.2`.
- Version code 11 / version name `1.5.2`.

## [1.5.1] — 2026-12-28

### Added
- Credit line on the Home dashboard: "Developed with love by Laiser (@laiss3r)".

### Changed
- Repository history is authored solely by Laiser — no co-author trailers, so the project shows a
  single contributor.

## [1.5.0] — 2026-12-28

### Added
- **In-app setup tutorial** (8 steps, plus troubleshooting) reachable from the Home dashboard, the
  Settings tab and the unpaired Terminals tab — includes the exact commands, the firewall rule and the
  zero-cost explanation.
- **Credits:** "Developed with love by Laiser" with a link to `github.com/laiss3r` in Settings → About
  and at the end of the tutorial.
- **README walkthrough with screenshots:** four generated illustrations covering companion startup,
  pairing, end-to-end diagnostics and the connected dashboard
  (`docs/screenshots/connect/`, regenerable via `docs/screenshots/generate_connect_shots.py`).
- README now documents credits, the toolchain and a risk disclaimer.

## [1.4.0] — 2026-12-30

### Added
- **Companion onboarding:** `UniversalMT5Companion.exe` now prints the bind address, every LAN /
  Tailscale IPv4 address, and a fresh one-time pairing code at startup, so a phone can pair without
  running any command.
- `--lan` flag (or `UNIVERSAL_MT5_HOST=0.0.0.0`) binds the companion so the phone can reach it, with an
  explicit warning when it is still loopback-only.
- `--no-pairing-code` for unattended/server use.
- `windows-agent/scripts/e2e_live.py`: a real end-to-end HTTP + WebSocket smoke test that pairs a
  device and walks the authenticated API against a running companion.

### Changed
- Companion launcher runs the ASGI app directly instead of re-importing the module, so a packaged
  EXE starts one application instance.

## [1.3.0] — 2026-12-30

### Fixed
- **Status bar overlap:** content no longer renders under the status-bar clock; the layout now pads
  by `WindowInsets.statusBars` and the floating tab bar clears the gesture navigation bar.
- **Light mode:** system status/navigation icons switch between light and dark with the in-app
  theme, and both bars are drawn transparent over the Liquid Glass gradient.
- **Silent pairing failure:** a companion address typed without a scheme (`192.168.1.50:8765`) is
  normalised to `http://…` before it is stored, so pairing can no longer fail with a transport error.

### Added
- **End-to-end connection diagnostics** in the Terminals tab: one tap tests address, phone→companion,
  pairing token, companion→terminal, terminal→broker, WebSocket stream, market data, chart data and
  risk policy, and reports the real result of every hop.
- In-app instructions for generating the one-time pairing code on the Windows PC.
- JVM tests for companion-URL normalisation.

## [1.2.1] — 2026-12-30

### Fixed
- Market Watch search is debounced (350 ms) so typing cannot burst the companion rate limiter
  (120 requests/minute) and lock the user out with HTTP 429.

## [1.2.0] — 2026-12-29

### Added
- **State layer:** `AppViewModel` + `StateFlow` owns every screen's data, so pairing, tickets and
  settings survive rotation and configuration changes.
- **Persistence:** `AppPreferences` remembers companion URL, device name, theme, last symbol and
  timeframe; the pairing token is encrypted with Android Keystore (AES-GCM) with a logged fallback.
- **Live data everywhere:** Market Watch symbols, OHLC candles, open positions, pending orders,
  30-day deal history, terminal list and risk policy are all pulled from the companion agent.
- **Trading:** real market orders with SL/TP, SL/TP modification, partial and full position close,
  each behind an explicit live-trade confirmation sheet.
- **Terminal management:** discover, register, activate, rename, remove terminals; unpair the phone.
- **Risk management:** limits are saved to and enforced by the companion (emergency stop, max lot
  size, max open positions, max daily loss, max drawdown). Turning the emergency stop switch off
  restores automation intentionally.
- **Companion live stream:** background broadcaster pushes an authenticated snapshot every 2 seconds
  to every paired device, plus `/api/v1/snapshot` for cold starts and pull-to-refresh.
- **Live-trade enforcement:** the companion rejects unconfirmed orders on real-money accounts and
  fails safe when the account mode cannot be determined.
- **Security hardening:** cleartext HTTP is limited to private networks by `CompanionUrlValidator`
  (LAN, loopback, Tailscale CGNAT, `.local`, `.ts.net`); public hosts must use HTTPS.
- **Tests:** Android JVM tests for JSON mappers, backoff policy and URL validation; companion tests
  for WebSocket auth, snapshot payloads, ping/refresh, the broadcast loop and live confirmation
  (23 Python tests total).

### Changed
- Release APKs are signed with a stable identity (v2 + v3 schemes) and named
  `universal-mt5-android.apk`; CI fails if the APK is not installable.
- Monochrome adaptive + monochrome launcher icon; black window/status/navigation bars.

### Fixed
- Android previously never persisted the pairing token and lost it on every restart.
- The candlestick chart never fetched rates; the order ticket never submitted orders.
- Positions, terminals and risk settings were UI-only and never reached the companion.

## [1.0.0] — 2026-12-28

- First public release: pairing flow, 3-layer connection status, iOS 27 Liquid Glass design system,
  Windows companion agent with pairing tokens, risk controls, idempotent execution and audit log.
