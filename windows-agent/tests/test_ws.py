"""WebSocket live-stream, snapshot and live-trade confirmation tests."""

from __future__ import annotations

import time
from pathlib import Path
from typing import Any, Optional

import pytest
from fastapi.testclient import TestClient
from starlette.websockets import WebSocketDisconnect

import app.main as main_module
from app.main import create_app
from app.models import ConnectionState, ExecutionResult, ExecutionStatus, MarketOrderRequest
from app.snapshot import account_is_live, build_snapshot, normalise_account


class FakeMT5Client:
    """Deterministic stand-in for the real MetaTrader5 client (no network, no terminal)."""

    def __init__(self, live_account: bool = False, connected: bool = False) -> None:
        self.connected = connected
        self.live_account = live_account
        self.orders_sent: list[MarketOrderRequest] = []

    def get_connection_state(self) -> ConnectionState:
        return ConnectionState(
            android_to_companion=True,
            companion_to_terminal=self.connected,
            terminal_to_broker=self.connected,
            mt5_package_available=True,
            active_account=12345678 if self.connected else None,
            active_server="Broker-Demo" if self.connected else None,
            status_code="CONNECTED" if self.connected else "DISCONNECTED",
            detail="Fake client state.",
        )

    def get_account_info(self) -> Optional[dict[str, Any]]:
        if not self.connected:
            return None
        return {
            "login": 12345678,
            "name": "Test Account",
            "server": "Broker-Demo",
            "currency": "USD",
            "leverage": 500,
            "trade_mode": 2 if self.live_account else 0,
            "balance": 1000.0,
            "equity": 1012.5,
            "margin": 12.5,
            "margin_free": 1000.0,
            "margin_level": 8100.0,
            "profit": 12.5,
        }

    def get_positions(self) -> list[dict[str, Any]]:
        if not self.connected:
            return []
        return [
            {
                "ticket": 900001,
                "symbol": "EURUSD",
                "type": 0,
                "volume": 0.1,
                "price_open": 1.1,
                "price_current": 1.101,
                "sl": 0.0,
                "tp": 0.0,
                "profit": 10.0,
            }
        ]

    def get_orders(self) -> list[dict[str, Any]]:
        return []

    def get_history_deals(self, date_from: float, date_to: float) -> list[dict[str, Any]]:
        return []

    def get_symbols(self, search: Optional[str] = None) -> list[dict[str, Any]]:
        return [{"symbol": "EURUSD", "bid": 1.1, "ask": 1.1001, "digits": 5, "spread": 1}]

    def get_rates(self, symbol: str, timeframe: str, count: int = 200) -> list[dict[str, Any]]:
        return [
            {"time": int(time.time()), "open": 1.1, "high": 1.11, "low": 1.09, "close": 1.105}
        ] * 2

    def send_market_order(self, req: MarketOrderRequest) -> ExecutionResult:
        self.orders_sent.append(req)
        return ExecutionResult(
            status=ExecutionStatus.SUCCESS,
            order_ticket=555001,
            deal_ticket=555002,
            retcode=10009,
            message="Executed",
            idempotency_key=req.idempotency_key,
        )

    def send_pending_order(self, req):  # pragma: no cover - unused in tests
        raise NotImplementedError

    def modify_position(self, req):  # pragma: no cover
        raise NotImplementedError

    def close_position(self, req):  # pragma: no cover
        raise NotImplementedError

    def disconnect(self) -> None:
        self.connected = False


def _paired_client(tmp_path: Path, fake: Optional[FakeMT5Client] = None) -> tuple[TestClient, dict[str, str]]:
    application = create_app(db_path=tmp_path / "ws_test.db", mt5_client=fake or FakeMT5Client())
    client = TestClient(application)
    code = client.post("/api/v1/pairing/code").json()["pairing_code"]
    token = client.post(
        "/api/v1/pairing/pair",
        json={"pairing_code": code, "device_name": "WS Test Phone"},
    ).json()["device_token"]
    return client, {"Authorization": f"Bearer {token}"}


# --- Snapshot helpers -------------------------------------------------------


def test_normalise_account_never_invents_values():
    assert normalise_account(None) is None
    normalised = normalise_account({"balance": 10, "equity": 11, "margin": 1, "margin_free": 9, "profit": 1})
    assert normalised["balance"] == 10.0
    assert normalised["used_margin"] == 1.0
    assert normalised["free_margin"] == 9.0
    assert normalised["floating_pnl"] == 1.0


def test_account_is_live_fails_safe():
    assert account_is_live(None) is False
    assert account_is_live({"trade_mode": 0}) is False
    assert account_is_live({"trade_mode": 2}) is True
    # Unknown mode must require confirmation.
    assert account_is_live({"some": "thing"}) is True


