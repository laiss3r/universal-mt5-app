# UNIVERSAL MT5

A completely free, open-source, local-first Android application and Windows companion for connecting, monitoring, and trading on MetaTrader 5 (MT5) terminals remotely.

- **Latest Release (`v1.4.0`):** https://github.com/laiss3r/universal-mt5-app/releases/tag/v1.4.0
- **Android APK (signed, installable):** [universal-mt5-android.apk](https://github.com/laiss3r/universal-mt5-app/releases/download/v1.4.0/universal-mt5-android.apk)
- **Android App Bundle:** [universal-mt5-android.aab](https://github.com/laiss3r/universal-mt5-app/releases/download/v1.4.0/universal-mt5-android.aab)
- **Windows Companion EXE:** [UniversalMT5Companion.exe](https://github.com/laiss3r/universal-mt5-app/releases/download/v1.4.0/UniversalMT5Companion.exe)
- **Windows Companion ZIP:** [UniversalMT5Companion-windows.zip](https://github.com/laiss3r/universal-mt5-app/releases/download/v1.4.0/UniversalMT5Companion-windows.zip)
- **MQL5 Bridge Source:** [universal-mt5-mql5.zip](https://github.com/laiss3r/universal-mt5-app/releases/download/v1.4.0/universal-mt5-mql5.zip)

---

## Connect in 4 steps — completely free

No account, no subscription, no cloud relay, no VPS. Your phone talks straight to your own Windows PC.

### Step 1 — Start the companion on Windows
Download `UniversalMT5Companion.exe`, open PowerShell in that folder and run it in LAN mode:

```powershell
.\UniversalMT5Companion.exe --lan
```

It prints the address your phone should use **and a one-time pairing code**:

<img src="docs/screenshots/connect/01-companion-startup.png" alt="Companion prints its LAN address and a one-time pairing code" width="720">

> If Windows Firewall prompts you, allow **private networks**. Blocked anyway? Run in an admin PowerShell:
> `New-NetFirewallRule -DisplayName "Universal MT5" -Direction Inbound -LocalPort 8765 -Protocol TCP -Action Allow`

### Step 2 — Pair the phone
Install the APK, open **Terminals**, paste the address and the code, tap **Pair with Windows Companion**.
The token is stored encrypted with Android Keystore, so this is a one-time step.

<img src="docs/screenshots/connect/02-pair-from-phone.png" alt="Terminals tab: companion URL, device name and one-time pairing code" width="330">

### Step 3 — Prove the whole chain works
Tap **Run End-to-End Test**. Ten real checks run — address, phone → companion, companion → MT5 terminal,
terminal → broker, pairing token, authenticated snapshot, WebSocket stream, Market Watch, chart data and
risk policy — each returning `OK`, `WARN` or `FAIL` with the honest reason.

<img src="docs/screenshots/connect/03-run-diagnostics.png" alt="End-to-end diagnostics showing every hop as OK" width="330">

### Step 4 — Link the account and trade
Go back to **Home → Link MT5 Account**, choose Windows / MacBook (experimental) / VPS, enter the broker
credentials (or use Quick Paste). Demo and Live are separated, and every live order needs an explicit
confirmation sheet.

<img src="docs/screenshots/connect/04-connected-and-ready.png" alt="Dashboard with all three connection layers green and live balance" width="330">

The same guide ships **inside the app**: Home → *Setup Guide*, Settings → *Connect for free*, or from the
Terminals tab while unpaired.

---

## Key Principles

- **Zero mandatory cost:** No subscription, no paid backend, no paid relay, no mandatory VPS, no paid broker API.
- **No fake functionality:** Honest 3-layer connection status (`Android → Companion → MT5 Terminal → Broker`). Real MT5 integration via the official `MetaTrader5` Python package.
- **Security first:** Short-lived one-time pairing codes, SHA-256 hashed bearer tokens, OS keychain storage (Android Keystore & Windows Credential Manager), idempotent order execution, and server-side risk controls.
- **GitHub Actions builds:** All Android APKs/AABs and Windows companion executables are built automatically in GitHub Actions.

---

## What is wired end-to-end (v1.4.0)

| Area | Behaviour |
| --- | --- |
| Pairing | One-time pairing code → bearer token stored in Android Keystore (AES-GCM) and remembered across restarts |
| Live stream | Authenticated WebSocket (`/ws/live`) with exponential backoff (1s → 30s) plus a 4s HTTP snapshot fallback |
| Dashboard | Real balance / equity / margin / free margin / floating P&L / position counts from MT5 |
| Trade | Market Watch symbols and OHLC candles from the terminal, timeframes M1–MN1, explicit live-trade confirmation sheet |
| Positions | Open positions, pending orders and 30-day deal history; modify SL/TP and partial or full close |
| Terminals | Discover, register, activate, rename, remove terminals; unpair the phone |
| Risk | Limits stored **and enforced on the companion**: emergency stop, max lot size, max open positions, max daily loss, max drawdown % |
| Diagnostics | One-tap end-to-end test of every hop (address → companion → terminal → broker → stream → market data) with honest per-step results |
| Appearance | iOS 27 Liquid Glass in **both dark and light mode**, with matching status/navigation bar icons |

Nothing is simulated: when no MT5 terminal is connected every screen shows an honest empty state instead of fake prices or fake fills.

---

## Components

- `android/` — Native Kotlin + Jetpack Compose Android app (`com.universalm5.app`, minSdk 26) with a custom iOS 27 Liquid Glass design system. **Zero Google Material dependencies.**
- `windows-agent/` — Python + FastAPI + WebSocket + SQLite + official `MetaTrader5` companion agent.
- `mql5/` — Optional MQL5 Expert Advisor bridge (`UniversalMT5Bridge.mq5`).
- `.github/workflows/` — Android CI, Windows Companion CI, and Release workflows.

---

## Connection Methods (Zero-Cost)

Universal MT5 does **not** require a central cloud server or paid relay. Your Android phone connects directly to your own Windows PC/VPS running `UniversalMT5Companion.exe` using any of the following methods:

### 1. Local Wi-Fi (LAN) — Best for Home / Office
- Connect both your Android phone and Windows PC to the same Wi-Fi network.
- Start the companion in LAN mode — it prints your addresses **and a one-time pairing code**:
  ```powershell
  .\UniversalMT5Companion.exe --lan
  ```
  ```text
  Universal MT5 Companion 1.4.0
  Listening on http://0.0.0.0:8765
  Phone can use: http://192.168.1.50:8765
  One-time pairing code: AGB8-8WVV   (valid 5 minutes, single use)
  ```
- In the Android app (**Terminals** tab), enter:
  ```text
  http://<YOUR-PC-LAN-IP>:8765
  ```
  Example: `http://192.168.1.50:8765`

### 2. Tailscale Personal (Optional) — Best for Remote Access Without Port Forwarding
- Install **Tailscale** on both your Windows PC and Android phone (free Personal tier where eligible).
- Sign in to the same Tailscale network on both devices.
- In the Android app (**Terminals** tab), use your Windows machine's private Tailscale IP:
  ```text
  http://<TAILSCALE-IP>:8765
  ```
  Example: `http://100.64.12.34:8765`

### 3. Self-Hosted WireGuard (Optional) — Fully Self-Hosted Private VPN
- Set up a WireGuard peer tunnel between your Android phone and Windows PC / VPS.
- Route port `8765` strictly inside the encrypted WireGuard interface (never expose it directly to the public internet).
- In the Android app (**Terminals** tab), enter your Windows peer's WireGuard IP:
  ```text
  http://<WIREGUARD-IP>:8765
  ```

### Device Pairing Flow
![Universal MT5 Connection Flow](docs/screenshots/00-connection-flow.png)

1. On your Windows PC, generate a single-use, 5-minute pairing code (loopback-only):
   ```powershell
   Invoke-RestMethod -Method Post http://127.0.0.1:8765/api/v1/pairing/code
   ```
2. Open **Terminals** in the Android app.
3. Enter your companion URL (`LAN` / `Tailscale` / `WireGuard`), the `XXXX-XXXX` pairing code, and your device name.
4. Tap **Pair with Windows Companion**. The agent issues a bearer token stored encrypted on Android and hashed with SHA-256 in SQLite on Windows.

### 3-Layer Connection Status
The **Home** dashboard reports three independent connection states:
1. **Android → Companion Agent** (network reachability & valid pairing token)
2. **Companion → MT5 Terminal** (official `MetaTrader5` Python package initialized on Windows)
3. **MT5 Terminal → Broker** (active broker login & live server session)

> **Note:** Your Windows computer must remain powered on and connected to the internet for its MT5 terminal to stay remotely accessible.

---

## App Screen Previews (Exact UI)

| Home Dashboard | Terminals & Pairing | Account Linking & Quick Paste |
| :---: | :---: | :---: |
| ![Home Dashboard](docs/screenshots/01-home-dashboard.png) | ![Terminals and Pairing](docs/screenshots/02-terminals-pairing.png) | ![Account Linking](docs/screenshots/03-account-linking.png) |

| Market Watch & Trade | Positions & History | Settings |
| :---: | :---: | :---: |
| ![Market Watch and Trade](docs/screenshots/04-market-watch-trade.png) | ![Positions and History](docs/screenshots/05-positions-history.png) | ![Settings](docs/screenshots/06-settings.png) |

---

## Application Screens

### Bottom Navigation (5 Tabs)
1. **Home** — Dashboard & 3-layer connection status
2. **Trade** — Market Watch, charts & order execution
3. **Positions** — Open positions, pending orders & history
4. **Terminals** — Companion pairing & terminal manager
5. **Settings** — Preferences, security & about

### Full Screen Catalog (28 Screens)

#### Onboarding & Pairing
1. **Splash Screen** — Branded launch & session initialization
2. **Onboarding** — Zero-cost, local-first architecture overview
3. **Welcome Screen** — Quick entry to pairing or account linking
4. **Device Pairing** — Companion URL, one-time `XXXX-XXXX` code, device naming & pairing

#### Dashboard & Account Linking
5. **Main Dashboard (`Home`)** — Balance, equity, free/used margin, floating P/L, open positions & 3-layer status card
6. **Account Linking** — Selectable terminal cards (`Windows`, `MacBook (Experimental)`, `VPS`), broker picker, Demo/Live toggle, show/hide password
7. **Quick Paste** — Explicit user-triggered clipboard parser (auto-detects Broker, Login, Password, Server; never reads clipboard in background)
8. **Saved Accounts** — Stored MT5 account metadata list
9. **Saved Terminals** — Multi-terminal cards with quick switching
10. **Terminal Discovery** — Auto-detected Windows MT5 installations (`terminal64.exe`)
11. **Terminal Manager** — Rename, activate, disconnect, remove & view terminal health
12. **Account Details** — Broker, server, login, leverage & currency details

#### Market Data & Trading
13. **Market Watch (`Trade`)** — Live Bid/Ask, spread & symbol search from connected MT5 terminal
14. **Trading Chart** — OHLC candlestick/line chart support (`M1`, `M5`, `M15`, `M30`, `H1`, `H4`, `D1`, `W1`, `MN1`)
15. **Buy/Sell Interface** — Market orders & pending orders (`Buy/Sell Limit`, `Buy/Sell Stop`, `Stop Limit`) with explicit live-trade confirmation & idempotency keys

#### Positions & History
16. **Open Positions (`Positions`)** — Live symbol, side, volume, entry, current price, SL/TP, swap, commission & floating P/L
17. **Pending Orders** — Active pending orders list
18. **Order Details** — Ticket breakdown, SL/TP modification, partial & full close actions
19. **Trading History** — Closed deals & trade outcomes with date filtering
20. **Account History** — Account balance/transaction history where provided by broker

#### Automation & Risk Management
21. **Automated Trading** — Terminal-hosted EA overview & status
22. **EA Management** — Optional MQL5 Expert Advisor bridge controls & logs
23. **Risk Management** — Max daily loss, max drawdown %, max open positions, max lot size, allowed/blocked symbols & emergency stop

#### Settings & Information
24. **Notifications** — Connection & execution status alerts
25. **Connection Settings** — Companion URL, LAN/Tailscale/WireGuard guidance & reconnect settings
26. **Security Settings** — Device revocation, Keystore protection & audit log access
27. **Appearance Settings** — Dark / Light theme toggle
28. **About Universal MT5** — Version (`v1.0.0`), open-source notice & zero-cost statement

---

## Documentation

- [Architecture](ARCHITECTURE.md)
- [Installation](INSTALLATION.md)
- [Windows Setup](WINDOWS_SETUP.md)
- [MT5 Setup](MT5_SETUP.md)
- [Remote Connectivity](docs/REMOTE_CONNECTIVITY.md)
- [Security](SECURITY.md)
- [Testing](TESTING.md)
- [Zero-Cost Audit](ZERO_COST_AUDIT.md)

---

## Credits

**Developed with love by Laiser** — [@laiss3r](https://github.com/laiss3r)

Universal MT5 is a solo-maintained, free and open-source project: no company, no funding, no paid tiers.
Issues, ideas and pull requests are welcome in the [issue tracker](https://github.com/laiss3r/universal-mt5-app/issues).

### Built with

- [Jetpack Compose](https://developer.android.com/jetpack/compose) — custom iOS 27 Liquid Glass design system, no Google Material dependency
- [OkHttp](https://square.github.io/okhttp/) — HTTP + WebSocket transport
- [FastAPI](https://fastapi.tiangolo.com/) and [uvicorn](https://www.uvicorn.org/) — Windows companion agent
- [MetaTrader5 Python package](https://www.mql5.com/en/docs/python_metatrader5) — official broker/terminal integration
- [PyInstaller](https://pyinstaller.org/) — single-file Windows companion build

### Disclaimer

Trading leveraged instruments carries a high risk of loss. Universal MT5 is an interface to *your own*
terminal: it is not a broker, gives no financial advice, and cannot guarantee execution. Test on a demo
account first.
