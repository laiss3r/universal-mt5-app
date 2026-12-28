"""Real MetaTrader 5 Python integration client.

Uses the official `MetaTrader5` package on Windows.
When `MetaTrader5` is unavailable (e.g., Linux/macOS or not installed) or no terminal
is connected, every operation honestly reports the real disconnected/unavailable state.
NO fake balances, NO fake prices, NO fake order confirmations.
"""

from __future__ import annotations

import logging
import time
from typing import Any, Optional

from app.models import (
    ClosePositionRequest,
    ConnectionState,
    ExecutionResult,
    ExecutionStatus,
    MarketOrderRequest,
    ModifyPositionRequest,
    OrderSide,
    PendingOrderRequest,
    PendingOrderType,
)

logger = logging.getLogger(__name__)

try:
    import MetaTrader5 as mt5  # type: ignore
    MT5_AVAILABLE = True
except Exception:
    mt5 = None
    MT5_AVAILABLE = False

TIMEFRAME_MAP = {
    "M1": "TIMEFRAME_M1",
    "M5": "TIMEFRAME_M5",
    "M15": "TIMEFRAME_M15",
    "M30": "TIMEFRAME_M30",
    "H1": "TIMEFRAME_H1",
    "H4": "TIMEFRAME_H4",
    "D1": "TIMEFRAME_D1",
    "W1": "TIMEFRAME_W1",
    "MN1": "TIMEFRAME_MN1",
}