def test_build_snapshot_counts():
    snap = build_snapshot(
        connection={"status_code": "CONNECTED"},
        account={"balance": 5.0},
        positions=[{"ticket": 1}, {"ticket": 2}],
        orders=[],
        risk={"emergency_stop_active": False},
    )
    assert snap["type"] == "snapshot"
    assert snap["data"]["open_positions_count"] == 2
    assert snap["data"]["pending_orders_count"] == 0


# --- WebSocket --------------------------------------------------------------


def test_ws_rejects_unauthenticated_connection(tmp_path: Path):
    client, _ = _paired_client(tmp_path)
    with pytest.raises(WebSocketDisconnect) as excinfo:
        with client.websocket_connect("/ws/live?token=not-a-real-token") as ws:
            ws.receive_json()
    assert excinfo.value.code == 4401


def test_ws_sends_snapshot_and_answers_ping_and_refresh(tmp_path: Path):
    fake = FakeMT5Client(connected=True)
    client, _headers = _paired_client(tmp_path, fake)
    code = client.post("/api/v1/pairing/code").json()["pairing_code"]
    token = client.post(
        "/api/v1/pairing/pair",
        json={"pairing_code": code, "device_name": "Streaming Phone"},
    ).json()["device_token"]

    with client.websocket_connect(f"/ws/live?token={token}") as ws:
        first = ws.receive_json()
        assert first["type"] == "snapshot"
        assert first["data"]["account"]["balance"] == 1000.0
        assert first["data"]["open_positions_count"] == 1

        ws.send_text("ping")
        pong = ws.receive_json()
        assert pong["type"] == "pong"

        ws.send_text('{"type": "refresh"}')
        refreshed = ws.receive_json()
        assert refreshed["type"] == "snapshot"


def test_ws_broadcasts_live_snapshot_on_interval(tmp_path: Path, monkeypatch: pytest.MonkeyPatch):
    monkeypatch.setattr(main_module, "WS_BROADCAST_INTERVAL_SECONDS", 0.05)
    fake = FakeMT5Client(connected=True)
    client, _headers = _paired_client(tmp_path, fake)
    code = client.post("/api/v1/pairing/code").json()["pairing_code"]
    token = client.post(
        "/api/v1/pairing/pair",
        json={"pairing_code": code, "device_name": "Background Phone"},
    ).json()["device_token"]

    with client:  # runs the lifespan broadcaster
        with client.websocket_connect(f"/ws/live?token={token}") as ws:
            assert ws.receive_json()["type"] == "snapshot"
            pushes = [ws.receive_json() for _ in range(2)]
            assert all(push["type"] == "snapshot" for push in pushes)
            assert all(push["data"]["connection"]["status_code"] == "CONNECTED" for push in pushes)


# --- Live trade confirmation ------------------------------------------------


def test_live_account_requires_explicit_confirmation(tmp_path: Path):
    fake = FakeMT5Client(connected=True, live_account=True)
    client, headers = _paired_client(tmp_path, fake)
    payload = {
        "idempotency_key": "live-order-key-0001",
        "symbol": "EURUSD",
        "side": "BUY",
        "volume": 0.1,
    }
    blocked = client.post("/api/v1/trade/market", json=payload, headers=headers)
    assert blocked.status_code == 400
    assert "confirmation required" in blocked.json()["detail"].lower()
    assert fake.orders_sent == []

    confirmed = client.post(
        "/api/v1/trade/market",
        json={**payload, "confirm_live_trade": True},
        headers=headers,
    )
    assert confirmed.status_code == 200
    assert confirmed.json()["status"] == "success"
    assert len(fake.orders_sent) == 1


def test_demo_account_trades_without_extra_confirmation(tmp_path: Path):
    fake = FakeMT5Client(connected=True, live_account=False)
    client, headers = _paired_client(tmp_path, fake)
    res = client.post(
        "/api/v1/trade/market",
        json={
            "idempotency_key": "demo-order-key-0001",
            "symbol": "EURUSD",
            "side": "SELL",
            "volume": 0.2,
        },
        headers=headers,
    )
    assert res.status_code == 200
    assert res.json()["status"] == "success"


def test_snapshot_endpoint_matches_websocket_payload(tmp_path: Path):
    fake = FakeMT5Client(connected=True)
    client, headers = _paired_client(tmp_path, fake)
    snap = client.get("/api/v1/snapshot", headers=headers).json()
    assert snap["type"] == "snapshot"
    assert snap["data"]["account"]["free_margin"] == 1000.0
    assert snap["data"]["risk"]["emergency_stop_active"] is False
