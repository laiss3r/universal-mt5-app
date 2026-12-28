"""Discovery of installed MetaTrader 5 terminals on Windows."""

from __future__ import annotations

import os
import sys
from pathlib import Path
from typing import Any

try:
    import psutil  # type: ignore
except Exception:  # pragma: no cover
    psutil = None

CANDIDATE_EXE_NAMES = ("terminal64.exe", "terminal.exe")


def _default_search_roots() -> list[Path]:
    if sys.platform != "win32":
        return []
    roots: list[Path] = []
    for env_var in ("ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA", "APPDATA"):
        val = os.environ.get(env_var)
        if val:
            roots.append(Path(val))
    return roots


def discover_mt5_terminals(extra_roots: list[Path] | None = None) -> list[dict[str, Any]]:
    """Scan standard Windows installation paths and running processes for MT5 terminals."""
    found: dict[str, dict[str, Any]] = {}

    # 1. Check currently running processes
    if psutil is not None:
        for proc in psutil.process_iter(["pid", "name", "exe"]):
            try:
                name = (proc.info.get("name") or "").lower()
                exe = proc.info.get("exe")
                if exe and name in CANDIDATE_EXE_NAMES:
                    norm = str(Path(exe).resolve())
                    parent_name = Path(norm).parent.name
                    found[norm] = {
                        "name": parent_name or "MT5 Terminal",
                        "path": norm,
                        "platform": "windows",
                        "is_running": True,
                        "pid": proc.info.get("pid"),
                    }
            except (psutil.NoSuchProcess, psutil.AccessDenied):
                continue

    # 2. Scan standard directories (shallow depth for speed)
    roots = list(_default_search_roots())
    if extra_roots:
        roots.extend(extra_roots)

    for root in roots:
        if not root.exists():
            continue
        try:
            for child in root.iterdir():
                if not child.is_dir():
                    continue
                for exe_name in CANDIDATE_EXE_NAMES:
                    candidate = child / exe_name
                    if candidate.exists():
                        norm = str(candidate.resolve())
                        if norm not in found:
                            found[norm] = {
                                "name": child.name,
                                "path": norm,
                                "platform": "windows",
                                "is_running": False,
                                "pid": None,
                            }
        except PermissionError:
            continue

    return list(found.values())
