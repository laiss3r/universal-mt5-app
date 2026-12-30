"""Console launcher for the Universal MT5 Windows companion.

Starting the companion prints everything the phone needs to connect:

* the bind address and port,
* every LAN / Tailscale IPv4 address of this machine,
* a fresh one-time pairing code (printed only on this machine's console),
* the next steps to follow in the Android app.

Generating the code here is equivalent to the loopback-only
``POST /api/v1/pairing/code`` endpoint: only the local operator sees this console.
"""

from __future__ import annotations

import argparse
import socket
import sys
from typing import Any, Optional

from app.config import APP_NAME, APP_VERSION, HOST, PAIRING_CODE_TTL_SECONDS, PORT
from security.auth import generate_pairing_code


def lan_addresses() -> list[str]:
    """IPv4 addresses this machine can be reached on (LAN, Tailscale, WireGuard)."""
    found: list[str] = []
    try:
        import psutil  # type: ignore

        for name, addrs in psutil.net_if_addrs().items():
            if name.lower().startswith(("lo", "loopback")):
                continue
            for addr in addrs:
                if addr.family == socket.AF_INET and addr.address and not addr.address.startswith("127."):
                    if addr.address not in found:
                        found.append(addr.address)
    except Exception:
        try:
            hostname = socket.gethostname()
            for info in socket.getaddrinfo(hostname, None, socket.AF_INET):
                address = info[4][0]
                if address and not address.startswith("127.") and address not in found:
                    found.append(address)
        except Exception:
            pass
    return sorted(set(found))


def issue_pairing_code(db: Any) -> tuple[str, float]:
    """Create and persist a one-time pairing code exactly like the HTTP endpoint does."""
    code, expires_at = generate_pairing_code()
    db.save_pairing_code(code, expires_at)
    db.log_event("PAIRING_CODE_CREATED", actor="local-console", detail="One-time pairing code printed at startup.")
    return code, expires_at


def banner(
    host: str,
    port: int,
    addresses: Optional[list[str]] = None,
    pairing_code: Optional[str] = None,
    ttl_seconds: int = PAIRING_CODE_TTL_SECONDS,
) -> str:
    addresses = addresses if addresses is not None else lan_addresses()
    reachable = host not in ("127.0.0.1", "localhost", "::1")
    lines = [
        "",
        f"  {APP_NAME} {APP_VERSION}",
        f"  Listening on http://{host}:{port}",
    ]

    if reachable:
        if addresses:
            lines.append("  Phone can use: " + ", ".join(f"http://{a}:{port}" for a in addresses))
        else:
            lines.append("  No LAN address detected — connect this PC to Wi-Fi or Tailscale.")
    else:
        lines.append("  Bound to loopback only; the phone CANNOT connect yet.")
        lines.append(f"  Restart with --lan (or UNIVERSAL_MT5_HOST=0.0.0.0) to allow your phone in.")
        if addresses:
            lines.append("  Your LAN address will be: " + ", ".join(f"http://{a}:{port}" for a in addresses))

    if pairing_code:
        lines += [
            "",
            f"  One-time pairing code: {pairing_code}",
            f"  Valid for {ttl_seconds // 60} minutes, single use.",
            "  Android app -> Terminals -> paste the code -> Pair with Windows Companion.",
        ]

    lines += [
        "",
        "  MT5 terminal must be open and signed in on this PC before you trade.",
        "  Press Ctrl+C to stop the companion.",
        "",
    ]
    return "\n".join(lines)


def run(argv: Optional[list[str]] = None) -> None:
    parser = argparse.ArgumentParser(description="Universal MT5 Windows companion")
    parser.add_argument("--host", default=HOST, help="Bind address (default: %(default)s)")
    parser.add_argument("--port", type=int, default=PORT, help="Bind port (default: %(default)s)")
    parser.add_argument("--lan", action="store_true", help="Bind 0.0.0.0 so your phone can reach this PC")
    parser.add_argument("--no-pairing-code", action="store_true", help="Do not print a pairing code at startup")
    args = parser.parse_args(argv)

    host = "0.0.0.0" if args.lan else args.host

    import uvicorn

    from app.main import app

    code: Optional[str] = None
    if not args.no_pairing_code:
        try:
            code, _expires = issue_pairing_code(app.state.db)
        except Exception as exc:  # pragma: no cover - defensive
            print(f"  Could not create a pairing code automatically: {exc}")

    print(banner(host=host, port=args.port, pairing_code=code), flush=True)
    try:
        uvicorn.run(app, host=host, port=args.port, reload=False, log_level="info")
    except KeyboardInterrupt:  # pragma: no cover
        sys.exit(0)


if __name__ == "__main__":
    run()
