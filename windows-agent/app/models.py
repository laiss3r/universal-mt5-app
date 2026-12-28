"""Pydantic models for Universal MT5 API and internal state."""

from __future__ import annotations

from enum import Enum
from typing import Any, Optional
from pydantic import BaseModel, Field


class AccountType(str, Enum):
    DEMO = "demo"
    LIVE = "live"


class OrderSide(str, Enum):
    BUY = "BUY"
    SELL = "SELL"


class PendingOrderType(str, Enum):
    BUY_LIMIT = "BUY_LIMIT"
    SELL_LIMIT = "SELL_LIMIT"
    BUY_STOP = "BUY_STOP"
    SELL_STOP = "SELL_STOP"
    BUY_STOP_LIMIT = "BUY_STOP_LIMIT"
    SELL_STOP_LIMIT = "SELL_STOP_LIMIT"


class ExecutionStatus(str, Enum):
    PENDING = "pending"
    SUCCESS = "success"
    REJECTED = "rejected"
    UNKNOWN = "unknown"


class ConnectionState(BaseModel):
    android_to_companion: bool = True
    companion_to_terminal: bool = False
    terminal_to_broker: bool = False
    mt5_package_available: bool = False
    active_terminal_path: Optional[str] = None
    active_account: Optional[int] = None
    active_server: Optional[str] = None
    status_code: str = "DISCONNECTED"
    detail: str = "No MT5 terminal connected."


class PairingCodeResponse(BaseModel):
    pairing_code: str
    expires_at: float
    expires_in_seconds: int


class PairDeviceRequest(BaseModel):
    pairing_code: str = Field(..., min_length=6, max_length=16)
    device_name: str = Field(..., min_length=1, max_length=80)
    device_platform: str = Field(default="android", max_length=32)


class PairDeviceResponse(BaseModel):
    device_id: str
    device_name: str
    device_token: str
    paired_at: float


class RenameDeviceRequest(BaseModel):
    device_name: str = Field(..., min_length=1, max_length=80)


class TerminalInfo(BaseModel):
    terminal_id: str
    name: str
    path: str
    platform: str = "windows"
    version: Optional[str] = None
    broker: Optional[str] = None
    server: Optional[str] = None
    account_login: Optional[int] = None
    account_type: Optional[AccountType] = None
    is_running: bool = False
    is_active: bool = False
    last_connected_at: Optional[float] = None


class RegisterTerminalRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=80)
    path: str = Field(..., min_length=1, max_length=500)
    platform: str = Field(default="windows", max_length=32)


class RenameTerminalRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=80)


class ConnectAccountRequest(BaseModel):
    terminal_path: Optional[str] = None
    broker: str = Field(..., min_length=1, max_length=120)
    server: str = Field(..., min_length=1, max_length=120)
    login: int = Field(..., gt=0)
    password: str = Field(..., min_length=1, max_length=256)
    account_type: AccountType = AccountType.DEMO
    save_credentials: bool = True


class ParseCredentialsRequest(BaseModel):
    raw_text: str = Field(..., min_length=1, max_length=4000)


class ParsedCredentialsResponse(BaseModel):
    broker: Optional[str] = None
    server: Optional[str] = None
    login: Optional[int] = None
    password_present: bool = False
    password: Optional[str] = None
    account_type: Optional[AccountType] = None
    warnings: list[str] = Field(default_factory=list)


class MarketOrderRequest(BaseModel):
    idempotency_key: str = Field(..., min_length=8, max_length=128)
    symbol: str = Field(..., min_length=1, max_length=32)
    side: OrderSide
    volume: float = Field(..., gt=0)
    sl: Optional[float] = Field(default=None, ge=0)
    tp: Optional[float] = Field(default=None, ge=0)
    deviation: int = Field(default=20, ge=0, le=500)
    comment: str = Field(default="UniversalMT5", max_length=64)
    confirm_live_trade: bool = False


class PendingOrderRequest(BaseModel):
    idempotency_key: str = Field(..., min_length=8, max_length=128)
    symbol: str = Field(..., min_length=1, max_length=32)
    order_type: PendingOrderType
    volume: float = Field(..., gt=0)
    price: float = Field(..., gt=0)
    sl: Optional[float] = Field(default=None, ge=0)
    tp: Optional[float] = Field(default=None, ge=0)
    deviation: int = Field(default=20, ge=0, le=500)
    comment: str = Field(default="UniversalMT5", max_length=64)
    confirm_live_trade: bool = False


class ModifyPositionRequest(BaseModel):
    idempotency_key: str = Field(..., min_length=8, max_length=128)
    ticket: int = Field(..., gt=0)
    sl: Optional[float] = Field(default=None, ge=0)
    tp: Optional[float] = Field(default=None, ge=0)
    confirm_live_trade: bool = False


class ClosePositionRequest(BaseModel):
    idempotency_key: str = Field(..., min_length=8, max_length=128)
    ticket: int = Field(..., gt=0)
    volume: Optional[float] = Field(default=None, gt=0)
    deviation: int = Field(default=20, ge=0, le=500)
    confirm_live_trade: bool = False


class ExecutionResult(BaseModel):
    status: ExecutionStatus
    order_ticket: Optional[int] = None
    deal_ticket: Optional[int] = None
    retcode: Optional[int] = None
    message: str
    idempotency_key: Optional[str] = None
    raw: dict[str, Any] = Field(default_factory=dict)


class RiskConfig(BaseModel):
    automated_trading_enabled: bool = True
    emergency_stop_active: bool = False
    max_open_positions: int = Field(default=20, ge=0, le=500)
    max_lot_size: float = Field(default=10.0, gt=0, le=1000.0)
    max_daily_loss: float = Field(default=0.0, ge=0.0)
    max_drawdown_pct: float = Field(default=0.0, ge=0.0, le=100.0)
    allowed_symbols: list[str] = Field(default_factory=list)
    blocked_symbols: list[str] = Field(default_factory=list)
