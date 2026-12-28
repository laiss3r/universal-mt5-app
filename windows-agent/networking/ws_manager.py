"""WebSocket connection manager for live authenticated companion updates."""

from __future__ import annotations

from typing import Any
from fastapi import WebSocket


class ConnectionManager:
    def __init__(self) -> None:
        self._active: dict[str, WebSocket] = {}

    async def connect(self, device_id: str, websocket: WebSocket) -> None:
        await websocket.accept()
        self._active[device_id] = websocket

    def disconnect(self, device_id: str) -> None:
        self._active.pop(device_id, None)

    async def broadcast(self, message: dict[str, Any]) -> None:
        stale: list[str] = []
        for device_id, ws in list(self._active.items()):
            try:
                await ws.send_json(message)
            except Exception:
                stale.append(device_id)
        for device_id in stale:
            self.disconnect(device_id)

    @property
    def connected_count(self) -> int:
        return len(self._active)
