"""Integration tests for the FastAPI companion agent (mock-free real HTTP layer)."""

from pathlib import Path
from fastapi.testclient import TestClient

from app.main import create_app


def _make_client(tmp_path: Path) -> TestClient:
    app = create_app(db_path=tmp_path / "test_agent.db")
    return TestClient(app)


def test_health_reports_honest_disconnected_state(tmp_path: Path):
    client = _make_client(tmp_path)
    res = client.get("/api/v1/health")
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "ok"
    assert body["connection"]["android_to_companion"] is True
    assert body["connection"]["terminal_to_broker"] is False


def test_protected_endpoint_rejects_unauthenticated(tmp_path: Path):
    client = _make_client(tmp_path)
    res = client.get("/api/v1/account/summary")
    assert res.status_code == 401


def test_pairing_flow_and_device_revocation(tmp_path: Path):
    client = _make_client(tmp_path)

    # 1. Generate one-time pairing code locally
    code_res = client.post("/api/v1/pairing/code")
    assert code_res.status_code == 200
    code = code_res.json()["pairing_code"]

    # 2. Pair Android device
    pair_res = client.post(
        "/api/v1/pairing/pair",
        json={"pairing_code": code, "device_name": "Pixel Test", "device_platform": "android"},
    )
    assert pair_res.status_code == 200
    token = pair_res.json()["device_token"]
    device_id = pair_res.json()["device_id"]
    headers = {"Authorization": f"Bearer {token}"}

    # 3. Code cannot be reused
    reuse_res = client.post(
        "/api/v1/pairing/pair",
        json={"pairing_code": code, "device_name": "Replay Device", "device_platform": "android"},
    )
    assert reuse_res.status_code == 401

    # 4. Authenticated request succeeds
    summary = client.get("/api/v1/account/summary", headers=headers)
    assert summary.status_code == 200
    assert summary.json()["account"] is None

    # 5. Revoke device and confirm access is immediately denied
    rev = client.delete(f"/api/v1/devices/{device_id}", headers=headers)
    assert rev.status_code == 200
    after_rev = client.get("/api/v1/account/summary", headers=headers)
    assert after_rev.status_code == 401


def test_idempotency_and_emergency_stop(tmp_path: Path):
    client = _make_client(tmp_path)
    code = client.post("/api/v1/pairing/code").json()["pairing_code"]
    token = client.post(
        "/api/v1/pairing/pair",
        json={"pairing_code": code, "device_name": "Test Phone"},
    ).json()["device_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # Market order when disconnected returns honest rejected status
    payload = {
        "idempotency_key": "order-unique-key-001",
        "symbol": "EURUSD",
        "side": "BUY",
        "volume": 0.1,
    }
    r1 = client.post("/api/v1/trade/market", json=payload, headers=headers)
    assert r1.status_code == 200
    assert r1.json()["status"] == "rejected"

    # Trigger emergency stop -> subsequent new order is blocked by risk control
    es = client.post("/api/v1/risk/emergency-stop", headers=headers)
    assert es.status_code == 200
    assert es.json()["emergency_stop_active"] is True

    payload2 = {
        "idempotency_key": "order-unique-key-002",
        "symbol": "EURUSD",
        "side": "BUY",
        "volume": 0.1,
    }
    r2 = client.post("/api/v1/trade/market", json=payload2, headers=headers)
    assert r2.status_code == 400
    assert "Emergency stop" in r2.json()["detail"]
