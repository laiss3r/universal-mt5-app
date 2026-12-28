"""SQLite local-first storage for the Universal MT5 companion agent.

Note: Broker passwords are NEVER stored in this database.
"""

from __future__ import annotations

import json
import sqlite3
import time
import uuid
from pathlib import Path
from typing import Any, Optional

from app.models import AccountType, RiskConfig, TerminalInfo
from security.auth import hash_secret


class AgentDatabase:
    def __init__(self, db_path: Path) -> None:
        self.db_path = Path(db_path)
        self.db_path.parent.mkdir(parents=True, exist_ok=True)
        self._init_schema()

    def _connect(self) -> sqlite3.Connection:
        conn = sqlite3.connect(str(self.db_path))
        conn.row_factory = sqlite3.Row
        return conn

    def _init_schema(self) -> None:
        with self._connect() as conn:
            conn.executescript(
                """
                CREATE TABLE IF NOT EXISTS pairing_codes (
                    code_hash TEXT PRIMARY KEY,
                    expires_at REAL NOT NULL,
                    used INTEGER NOT NULL DEFAULT 0,
                    created_at REAL NOT NULL
                );

                CREATE TABLE IF NOT EXISTS paired_devices (
                    device_id TEXT PRIMARY KEY,
                    device_name TEXT NOT NULL,
                    device_platform TEXT NOT NULL,
                    token_hash TEXT NOT NULL UNIQUE,
                    paired_at REAL NOT NULL,
                    last_seen_at REAL,
                    revoked INTEGER NOT NULL DEFAULT 0
                );

                CREATE TABLE IF NOT EXISTS terminals (
                    terminal_id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    path TEXT NOT NULL UNIQUE,
                    platform TEXT NOT NULL DEFAULT 'windows',
                    version TEXT,
                    broker TEXT,
                    server TEXT,
                    account_login INTEGER,
                    account_type TEXT,
                    is_active INTEGER NOT NULL DEFAULT 0,
                    last_connected_at REAL
                );

                CREATE TABLE IF NOT EXISTS idempotency_keys (
                    key TEXT PRIMARY KEY,
                    action TEXT NOT NULL,
                    result_json TEXT NOT NULL,
                    created_at REAL NOT NULL
                );

                CREATE TABLE IF NOT EXISTS settings (
                    key TEXT PRIMARY KEY,
                    value_json TEXT NOT NULL,
                    updated_at REAL NOT NULL
                );

                CREATE TABLE IF NOT EXISTS audit_log (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    event_type TEXT NOT NULL,
                    actor TEXT,
                    detail TEXT,
                    created_at REAL NOT NULL
                );
                """
            )

    # --- Pairing codes ---
    def save_pairing_code(self, code: str, expires_at: float) -> None:
        now = time.time()
        with self._connect() as conn:
            conn.execute(
                "INSERT OR REPLACE INTO pairing_codes (code_hash, expires_at, used, created_at) VALUES (?, ?, 0, ?)",
                (hash_secret(code.strip().upper()), expires_at, now),
            )

    def consume_pairing_code(self, code: str) -> bool:
        code_hash = hash_secret(code.strip().upper())
        now = time.time()
        with self._connect() as conn:
            row = conn.execute(
                "SELECT expires_at, used FROM pairing_codes WHERE code_hash = ?",
                (code_hash,),
            ).fetchone()
            if not row:
                return False
            if row["used"] or row["expires_at"] < now:
                return False
            conn.execute("UPDATE pairing_codes SET used = 1 WHERE code_hash = ?", (code_hash,))
            return True

    # --- Paired devices ---
    def create_paired_device(self, device_name: str, device_platform: str, token: str) -> dict[str, Any]:
        device_id = str(uuid.uuid4())
        now = time.time()
        with self._connect() as conn:
            conn.execute(
                """
                INSERT INTO paired_devices (device_id, device_name, device_platform, token_hash, paired_at, last_seen_at, revoked)
                VALUES (?, ?, ?, ?, ?, ?, 0)
                """,
                (device_id, device_name, device_platform, hash_secret(token), now, now),
            )
        return {"device_id": device_id, "device_name": device_name, "paired_at": now}

    def verify_device_token(self, token: str) -> Optional[dict[str, Any]]:
        token_hash = hash_secret(token)
        now = time.time()
        with self._connect() as conn:
            row = conn.execute(
                "SELECT device_id, device_name, device_platform, paired_at, revoked FROM paired_devices WHERE token_hash = ?",
                (token_hash,),
            ).fetchone()
            if not row or row["revoked"]:
                return None
            conn.execute("UPDATE paired_devices SET last_seen_at = ? WHERE device_id = ?", (now, row["device_id"]))
            return dict(row)

    def list_devices(self) -> list[dict[str, Any]]:
        with self._connect() as conn:
            rows = conn.execute(
                "SELECT device_id, device_name, device_platform, paired_at, last_seen_at, revoked FROM paired_devices ORDER BY paired_at DESC"
            ).fetchall()
            return [dict(r) for r in rows]

    def rename_device(self, device_id: str, new_name: str) -> bool:
        with self._connect() as conn:
            cur = conn.execute(
                "UPDATE paired_devices SET device_name = ? WHERE device_id = ?",
                (new_name, device_id),
            )
            return cur.rowcount > 0

    def revoke_device(self, device_id: str) -> bool:
        with self._connect() as conn:
            cur = conn.execute(
                "UPDATE paired_devices SET revoked = 1 WHERE device_id = ?",
                (device_id,),
            )
            return cur.rowcount > 0

    # --- Terminals ---
    def upsert_terminal(
        self,
        name: str,
        path: str,
        platform: str = "windows",
        version: Optional[str] = None,
        broker: Optional[str] = None,
        server: Optional[str] = None,
        account_login: Optional[int] = None,
        account_type: Optional[AccountType] = None,
        last_connected_at: Optional[float] = None,
    ) -> TerminalInfo:
        with self._connect() as conn:
            existing = conn.execute("SELECT * FROM terminals WHERE path = ?", (path,)).fetchone()
            if existing:
                terminal_id = existing["terminal_id"]
                conn.execute(
                    """
                    UPDATE terminals
                    SET name = ?, platform = ?, version = COALESCE(?, version),
                        broker = COALESCE(?, broker), server = COALESCE(?, server),
                        account_login = COALESCE(?, account_login),
                        account_type = COALESCE(?, account_type),
                        last_connected_at = COALESCE(?, last_connected_at)
                    WHERE terminal_id = ?
                    """,
                    (
                        name,
                        platform,
                        version,
                        broker,
                        server,
                        account_login,
                        account_type.value if account_type else None,
                        last_connected_at,
                        terminal_id,
                    ),
                )
            else:
                terminal_id = str(uuid.uuid4())
                conn.execute(
                    """
                    INSERT INTO terminals (terminal_id, name, path, platform, version, broker, server, account_login, account_type, is_active, last_connected_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?)
                    """,
                    (
                        terminal_id,
                        name,
                        path,
                        platform,
                        version,
                        broker,
                        server,
                        account_login,
                        account_type.value if account_type else None,
                        last_connected_at,
                    ),
                )
            row = conn.execute("SELECT * FROM terminals WHERE terminal_id = ?", (terminal_id,)).fetchone()
            return self._row_to_terminal(row)

    def list_terminals(self) -> list[TerminalInfo]:
        with self._connect() as conn:
            rows = conn.execute("SELECT * FROM terminals ORDER BY is_active DESC, name ASC").fetchall()
            return [self._row_to_terminal(r) for r in rows]

    def get_terminal(self, terminal_id: str) -> Optional[TerminalInfo]:
        with self._connect() as conn:
            row = conn.execute("SELECT * FROM terminals WHERE terminal_id = ?", (terminal_id,)).fetchone()
            return self._row_to_terminal(row) if row else None

    def set_active_terminal(self, terminal_id: str) -> bool:
        with self._connect() as conn:
            exists = conn.execute("SELECT 1 FROM terminals WHERE terminal_id = ?", (terminal_id,)).fetchone()
            if not exists:
                return False
            conn.execute("UPDATE terminals SET is_active = 0")
            conn.execute("UPDATE terminals SET is_active = 1 WHERE terminal_id = ?", (terminal_id,))
            return True

    def rename_terminal(self, terminal_id: str, new_name: str) -> bool:
        with self._connect() as conn:
            cur = conn.execute("UPDATE terminals SET name = ? WHERE terminal_id = ?", (new_name, terminal_id))
            return cur.rowcount > 0

    def delete_terminal(self, terminal_id: str) -> bool:
        with self._connect() as conn:
            cur = conn.execute("DELETE FROM terminals WHERE terminal_id = ?", (terminal_id,))
            return cur.rowcount > 0

    @staticmethod
    def _row_to_terminal(row: sqlite3.Row) -> TerminalInfo:
        acct_type = AccountType(row["account_type"]) if row["account_type"] in ("demo", "live") else None
        return TerminalInfo(
            terminal_id=row["terminal_id"],
            name=row["name"],
            path=row["path"],
            platform=row["platform"],
            version=row["version"],
            broker=row["broker"],
            server=row["server"],
            account_login=row["account_login"],
            account_type=acct_type,
            is_running=False,
            is_active=bool(row["is_active"]),
            last_connected_at=row["last_connected_at"],
        )

    # --- Idempotency ---
    def get_idempotent_result(self, key: str) -> Optional[dict[str, Any]]:
        with self._connect() as conn:
            row = conn.execute("SELECT result_json FROM idempotency_keys WHERE key = ?", (key,)).fetchone()
            return json.loads(row["result_json"]) if row else None

    def save_idempotent_result(self, key: str, action: str, result: dict[str, Any]) -> None:
        with self._connect() as conn:
            conn.execute(
                "INSERT OR REPLACE INTO idempotency_keys (key, action, result_json, created_at) VALUES (?, ?, ?, ?)",
                (key, action, json.dumps(result), time.time()),
            )

    # --- Risk config ---
    def get_risk_config(self) -> RiskConfig:
        with self._connect() as conn:
            row = conn.execute("SELECT value_json FROM settings WHERE key = 'risk_config'").fetchone()
            if not row:
                return RiskConfig()
            return RiskConfig(**json.loads(row["value_json"]))

    def save_risk_config(self, config: RiskConfig) -> None:
        with self._connect() as conn:
            conn.execute(
                "INSERT OR REPLACE INTO settings (key, value_json, updated_at) VALUES ('risk_config', ?, ?)",
                (config.model_dump_json(), time.time()),
            )

    # --- Audit log ---
    def log_event(self, event_type: str, actor: Optional[str] = None, detail: Optional[str] = None) -> None:
        with self._connect() as conn:
            conn.execute(
                "INSERT INTO audit_log (event_type, actor, detail, created_at) VALUES (?, ?, ?, ?)",
                (event_type, actor, detail, time.time()),
            )

    def get_audit_log(self, limit: int = 100) -> list[dict[str, Any]]:
        with self._connect() as conn:
            rows = conn.execute(
                "SELECT id, event_type, actor, detail, created_at FROM audit_log ORDER BY id DESC LIMIT ?",
                (limit,),
            ).fetchall()
            return [dict(r) for r in rows]
