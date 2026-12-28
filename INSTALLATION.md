# Installation Guide

1. Download the latest release assets from GitHub Releases (`v1.0.0`):
   - `app-release.apk` (Android)
   - `UniversalMT5Companion-windows.zip` (Windows)
2. Follow [WINDOWS_SETUP.md](WINDOWS_SETUP.md) to launch the companion on your Windows machine.
3. Follow [MT5_SETUP.md](MT5_SETUP.md) to connect your MetaTrader 5 terminal.
4. Install the Android APK on your phone (Android 8.0 / API 26 or newer).
5. On the Windows companion, generate a one-time pairing code via `POST http://127.0.0.1:8765/api/v1/pairing/code`.
6. In the Android app, open **Terminals**, enter your companion URL (LAN IP, Tailscale IP, or WireGuard IP) and pairing code, then tap **Pair with Windows Companion**.
