"""Secure credential storage wrapper using the OS keychain.

On Windows this uses Windows Credential Manager via `keyring`.
Broker passwords are never written to SQLite, JSON, source code, or logs.
"""

from __future__ import annotations

import logging
from typing import Optional

logger = logging.getLogger(__name__)

SERVICE_NAME = "UniversalMT5Companion"

try:
    import keyring  # type: ignore
    KEYRING_AVAILABLE = True
except Exception:  # pragma: no cover
    keyring = None
    KEYRING_AVAILABLE = False


def _account_key(server: str, login: int) -> str:
    return f"{server.strip().lower()}::{login}"


def save_broker_password(server: str, login: int, password: str) -> bool:
    """Store a broker password in the OS credential store."""
    if not KEYRING_AVAILABLE:
        logger.warning("OS keyring backend is unavailable; password was not persisted.")
        return False
    try:
        keyring.set_password(SERVICE_NAME, _account_key(server, login), password)
        return True
    except Exception as exc:
        logger.error("Failed to save credential in OS keyring: %s", type(exc).__name__)
        return False


def get_broker_password(server: str, login: int) -> Optional[str]:
    """Retrieve a broker password from the OS credential store."""
    if not KEYRING_AVAILABLE:
        return None
    try:
        return keyring.get_password(SERVICE_NAME, _account_key(server, login))
    except Exception as exc:
        logger.error("Failed to read credential from OS keyring: %s", type(exc).__name__)
        return None


def delete_broker_password(server: str, login: int) -> bool:
    """Remove a broker password from the OS credential store."""
    if not KEYRING_AVAILABLE:
        return False
    try:
        keyring.delete_password(SERVICE_NAME, _account_key(server, login))
        return True
    except Exception:
        return False
