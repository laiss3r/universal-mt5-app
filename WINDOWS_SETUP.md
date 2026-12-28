# Windows Companion Setup

## Requirements
- Windows 10/11 (64-bit)
- MetaTrader 5 Desktop installed
- Python 3.11+ (only if running from source; not needed for the PyInstaller `.exe`)

## Running from source
```powershell
cd windows-agent
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
$env:UNIVERSAL_MT5_HOST = "0.0.0.0"   # Only on trusted LAN / Tailscale / WireGuard
python -m app.main
```

## Security Notice
Do **not** port-forward port `8765` directly to the public internet without TLS and a private VPN (Tailscale Personal or WireGuard).
