# Changelog

All notable changes to Universal MT5. This project follows [Semantic Versioning](https://semver.org/).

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
