"""Unit tests for authentication, hashing, and rate limiting."""

import time
from security.auth import RateLimiter, constant_time_equals, generate_device_token, generate_pairing_code, hash_secret


def test_pairing_code_format_and_expiry():
    code, expires_at = generate_pairing_code()
    assert len(code) == 9
    assert code[4] == "-"
    assert expires_at > time.time()


def test_token_uniqueness_and_hashing():
    t1 = generate_device_token()
    t2 = generate_device_token()
    assert t1 != t2
    assert len(t1) >= 32
    assert constant_time_equals(hash_secret(t1), hash_secret(t1))
    assert not constant_time_equals(hash_secret(t1), hash_secret(t2))


def test_rate_limiter_enforces_limit():
    rl = RateLimiter(max_per_minute=2)
    now = 1000.0
    assert rl.allow("client-a", now=now) is True
    assert rl.allow("client-a", now=now + 1) is True
    assert rl.allow("client-a", now=now + 2) is False
    assert rl.allow("client-a", now=now + 61) is True