class MT5Client:
    def __init__(self) -> None:
        self._terminal_connected: bool = False
        self._broker_connected: bool = False
        self._active_terminal_path: Optional[str] = None
        self._active_account: Optional[int] = None
        self._active_server: Optional[str] = None
        self._last_error: Optional[str] = None

    @property
    def is_package_available(self) -> bool:
        return MT5_AVAILABLE

    def get_connection_state(self) -> ConnectionState:
        if not MT5_AVAILABLE:
            return ConnectionState(
                android_to_companion=True,
                companion_to_terminal=False,
                terminal_to_broker=False,
                mt5_package_available=False,
                status_code="MT5_PACKAGE_UNAVAILABLE",
                detail="Official MetaTrader5 Python package is only supported on Windows.",
            )

        if not self._terminal_connected:
            return ConnectionState(
                android_to_companion=True,
                companion_to_terminal=False,
                terminal_to_broker=False,
                mt5_package_available=True,
                status_code="TERMINAL_DISCONNECTED",
                detail=self._last_error or "No MT5 terminal is currently connected.",
            )

        term_info = mt5.terminal_info()
        acct_info = mt5.account_info()
        broker_ok = bool(term_info and term_info.connected and acct_info)
        self._broker_connected = broker_ok

        if not broker_ok:
            return ConnectionState(
                android_to_companion=True,
                companion_to_terminal=True,
                terminal_to_broker=False,
                mt5_package_available=True,
                active_terminal_path=self._active_terminal_path,
                active_account=self._active_account,
                active_server=self._active_server,
                status_code="BROKER_CONNECTION_LOST",
                detail="MT5 terminal is running, but connection to the broker server is lost.",
            )

        return ConnectionState(
            android_to_companion=True,
            companion_to_terminal=True,
            terminal_to_broker=True,
            mt5_package_available=True,
            active_terminal_path=self._active_terminal_path,
            active_account=acct_info.login,
            active_server=acct_info.server,
            status_code="CONNECTED",
            detail="Connected to MT5 terminal and broker server.",
        )

    def connect(
        self,
        terminal_path: Optional[str],
        login: int,
        password: str,
        server: str,
    ) -> ConnectionState:
        if not MT5_AVAILABLE:
            self._last_error = "MetaTrader5 package is unavailable on this platform."
            return self.get_connection_state()

        init_kwargs: dict[str, Any] = {
            "login": login,
            "password": password,
            "server": server,
        }
        if terminal_path:
            init_kwargs["path"] = terminal_path

        initialized = mt5.initialize(**init_kwargs)
        if not initialized:
            err = mt5.last_error()
            self._terminal_connected = False
            self._broker_connected = False
            self._last_error = f"MT5 initialize failed: {err}"
            return ConnectionState(
                android_to_companion=True,
                companion_to_terminal=False,
                terminal_to_broker=False,
                mt5_package_available=True,
                active_terminal_path=terminal_path,
                status_code="TERMINAL_INIT_FAILED",
                detail=self._last_error,
            )

        self._terminal_connected = True
        self._active_terminal_path = terminal_path
        self._active_account = login
        self._active_server = server

        authorized = mt5.login(login=login, password=password, server=server)
        if not authorized:
            err = mt5.last_error()
            self._broker_connected = False
            self._last_error = f"MT5 login failed: {err}"
            return ConnectionState(
                android_to_companion=True,
                companion_to_terminal=True,
                terminal_to_broker=False,
                mt5_package_available=True,
                active_terminal_path=terminal_path,
                active_account=login,
                active_server=server,
                status_code="LOGIN_FAILED",
                detail=self._last_error,
            )

        self._last_error = None
        return self.get_connection_state()

    def disconnect(self) -> None:
        if MT5_AVAILABLE and self._terminal_connected:
            mt5.shutdown()
        self._terminal_connected = False
        self._broker_connected = False
        self._active_terminal_path = None
        self._active_account = None
        self._active_server = None

    def get_account_info(self) -> Optional[dict[str, Any]]:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return None
        info = mt5.account_info()
        if not info:
            return None
        return info._asdict()

    def get_positions(self) -> list[dict[str, Any]]:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return []
        positions = mt5.positions_get()
        if not positions:
            return []
        return [p._asdict() for p in positions]

    def get_orders(self) -> list[dict[str, Any]]:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return []
        orders = mt5.orders_get()
        if not orders:
            return []
        return [o._asdict() for o in orders]

    def get_history_deals(self, date_from: float, date_to: float) -> list[dict[str, Any]]:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return []
        deals = mt5.history_deals_get(int(date_from), int(date_to))
        if not deals:
            return []
        return [d._asdict() for d in deals]

    def get_symbols(self, search: Optional[str] = None) -> list[dict[str, Any]]:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return []
        symbols = mt5.symbols_get()
        if not symbols:
            return []
        results = []
        q = search.lower() if search else None
        for s in symbols:
            if q and q not in s.name.lower():
                continue
            results.append(
                {
                    "symbol": s.name,
                    "bid": s.bid,
                    "ask": s.ask,
                    "spread": s.spread,
                    "digits": s.digits,
                    "visible": s.visible,
                    "trade_mode": s.trade_mode,
                    "time": int(time.time()),
                }
            )
        return results

    def get_rates(self, symbol: str, timeframe: str, count: int = 200) -> list[dict[str, Any]]:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return []
        tf_attr = TIMEFRAME_MAP.get(timeframe.upper())
        if not tf_attr or not hasattr(mt5, tf_attr):
            raise ValueError(f"Unsupported timeframe: {timeframe}")
        tf = getattr(mt5, tf_attr)
        rates = mt5.copy_rates_from_pos(symbol, tf, 0, count)
        if rates is None:
            return []
        return [
            {
                "time": int(r["time"]),
                "open": float(r["open"]),
                "high": float(r["high"]),
                "low": float(r["low"]),
                "close": float(r["close"]),
                "tick_volume": int(r["tick_volume"]),
                "spread": int(r["spread"]),
                "real_volume": int(r["real_volume"]),
            }
            for r in rates
        ]

    def send_market_order(self, req: MarketOrderRequest) -> ExecutionResult:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return ExecutionResult(
                status=ExecutionStatus.REJECTED,
                message="MT5 terminal is not connected.",
                idempotency_key=req.idempotency_key,
            )

        tick = mt5.symbol_info_tick(req.symbol)
        if tick is None:
            return ExecutionResult(
                status=ExecutionStatus.REJECTED,
                message=f"No tick data available for symbol {req.symbol}.",
                idempotency_key=req.idempotency_key,
            )

        order_type = mt5.ORDER_TYPE_BUY if req.side == OrderSide.BUY else mt5.ORDER_TYPE_SELL
        price = tick.ask if req.side == OrderSide.BUY else tick.bid
        request = {
            "action": mt5.TRADE_ACTION_DEAL,
            "symbol": req.symbol,
            "volume": req.volume,
            "type": order_type,
            "price": price,
            "deviation": req.deviation,
            "comment": req.comment,
            "type_time": mt5.ORDER_TIME_GTC,
            "type_filling": mt5.ORDER_FILLING_IOC,
        }
        if req.sl is not None:
            request["sl"] = req.sl
        if req.tp is not None:
            request["tp"] = req.tp

        res = mt5.order_send(request)
        if res is None:
            return ExecutionResult(
                status=ExecutionStatus.UNKNOWN,
                message=f"Order execution status unknown: {mt5.last_error()}",
                idempotency_key=req.idempotency_key,
            )

        ok = res.retcode == mt5.TRADE_RETCODE_DONE
        return ExecutionResult(
            status=ExecutionStatus.SUCCESS if ok else ExecutionStatus.REJECTED,
            order_ticket=res.order,
            deal_ticket=res.deal,
            retcode=res.retcode,
            message=res.comment or ("Executed" if ok else "Rejected"),
            idempotency_key=req.idempotency_key,
            raw=res._asdict(),
        )

    def send_pending_order(self, req: PendingOrderRequest) -> ExecutionResult:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return ExecutionResult(
                status=ExecutionStatus.REJECTED,
                message="MT5 terminal is not connected.",
                idempotency_key=req.idempotency_key,
            )

        type_map = {
            PendingOrderType.BUY_LIMIT: mt5.ORDER_TYPE_BUY_LIMIT,
            PendingOrderType.SELL_LIMIT: mt5.ORDER_TYPE_SELL_LIMIT,
            PendingOrderType.BUY_STOP: mt5.ORDER_TYPE_BUY_STOP,
            PendingOrderType.SELL_STOP: mt5.ORDER_TYPE_SELL_STOP,
            PendingOrderType.BUY_STOP_LIMIT: mt5.ORDER_TYPE_BUY_STOP_LIMIT,
            PendingOrderType.SELL_STOP_LIMIT: mt5.ORDER_TYPE_SELL_STOP_LIMIT,
        }
        request = {
            "action": mt5.TRADE_ACTION_PENDING,
            "symbol": req.symbol,
            "volume": req.volume,
            "type": type_map[req.order_type],
            "price": req.price,
            "deviation": req.deviation,
            "comment": req.comment,
            "type_time": mt5.ORDER_TIME_GTC,
        }
        if req.sl is not None:
            request["sl"] = req.sl
        if req.tp is not None:
            request["tp"] = req.tp

        res = mt5.order_send(request)
        if res is None:
            return ExecutionResult(
                status=ExecutionStatus.UNKNOWN,
                message=f"Pending order status unknown: {mt5.last_error()}",
                idempotency_key=req.idempotency_key,
            )
        ok = res.retcode == mt5.TRADE_RETCODE_DONE
        return ExecutionResult(
            status=ExecutionStatus.SUCCESS if ok else ExecutionStatus.REJECTED,
            order_ticket=res.order,
            retcode=res.retcode,
            message=res.comment or ("Placed" if ok else "Rejected"),
            idempotency_key=req.idempotency_key,
            raw=res._asdict(),
        )

    def modify_position(self, req: ModifyPositionRequest) -> ExecutionResult:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return ExecutionResult(
                status=ExecutionStatus.REJECTED,
                message="MT5 terminal is not connected.",
                idempotency_key=req.idempotency_key,
            )
        positions = mt5.positions_get(ticket=req.ticket)
        if not positions:
            return ExecutionResult(
                status=ExecutionStatus.REJECTED,
                message=f"Position {req.ticket} not found.",
                idempotency_key=req.idempotency_key,
            )
        pos = positions[0]
        request = {
            "action": mt5.TRADE_ACTION_SLTP,
            "position": req.ticket,
            "symbol": pos.symbol,
            "sl": req.sl if req.sl is not None else pos.sl,
            "tp": req.tp if req.tp is not None else pos.tp,
        }
        res = mt5.order_send(request)
        if res is None:
            return ExecutionResult(
                status=ExecutionStatus.UNKNOWN,
                message=f"Modify status unknown: {mt5.last_error()}",
                idempotency_key=req.idempotency_key,
            )
        ok = res.retcode == mt5.TRADE_RETCODE_DONE
        return ExecutionResult(
            status=ExecutionStatus.SUCCESS if ok else ExecutionStatus.REJECTED,
            order_ticket=res.order,
            retcode=res.retcode,
            message=res.comment or ("Modified" if ok else "Rejected"),
            idempotency_key=req.idempotency_key,
            raw=res._asdict(),
        )

    def close_position(self, req: ClosePositionRequest) -> ExecutionResult:
        if not MT5_AVAILABLE or not self._terminal_connected:
            return ExecutionResult(
                status=ExecutionStatus.REJECTED,
                message="MT5 terminal is not connected.",
                idempotency_key=req.idempotency_key,
            )
        positions = mt5.positions_get(ticket=req.ticket)
        if not positions:
            return ExecutionResult(
                status=ExecutionStatus.REJECTED,
                message=f"Position {req.ticket} not found.",
                idempotency_key=req.idempotency_key,
            )
        pos = positions[0]
        tick = mt5.symbol_info_tick(pos.symbol)
        if tick is None:
            return ExecutionResult(
                status=ExecutionStatus.REJECTED,
                message=f"No tick data available for symbol {pos.symbol}.",
                idempotency_key=req.idempotency_key,
            )
        is_buy = pos.type == mt5.POSITION_TYPE_BUY
        close_type = mt5.ORDER_TYPE_SELL if is_buy else mt5.ORDER_TYPE_BUY
        close_price = tick.bid if is_buy else tick.ask
        close_volume = req.volume if req.volume is not None else pos.volume
        request = {
            "action": mt5.TRADE_ACTION_DEAL,
            "symbol": pos.symbol,
            "volume": close_volume,
            "type": close_type,
            "position": req.ticket,
            "price": close_price,
            "deviation": req.deviation,
            "comment": "UniversalMT5 Close",
            "type_time": mt5.ORDER_TIME_GTC,
            "type_filling": mt5.ORDER_FILLING_IOC,
        }
        res = mt5.order_send(request)
        if res is None:
            return ExecutionResult(
                status=ExecutionStatus.UNKNOWN,
                message=f"Close status unknown: {mt5.last_error()}",
                idempotency_key=req.idempotency_key,
            )
        ok = res.retcode == mt5.TRADE_RETCODE_DONE
        return ExecutionResult(
            status=ExecutionStatus.SUCCESS if ok else ExecutionStatus.REJECTED,
            order_ticket=res.order,
            deal_ticket=res.deal,
            retcode=res.retcode,
            message=res.comment or ("Closed" if ok else "Rejected"),
            idempotency_key=req.idempotency_key,
            raw=res._asdict(),
        )
