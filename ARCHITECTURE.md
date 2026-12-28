# Architecture

```text
+-----------------------+       Private LAN / Tailscale / WireGuard       +-----------------------------+
|  Android Application  | <---------------------------------------------> |  Windows MT5 Companion      |
|  Kotlin + Compose     |       Authenticated HTTP + WebSocket            |  Python + FastAPI + SQLite  |
|  Android Keystore     |       Bearer token (SHA-256 hashed on server)   |  Windows Credential Manager |
+-----------------------+                                                 +--------------+--------------+
                                                                                         |
                                                                                         | Official MetaTrader5
                                                                                         | Python Package (IPC)
                                                                                         v
                                                                          +--------------+--------------+
                                                                          |   MetaTrader 5 Terminal(s)  |
                                                                          |   + Optional MQL5 EA Bridge |
                                                                          +--------------+--------------+
                                                                                         |
                                                                                         v
                                                                          +--------------+--------------+
                                                                          |       Broker Server         |
                                                                          +-----------------------------+
```

## Design Highlights

1. **Local-first:** No central cloud server is required. Your Windows PC/VPS talks directly to MT5 and stays under your control.
2. **Three-stage connection reporting:**
   - Android → Companion Agent
   - Companion Agent → MT5 Terminal
   - MT5 Terminal → Broker Server
3. **Power reality:** A Windows PC must remain powered on and connected to the internet for its MT5 terminal to execute trades remotely.
