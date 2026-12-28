"""Risk management guardrails evaluated on the Windows companion side.

These checks reduce accidental or unauthorized oversized orders, but cannot
guarantee against market gaps, slippage, broker execution failures, or network outages.
"""

from __future__ import annotations

from typing import Optional
from app.models import RiskConfig


class RiskViolation(ValueError):
    """Raised when an order violates configured risk controls."""


def validate_order_against_risk(
    config: RiskConfig,
    symbol: str,
    volume: float,
    open_positions_count: int,
    daily_pnl: Optional[float] = None,
    balance: Optional[float] = None,
    equity: Optional[float] = None,
    is_automated: bool = False,
) -> None:
    """Validate an incoming trading command against the active risk policy."""
    if config.emergency_stop_active:
        raise RiskViolation(
            "Emergency stop is active. New orders are blocked until you explicitly reset it."
        )

    if is_automated and not config.automated_trading_enabled:
        raise RiskViolation("Automated trading is currently disabled in Risk Management.")

    normalized = symbol.strip().upper()

    if config.blocked_symbols and normalized in {s.upper() for s in config.blocked_symbols}:
        raise RiskViolation(f"Symbol {normalized} is blocked by Risk Management.")

    if config.allowed_symbols and normalized not in {s.upper() for s in config.allowed_symbols}:
        raise RiskViolation(f"Symbol {normalized} is not in the allowed symbols list.")

    if config.max_open_positions > 0 and open_positions_count >= config.max_open_positions:
        raise RiskViolation(
            f"Maximum open positions limit ({config.max_open_positions}) has been reached."
        )

    if volume > config.max_lot_size:
        raise RiskViolation(
            f"Volume {volume} exceeds maximum allowed lot size ({config.max_lot_size})."
        )

    if config.max_daily_loss > 0 and daily_pnl is not None and daily_pnl <= -abs(config.max_daily_loss):
        raise RiskViolation(
            f"Maximum daily loss limit ({config.max_daily_loss}) has been reached."
        )

    if config.max_drawdown_pct > 0 and balance and balance > 0 and equity is not None:
        drawdown_pct = max(0.0, ((balance - equity) / balance) * 100.0)
        if drawdown_pct >= config.max_drawdown_pct:
            raise RiskViolation(
                f"Maximum drawdown limit ({config.max_drawdown_pct:.2f}%) reached (current: {drawdown_pct:.2f}%)."
            )
