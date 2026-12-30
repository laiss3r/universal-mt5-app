"""Snapshot normalisation shared by HTTP responses and WebSocket live pushes."""

from __future__ import annotations

import time
from typing import Any, Optional


def normalise_account(info: Optional[dict[str, Any]]) -> Optional[dict[str, Any]]:
    """Map raw MT5 account_info fields onto stable, documented keys.

    Returns ``None`` when no real account is connected — the API never invents
    balances, equity or margins.
    """
    if not info:
        return None

    def _f(key: str) -> Optional[float]:
        value = info.get(key)
        try:
            return float(value) if value is not None else None
        except (TypeError, ValueError):
            return None

    return {
        "login": info.get("login"),
        "name": info.get("name"),
        "server": info.get("server"),
        "currency": info.get("currency"),
        "company": info.get("company"),
        "leverage": info.get("leverage"),
        "trade_mode": info.get("trade_mode"),
        "balance": _f("balance"),
        "equity": _f("equity"),
        "used_margin": _f("margin"),
        "free_margin": _f("margin_free"),
        "margin_level": _f("margin_level"),
        "floating_pnl": _f("profit"),
        "credit": _f("credit"),
        "raw": info,
    }


def account_is_live(info: Optional[dict[str, Any]]) -> bool:
    """True when the connected account is a real-money account.

    MT5 ``trade_mode``: 0 = demo, 1 = contest, 2 = real. When the mode cannot be
    determined the account is treated as live so that an extra confirmation is
    always required (fail-safe, never fail-open).
    """
    if not info:
        return False
    mode = info.get("trade_mode")
    if mode is None:
        return True
    try:
        return int(mode) == 2
    except (TypeError, ValueError):
        return True


def build_snapshot(
    connection: dict[str, Any],
    account: Optional[dict[str, Any]],
    positions: list[dict[str, Any]],
    orders: list[dict[str, Any]],
    risk: dict[str, Any],
) -> dict[str, Any]:
    """Live payload pushed over the authenticated WebSocket."""
    return {
        "type": "snapshot",
        "ts": time.time(),
        "data": {
            "connection": connection,
            "account": normalise_account(account),
            "positions": positions,
            "open_positions_count": len(positions),
            "pending_orders_count": len(orders),
            "risk": risk,
        },
    }
