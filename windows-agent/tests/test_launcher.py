"""Tests for the console launcher banner and pairing-code issuance."""

from __future__ import annotations

from pathlib import Path

from app.launcher import banner, issue_pairing_code
from storage.database import AgentDatabase


def test_banner_warns_when_bound_to_loopback_only():
    text = banner(host="127.0.0.1", port=8765, addresses=["192.168.1.50"], pairing_code="ABCD-1234")
    assert "loopback only" in text
    assert "--lan" in text
    assert "http://192.168.1.50:8765" in text
    assert "ABCD-1234" in text


def test_banner_shows_reachable_addresses_on_lan():
    text = banner(host="0.0.0.0", port=8765, addresses=["192.168.1.50", "100.64.12.34"])
    assert "Phone can use" in text
    assert "http://100.64.12.34:8765" in text
    assert "loopback only" not in text


def test_banner_handles_missing_network():
    text = banner(host="0.0.0.0", port=8765, addresses=[])
    assert "No LAN address detected" in text


def test_issued_pairing_code_is_single_use(tmp_path: Path):
    db = AgentDatabase(tmp_path / "launcher.db")
    code, expires_at = issue_pairing_code(db)
    assert len(code) >= 6
    assert expires_at > 0
    assert db.consume_pairing_code(code) is True
    assert db.consume_pairing_code(code) is False
