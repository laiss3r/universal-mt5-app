# UNIVERSAL MT5

A completely free, open-source, local-first Android application and Windows companion for connecting, monitoring, and trading on MetaTrader 5 (MT5) terminals remotely.

## Key Principles

- **Zero mandatory cost:** No subscription, no paid backend, no paid relay, no mandatory VPS, no paid broker API.
- **No fake functionality:** Honest 3-layer connection status (`Android → Companion → Terminal → Broker`). Real MT5 integration via the official `MetaTrader5` Python package.
- **Security first:** Short-lived one-time pairing codes, SHA-256 hashed bearer tokens, OS keychain storage (Android Keystore & Windows Credential Manager), idempotent order execution, and server-side risk controls.
- **GitHub Actions builds:** All Android APKs/AABs and Windows companion executables are built automatically in GitHub Actions.

## Components

- `android/` — Native Kotlin + Jetpack Compose + Material 3 Android app (`com.universalm5.app`, minSdk 26).
- `windows-agent/` — Python + FastAPI + WebSocket + SQLite + official `MetaTrader5` companion agent.
- `mql5/` — Optional MQL5 Expert Advisor bridge (`UniversalMT5Bridge.mq5`).
- `.github/workflows/` — Android CI, Windows Companion CI, and Release workflows.

## Documentation

- [Architecture](ARCHITECTURE.md)
- [Installation](INSTALLATION.md)
- [Windows Setup](WINDOWS_SETUP.md)
- [MT5 Setup](MT5_SETUP.md)
- [Remote Connectivity](docs/REMOTE_CONNECTIVITY.md)
- [Security](SECURITY.md)
- [Testing](TESTING.md)
- [Zero-Cost Audit](ZERO_COST_AUDIT.md)
