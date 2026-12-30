# Testing Guide

## Windows Companion (Python)
```bash
cd windows-agent
pip install -r requirements-dev.txt
pytest -v
```
Tests cover (23 tests):
- Quick Paste credential parsing (`tests/test_parser.py`)
- Pairing tokens, hashing, and rate limiting (`tests/test_security.py`)
- Server-side risk controls & emergency stop (`tests/test_risk.py`)
- FastAPI HTTP pairing flow, authentication rejection, revocation, honest disconnected state, and idempotency (`tests/test_api.py`)
- Authenticated WebSocket: rejected tokens, initial snapshot, `ping`/`refresh` handling, and the 2-second broadcast loop (`tests/test_ws.py`)
- Snapshot normalisation, fail-safe live-account detection, and live-trade confirmation enforcement (`tests/test_ws.py`)

### Live end-to-end smoke test (run on Windows)
```bash
cd windows-agent
python scripts/e2e_live.py
```
Starts the companion on port 8899 with a temporary database, pairs a synthetic device and then
exercises pairing → authenticated snapshot → risk round-trip → WebSocket initial frame → live push →
refresh, printing the real result of each hop.

Note: Automated tests in Linux CI verify the agent layer honestly with `MetaTrader5` unavailable. Real demo/live broker execution tests must be run on a Windows machine with MT5 Desktop installed.

## Android (Kotlin)
```bash
cd android
gradle testDebugUnitTest
```
Tests cover (29 JVM unit tests):
- `CredentialParser` clipboard parsing (`CredentialParserTest`)
- JSON → domain mapping for account summaries, positions, pending orders, candles, risk config,
  executions, symbols and terminals, including honest `null` handling for missing broker fields
  (`JsonMappersTest`)
- WebSocket exponential backoff policy (`WsBackoffTest`)
- Companion URL validation and private-network detection (`CompanionUrlValidatorTest`)

The release workflows additionally gate on `apksigner verify`, failing the build if the release APK
is not v2-signed (i.e. not installable).
