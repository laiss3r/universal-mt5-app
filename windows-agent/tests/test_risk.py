"""Unit tests for server-side risk management checks."""

import pytest
from app.models import RiskConfig
from app.risk import RiskViolation, validate_order_against_risk


def test_emergency_stop_blocks_orders():
    cfg = RiskConfig(emergency_stop_active=True)
    with pytest.raises(RiskViolation, match="Emergency stop"):
        validate_order_against_risk(cfg, "EURUSD", 0.1, open_positions_count=0)


def test_max_lot_size_blocks_oversized_order():
    cfg = RiskConfig(max_lot_size=1.0)
    with pytest.raises(RiskViolation, match="maximum allowed lot size"):
        validate_order_against_risk(cfg, "EURUSD", 1.5, open_positions_count=0)


def test_blocked_symbol_rejected():
    cfg = RiskConfig(blocked_symbols=["XAUUSD"])
    with pytest.raises(RiskViolation, match="blocked"):
        validate_order_against_risk(cfg, "xauusd", 0.1, open_positions_count=0)


def test_valid_order_passes():
    cfg = RiskConfig(max_lot_size=2.0, max_open_positions=5, allowed_symbols=["EURUSD", "GBPUSD"])
    validate_order_against_risk(cfg, "EURUSD", 0.5, open_positions_count=2, balance=1000.0, equity=980.0)
