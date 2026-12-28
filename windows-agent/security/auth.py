"""Device pairing, token verification, and simple in-memory rate limiting."""

from __future__ import annotations

import hashlib
import secrets
import time
from collections import defaultdict, deque
from typing import Deque, Optional

from app.config import MAX_REQUESTS_PER_MINUTE, PAIRING_CODE_TTL_SECONDS


def generate_pairing_code() -> tuple[str, float]:
    """Generate a short-lived one-time pairing code (format: XXXX-XXXX)."""
    alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    part1 = "".join(secrets.choice(alphabet) for _ in range(4))
    part2 = "".join(secrets.choice(alphabet) for _ in range(4))
    expires_at = time.time() + PAIRING_CODE_TTL_SECONDS
    return f"{part1}-{part2}", expires_at


def generate_device_token() -> str:
    """Generate a cryptographically strong bearer token for a paired device."""
    return secrets.token_urlsafe(32)


def hash_secret(value: str) -> str:
    """Hash a token or pairing code with SHA-256 before storing it."""
    return hashlib.sha256(value.encode("utf-8")).hexdigest()


def constant_time_equals(a: str, b: str) -> bool:
    return secrets.compare_digest(a, b)


class RateLimiter:
    """Sliding-window rate limiter per client key."""

    def __init__(self, max_per_minute: int = MAX_REQUESTS_PER_MINUTE) -> None:
        self.max_per_minute = max_per_minute
        self._buckets: dict[str, Deque[float]] = defaultdict(deque)

    def allow(self, key: str, now: Optional[float] = None) -> bool:
        ts = now if now is not None else time.time()
        window_start = ts - 60.0
        bucket = self._buckets[key]
        while bucket and bucket[0] < window_start:
            bucket.popleft()
        if len(bucket) >= self.max_per_minute:
            return False
        bucket.append(ts)
        return True
