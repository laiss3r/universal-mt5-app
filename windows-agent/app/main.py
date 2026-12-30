"""FastAPI application for the Universal MT5 Windows Companion Agent."""

from __future__ import annotations

import asyncio
import contextlib
import json
import time
from contextlib import asynccontextmanager
from typing import Any, Optional

from fastapi import Depends, FastAPI, Header, HTTPException, Query, Request, WebSocket, WebSocketDisconnect
from fastapi.middleware.cors import CORSMiddleware

from app.config import (
    ALLOWED_ORIGINS,
    APP_NAME,
    APP_VERSION,
    DB_PATH,
    PAIRING_CODE_TTL_SECONDS,
    WS_BROADCAST_INTERVAL_SECONDS,
)
from app.models import (
    ClosePositionRequest,
    ConnectAccountRequest,
    ConnectionState,
    ExecutionResult,
    MarketOrderRequest,
    ModifyPositionRequest,
    PairDeviceRequest,
    PairDeviceResponse,
    PairingCodeResponse,
    ParseCredentialsRequest,
    ParsedCredentialsResponse,
    PendingOrderRequest,
    RegisterTerminalRequest,
    RenameDeviceRequest,
    RenameTerminalRequest,
    RiskConfig,
    TerminalInfo,
)
from app.parser import parse_credentials
from app.risk import RiskViolation, validate_order_against_risk
from app.snapshot import account_is_live, build_snapshot, normalise_account
from mt5.client import MT5Client
from mt5.discovery import discover_mt5_terminals
from networking.ws_manager import ConnectionManager
from security.auth import RateLimiter, generate_device_token, generate_pairing_code
from security.credentials import delete_broker_password, save_broker_password
from storage.database import AgentDatabase


