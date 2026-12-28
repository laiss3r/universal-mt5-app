# Testing Guide

## Windows Companion (Python)
```bash
cd windows-agent
pip install -r requirements-dev.txt
pytest -v
```
Tests cover:
- Quick Paste credential parsing (`tests/test_parser.py`)
- Pairing tokens, hashing, and rate limiting (`tests/test_security.py`)
- Server-side risk controls & emergency stop (`tests/test_risk.py`)
- FastAPI HTTP pairing flow, authentication rejection, revocation, honest disconnected state, and idempotency (`tests/test_api.py`)

Note: Automated tests in Linux CI verify the agent layer honestly with `MetaTrader5` unavailable. Real demo/live broker execution tests must be run on a Windows machine with MT5 Desktop installed.

## Android (Kotlin)
```bash
cd android
gradle testDebugUnitTest
```
Covers on-device `CredentialParser` unit tests.
