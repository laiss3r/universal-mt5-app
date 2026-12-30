"""Configuration for the Universal MT5 Windows Companion Agent."""

from __future__ import annotations

import os
from pathlib import Path

APP_NAME = "Universal MT5 Companion"
APP_VERSION = "1.2.0"

DATA_DIR = Path(os.environ.get("UNIVERSAL_MT5_DATA_DIR", Path.home() / ".universal-mt5"))
DB_PATH = Path(os.environ.get("UNIVERSAL_MT5_DB_PATH", DATA_DIR / "agent.db"))

# Bind to localhost by default for safety; set to 0.0.0.0 explicitly when using
# private LAN / Tailscale / WireGuard networking.
HOST = os.environ.get("UNIVERSAL_MT5_HOST", "127.0.0.1")
PORT = int(os.environ.get("UNIVERSAL_MT5_PORT", "8765"))

PAIRING_CODE_TTL_SECONDS = int(os.environ.get("UNIVERSAL_MT5_PAIRING_TTL", "300"))

# Interval between authenticated WebSocket live snapshot pushes (seconds).
WS_BROADCAST_INTERVAL_SECONDS = float(os.environ.get("UNIVERSAL_MT5_WS_INTERVAL", "2.0"))
MAX_REQUESTS_PER_MINUTE = int(os.environ.get("UNIVERSAL_MT5_RATE_LIMIT", "120"))
ALLOWED_ORIGINS = [
    origin.strip()
    for origin in os.environ.get("UNIVERSAL_MT5_ALLOWED_ORIGINS", "").split(",")
    if origin.strip()
]

# Risk defaults (user-configurable via API / companion UI)
DEFAULT_MAX_OPEN_POSITIONS = 20
DEFAULT_MAX_LOT_SIZE = 10.0
DEFAULT_MAX_DAILY_LOSS = 0.0  # 0.0 means disabled until configured
DEFAULT_MAX_DRAWDOWN_PCT = 0.0  # 0.0 means disabled until configured