def create_app(db_path=DB_PATH, mt5_client: Optional[MT5Client] = None) -> FastAPI:
    db = AgentDatabase(db_path)
    mt5 = mt5_client or MT5Client()
    ws_manager = ConnectionManager()
    rate_limiter = RateLimiter()

    def _snapshot() -> dict[str, Any]:
        return build_snapshot(
            connection=mt5.get_connection_state().model_dump(),
            account=mt5.get_account_info(),
            positions=mt5.get_positions(),
            orders=mt5.get_orders(),
            risk=db.get_risk_config().model_dump(),
        )

    loop_holder: dict[str, Any] = {}

    def schedule_broadcast() -> None:
        """Fire-and-forget snapshot push from sync (threadpool) endpoints."""
        loop = loop_holder.get("loop")
        if loop is None or ws_manager.connected_count == 0:
            return

        async def _push() -> None:
            with contextlib.suppress(Exception):
                await ws_manager.broadcast(_snapshot())

        with contextlib.suppress(RuntimeError):
            asyncio.run_coroutine_threadsafe(_push(), loop)

    async def _broadcast_loop() -> None:
        """Push live state to every paired device while at least one is listening."""
        while True:
            await asyncio.sleep(WS_BROADCAST_INTERVAL_SECONDS)
            if ws_manager.connected_count == 0:
                continue
            try:
                await ws_manager.broadcast(_snapshot())
            except Exception:  # pragma: no cover - defensive: never kill the loop
                continue

    @asynccontextmanager
    async def lifespan(_: FastAPI):
        loop_holder["loop"] = asyncio.get_running_loop()
        task = asyncio.create_task(_broadcast_loop())
        try:
            yield
        finally:
            loop_holder.pop("loop", None)
            task.cancel()
            with contextlib.suppress(asyncio.CancelledError):
                await task

    app = FastAPI(title=APP_NAME, version=APP_VERSION, lifespan=lifespan)

    if ALLOWED_ORIGINS:
        app.add_middleware(
            CORSMiddleware,
            allow_origins=ALLOWED_ORIGINS,
            allow_credentials=True,
            allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE"],
            allow_headers=["Authorization", "Content-Type"],
        )

    app.state.db = db
    app.state.mt5 = mt5
    app.state.ws_manager = ws_manager
    app.state.snapshot = _snapshot

    @app.middleware("http")
    async def rate_limit_middleware(request: Request, call_next):
        client_host = request.client.host if request.client else "unknown"
        if not rate_limiter.allow(client_host):
            raise HTTPException(status_code=429, detail="Rate limit exceeded.")
        return await call_next(request)

    def require_device(authorization: Optional[str] = Header(default=None)) -> dict[str, Any]:
        if not authorization or not authorization.startswith("Bearer "):
            raise HTTPException(status_code=401, detail="Missing or invalid Authorization header.")
        token = authorization.removeprefix("Bearer ").strip()
        device = db.verify_device_token(token)
        if not device:
            raise HTTPException(status_code=401, detail="Invalid or revoked device token.")
        return device

    def require_live_confirmation(confirm_live_trade: bool) -> None:
        """Refuse unconfirmed real-money orders; demo/unknown-disconnected orders pass through."""
        account = mt5.get_account_info()
        if account_is_live(account) and not confirm_live_trade:
            raise HTTPException(
                status_code=400,
                detail="Live trade confirmation required: resend with confirm_live_trade=true.",
            )

    # --- Public Health & Pairing ---
    @app.get("/api/v1/health")
    def health() -> dict[str, Any]:
        state = mt5.get_connection_state()
        return {
            "app": APP_NAME,
            "version": APP_VERSION,
            "status": "ok",
            "timestamp": time.time(),
            "connection": state.model_dump(),
        }

    @app.post("/api/v1/pairing/code", response_model=PairingCodeResponse)
    def create_pairing_code(request: Request) -> PairingCodeResponse:
        # Restrict generating pairing codes to loopback by default (local Windows companion UI).
        client_host = request.client.host if request.client else ""
        if client_host not in ("127.0.0.1", "::1", "testclient"):
            raise HTTPException(
                status_code=403,
                detail="Pairing codes can only be generated locally on the Windows companion.",
            )
        code, expires_at = generate_pairing_code()
        db.save_pairing_code(code, expires_at)
        db.log_event("PAIRING_CODE_CREATED", actor="local", detail="One-time pairing code generated.")
        return PairingCodeResponse(
            pairing_code=code,
            expires_at=expires_at,
            expires_in_seconds=PAIRING_CODE_TTL_SECONDS,
        )

    @app.post("/api/v1/pairing/pair", response_model=PairDeviceResponse)
    def pair_device(req: PairDeviceRequest) -> PairDeviceResponse:
        if not db.consume_pairing_code(req.pairing_code):
            db.log_event("PAIRING_FAILED", actor=req.device_name, detail="Invalid or expired pairing code.")
            raise HTTPException(status_code=401, detail="Invalid or expired pairing code.")
        token = generate_device_token()
        created = db.create_paired_device(req.device_name, req.device_platform, token)
        db.log_event("DEVICE_PAIRED", actor=created["device_id"], detail=f"Paired {req.device_name}")
        return PairDeviceResponse(
            device_id=created["device_id"],
            device_name=created["device_name"],
            device_token=token,
            paired_at=created["paired_at"],
        )

    # --- Device Management ---
    @app.get("/api/v1/devices")
    def list_devices(_: dict = Depends(require_device)) -> list[dict[str, Any]]:
        return db.list_devices()

    @app.patch("/api/v1/devices/{device_id}")
    def rename_device(device_id: str, req: RenameDeviceRequest, device: dict = Depends(require_device)):
        if not db.rename_device(device_id, req.device_name):
            raise HTTPException(status_code=404, detail="Device not found.")
        db.log_event("DEVICE_RENAMED", actor=device["device_id"], detail=f"Renamed {device_id}")
        return {"ok": True}

    @app.delete("/api/v1/devices/{device_id}")
    def revoke_device(device_id: str, device: dict = Depends(require_device)):
        if not db.revoke_device(device_id):
            raise HTTPException(status_code=404, detail="Device not found.")
        db.log_event("DEVICE_REVOKED", actor=device["device_id"], detail=f"Revoked {device_id}")
        return {"ok": True}

    # --- Quick Paste Credential Parser ---
    @app.post("/api/v1/credentials/parse", response_model=ParsedCredentialsResponse)
    def parse_credentials_endpoint(
        req: ParseCredentialsRequest, _: dict = Depends(require_device)
    ) -> ParsedCredentialsResponse:
        return parse_credentials(req.raw_text)

    # --- Terminal Management ---
    @app.get("/api/v1/terminals/discover")
    def discover_terminals(_: dict = Depends(require_device)) -> list[dict[str, Any]]:
        return discover_mt5_terminals()

    @app.get("/api/v1/terminals", response_model=list[TerminalInfo])
    def list_terminals(_: dict = Depends(require_device)) -> list[TerminalInfo]:
        return db.list_terminals()

    @app.post("/api/v1/terminals", response_model=TerminalInfo)
    def register_terminal(req: RegisterTerminalRequest, device: dict = Depends(require_device)) -> TerminalInfo:
        info = db.upsert_terminal(name=req.name, path=req.path, platform=req.platform)
        db.log_event("TERMINAL_REGISTERED", actor=device["device_id"], detail=info.name)
        return info

    @app.patch("/api/v1/terminals/{terminal_id}")
    def rename_terminal(terminal_id: str, req: RenameTerminalRequest, _: dict = Depends(require_device)):
        if not db.rename_terminal(terminal_id, req.name):
            raise HTTPException(status_code=404, detail="Terminal not found.")
        return {"ok": True}

    @app.post("/api/v1/terminals/{terminal_id}/activate")
    def activate_terminal(terminal_id: str, _: dict = Depends(require_device)):
        if not db.set_active_terminal(terminal_id):
            raise HTTPException(status_code=404, detail="Terminal not found.")
        return {"ok": True}

    @app.delete("/api/v1/terminals/{terminal_id}")
    def delete_terminal(terminal_id: str, _: dict = Depends(require_device)):
        if not db.delete_terminal(terminal_id):
            raise HTTPException(status_code=404, detail="Terminal not found.")
        return {"ok": True}

    # --- Connection & Account ---
    @app.get("/api/v1/connection/status", response_model=ConnectionState)
    def connection_status(_: dict = Depends(require_device)) -> ConnectionState:
        return mt5.get_connection_state()

    @app.post("/api/v1/account/connect", response_model=ConnectionState)
    def connect_account(req: ConnectAccountRequest, device: dict = Depends(require_device)) -> ConnectionState:
        state = mt5.connect(
            terminal_path=req.terminal_path,
            login=req.login,
            password=req.password,
            server=req.server,
        )
        if req.save_credentials and state.terminal_to_broker:
            save_broker_password(req.server, req.login, req.password)
        if req.terminal_path:
            term = db.upsert_terminal(
                name=f"{req.broker} ({req.login})",
                path=req.terminal_path,
                broker=req.broker,
                server=req.server,
                account_login=req.login,
                account_type=req.account_type,
                last_connected_at=time.time() if state.terminal_to_broker else None,
            )
            if state.terminal_to_broker:
                db.set_active_terminal(term.terminal_id)
        db.log_event(
            "ACCOUNT_CONNECT_ATTEMPT",
            actor=device["device_id"],
            detail=f"server={req.server}, login={req.login}, status={state.status_code}",
        )
        return state

    @app.post("/api/v1/account/disconnect")
    def disconnect_account(device: dict = Depends(require_device)):
        mt5.disconnect()
        db.log_event("ACCOUNT_DISCONNECTED", actor=device["device_id"], detail="Manual disconnect.")
        return {"ok": True, "connection": mt5.get_connection_state().model_dump()}

    @app.delete("/api/v1/account/credentials")
    def delete_saved_credentials(server: str, login: int, device: dict = Depends(require_device)):
        removed = delete_broker_password(server, login)
        db.log_event("CREDENTIAL_REMOVED", actor=device["device_id"], detail=f"server={server}, login={login}")
        return {"removed": removed}

    @app.get("/api/v1/account/summary")
    def account_summary(_: dict = Depends(require_device)) -> dict[str, Any]:
        state = mt5.get_connection_state()
        info = mt5.get_account_info()
        return {
            "connection": state.model_dump(),
            "account": normalise_account(info),
            "open_positions_count": len(mt5.get_positions()) if info else 0,
            "pending_orders_count": len(mt5.get_orders()) if info else 0,
        }

    @app.get("/api/v1/snapshot")
    def snapshot(_: dict = Depends(require_device)) -> dict[str, Any]:
        """Same payload the WebSocket pushes, for cold starts and pull-to-refresh."""
        return _snapshot()

    # --- Market Data & Charts ---
    @app.get("/api/v1/market/symbols")
    def market_symbols(
        search: Optional[str] = Query(default=None, max_length=32),
        _: dict = Depends(require_device),
    ) -> list[dict[str, Any]]:
        return mt5.get_symbols(search=search)

    @app.get("/api/v1/market/rates")
    def market_rates(
        symbol: str = Query(..., min_length=1, max_length=32),
        timeframe: str = Query(default="H1", max_length=5),
        count: int = Query(default=200, ge=10, le=2000),
        _: dict = Depends(require_device),
    ) -> list[dict[str, Any]]:
        try:
            return mt5.get_rates(symbol=symbol, timeframe=timeframe, count=count)
        except ValueError as exc:
            raise HTTPException(status_code=400, detail=str(exc))

    # --- Positions, Orders & History ---
    @app.get("/api/v1/positions")
    def list_positions(_: dict = Depends(require_device)) -> list[dict[str, Any]]:
        return mt5.get_positions()

    @app.get("/api/v1/orders")
    def list_orders(_: dict = Depends(require_device)) -> list[dict[str, Any]]:
        return mt5.get_orders()

    @app.get("/api/v1/history/deals")
    def list_history_deals(
        days: int = Query(default=30, ge=1, le=3650),
        _: dict = Depends(require_device),
    ) -> list[dict[str, Any]]:
        now = time.time()
        return mt5.get_history_deals(now - days * 86400, now)

    # --- Trading Execution (with idempotency, live confirmation & risk checks) ---
    @app.post("/api/v1/trade/market", response_model=ExecutionResult)
    def place_market_order(req: MarketOrderRequest, device: dict = Depends(require_device)) -> ExecutionResult:
        cached = db.get_idempotent_result(req.idempotency_key)
        if cached:
            return ExecutionResult(**cached)

        require_live_confirmation(req.confirm_live_trade)

        acct = mt5.get_account_info()
        risk_cfg = db.get_risk_config()
        try:
            validate_order_against_risk(
                config=risk_cfg,
                symbol=req.symbol,
                volume=req.volume,
                open_positions_count=len(mt5.get_positions()),
                balance=acct.get("balance") if acct else None,
                equity=acct.get("equity") if acct else None,
            )
        except RiskViolation as exc:
            raise HTTPException(status_code=400, detail=str(exc))

        result = mt5.send_market_order(req)
        db.save_idempotent_result(req.idempotency_key, "market_order", result.model_dump())
        db.log_event(
            "MARKET_ORDER",
            actor=device["device_id"],
            detail=f"{req.side.value} {req.volume} {req.symbol} status={result.status.value}",
        )
        schedule_broadcast()
        return result

    @app.post("/api/v1/trade/pending", response_model=ExecutionResult)
    def place_pending_order(req: PendingOrderRequest, device: dict = Depends(require_device)) -> ExecutionResult:
        cached = db.get_idempotent_result(req.idempotency_key)
        if cached:
            return ExecutionResult(**cached)

        require_live_confirmation(req.confirm_live_trade)

        risk_cfg = db.get_risk_config()
        try:
            validate_order_against_risk(
                config=risk_cfg,
                symbol=req.symbol,
                volume=req.volume,
                open_positions_count=len(mt5.get_positions()),
            )
        except RiskViolation as exc:
            raise HTTPException(status_code=400, detail=str(exc))

        result = mt5.send_pending_order(req)
        db.save_idempotent_result(req.idempotency_key, "pending_order", result.model_dump())
        db.log_event(
            "PENDING_ORDER",
            actor=device["device_id"],
            detail=f"{req.order_type.value} {req.volume} {req.symbol} status={result.status.value}",
        )
        return result

    @app.post("/api/v1/positions/modify", response_model=ExecutionResult)
    def modify_position(req: ModifyPositionRequest, device: dict = Depends(require_device)) -> ExecutionResult:
        cached = db.get_idempotent_result(req.idempotency_key)
        if cached:
            return ExecutionResult(**cached)
        require_live_confirmation(req.confirm_live_trade)
        result = mt5.modify_position(req)
        db.save_idempotent_result(req.idempotency_key, "modify_position", result.model_dump())
        db.log_event("MODIFY_POSITION", actor=device["device_id"], detail=f"ticket={req.ticket} status={result.status.value}")
        return result

    @app.post("/api/v1/positions/close", response_model=ExecutionResult)
    def close_position(req: ClosePositionRequest, device: dict = Depends(require_device)) -> ExecutionResult:
        cached = db.get_idempotent_result(req.idempotency_key)
        if cached:
            return ExecutionResult(**cached)
        require_live_confirmation(req.confirm_live_trade)
        result = mt5.close_position(req)
        db.save_idempotent_result(req.idempotency_key, "close_position", result.model_dump())
        db.log_event("CLOSE_POSITION", actor=device["device_id"], detail=f"ticket={req.ticket} status={result.status.value}")
        schedule_broadcast()
        return result

    # --- Risk Management ---
    @app.get("/api/v1/risk", response_model=RiskConfig)
    def get_risk(_: dict = Depends(require_device)) -> RiskConfig:
        return db.get_risk_config()

    @app.put("/api/v1/risk", response_model=RiskConfig)
    def update_risk(cfg: RiskConfig, device: dict = Depends(require_device)) -> RiskConfig:
        db.save_risk_config(cfg)
        db.log_event("RISK_UPDATED", actor=device["device_id"], detail=f"emergency_stop={cfg.emergency_stop_active}")
        return cfg

    @app.post("/api/v1/risk/emergency-stop", response_model=RiskConfig)
    def trigger_emergency_stop(device: dict = Depends(require_device)) -> RiskConfig:
        cfg = db.get_risk_config()
        cfg.emergency_stop_active = True
        cfg.automated_trading_enabled = False
        db.save_risk_config(cfg)
        db.log_event("EMERGENCY_STOP", actor=device["device_id"], detail="Emergency stop activated.")
        return cfg

    # --- Audit Log ---
    @app.get("/api/v1/audit")
    def get_audit(limit: int = Query(default=100, ge=1, le=500), _: dict = Depends(require_device)):
        return db.get_audit_log(limit=limit)

    # --- Authenticated WebSocket ---
    @app.websocket("/ws/live")
    async def ws_live(websocket: WebSocket):
        token = websocket.query_params.get("token", "")
        device = db.verify_device_token(token) if token else None
        if not device:
            await websocket.close(code=4401)
            return
        await ws_manager.connect(device["device_id"], websocket)
        try:
            await websocket.send_json(_snapshot())
            while True:
                raw = await websocket.receive_text()
                if raw == "ping":
                    await websocket.send_json(
                        {
                            "type": "pong",
                            "ts": time.time(),
                            "connection": mt5.get_connection_state().model_dump(),
                        }
                    )
                    continue
                with contextlib.suppress(Exception):
                    message = json.loads(raw)
                    if isinstance(message, dict) and message.get("type") in ("refresh", "snapshot"):
                        await websocket.send_json(_snapshot())
        except WebSocketDisconnect:
            ws_manager.disconnect(device["device_id"])

    return app


app = create_app()


if __name__ == "__main__":
    import uvicorn
    from app.config import HOST, PORT

    uvicorn.run("app.main:app", host=HOST, port=PORT, reload=False)
