"""Intelligent clipboard credential parser for Quick Paste.

Supports multiple common MT5 broker email/message formats:
- Key-value lines: "Login: 12345678", "Password: secret", "Server: Exness-MT5Trial"
- Semicolon/pipe/comma separated formats
- Free-form text containing broker names and server identifiers

NOTE: This module never reads the clipboard automatically and never logs passwords.
"""

from __future__ import annotations

import re
from typing import Optional

from app.models import AccountType, ParsedCredentialsResponse

KNOWN_BROKERS = [
    "Exness",
    "Deriv",
    "XM",
    "IC Markets",
    "Pepperstone",
    "OANDA",
    "FxPro",
    "FP Markets",
    "Admiral Markets",
    "Admirals",
    "FBS",
    "OctaFX",
    "Octa",
    "Tickmill",
    "HFM",
    "HotForex",
    "Vantage",
    "RoboForex",
    "AvaTrade",
]

_LOGIN_PATTERNS = [
    re.compile(r"(?i)(?:login|account(?:\s*(?:id|number|no|#))?|mt5\s*id|id)\s*[:=\-]\s*(\d{4,15})"),
]
_SERVER_PATTERNS = [
    re.compile(r"(?i)(?:server|trade\s*server|mt5\s*server|broker\s*server)\s*[:=\-]\s*([A-Za-z0-9._\-]+)"),
]
_PASSWORD_PATTERNS = [
    re.compile(r"(?i)(?:password|pass|pwd|master\s*password|trader\s*password)\s*[:=\-]\s*(\S+)"),
]
_BROKER_PATTERNS = [
    re.compile(r"(?i)(?:broker|company)\s*[:=\-]\s*([^\r\n;|]+)"),
]


def _infer_broker(text: str, server: Optional[str]) -> Optional[str]:
    lower_text = text.lower()
    for broker in KNOWN_BROKERS:
        if broker.lower() in lower_text:
            return broker
    if server:
        lower_server = server.lower()
        for broker in KNOWN_BROKERS:
            compact = broker.lower().replace(" ", "")
            if compact in lower_server.replace(" ", ""):
                return broker
    return None


def _infer_account_type(text: str, server: Optional[str]) -> Optional[AccountType]:
    combined = f"{text} {server or ''}".lower()
    if any(token in combined for token in ("demo", "trial", "practice")):
        return AccountType.DEMO
    if any(token in combined for token in ("real", "live")):
        return AccountType.LIVE
    return None


def parse_credentials(raw_text: str) -> ParsedCredentialsResponse:
    """Parse MT5 credentials from user-pasted text."""
    text = raw_text.strip()
    warnings: list[str] = []

    login: Optional[int] = None
    for pat in _LOGIN_PATTERNS:
        m = pat.search(text)
        if m:
            login = int(m.group(1))
            break

    server: Optional[str] = None
    for pat in _SERVER_PATTERNS:
        m = pat.search(text)
        if m:
            server = m.group(1).strip()
            break

    password: Optional[str] = None
    for pat in _PASSWORD_PATTERNS:
        m = pat.search(text)
        if m:
            password = m.group(1).strip()
            break

    broker: Optional[str] = None
    for pat in _BROKER_PATTERNS:
        m = pat.search(text)
        if m:
            broker = m.group(1).strip()
            break

    if broker is None:
        broker = _infer_broker(text, server)

    account_type = _infer_account_type(text, server)

    if login is None:
        warnings.append("Account login ID was not detected; please enter it manually.")
    if server is None:
        warnings.append("Broker server was not detected; please verify and enter it manually.")
    if password is None:
        warnings.append("Password was not detected; please enter it manually.")

    return ParsedCredentialsResponse(
        broker=broker,
        server=server,
        login=login,
        password_present=password is not None,
        password=password,
        account_type=account_type,
        warnings=warnings,
    )
