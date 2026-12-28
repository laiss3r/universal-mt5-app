# Security Model

- **Authentication:** Every protected endpoint requires a `Bearer` device token generated during one-time pairing (`POST /api/v1/pairing/pair`).
- **Token storage:** Companion stores only SHA-256 hashes of tokens and pairing codes in SQLite. Pairing codes expire after 5 minutes and are single-use.
- **Revocation:** Any paired device can be revoked immediately via `DELETE /api/v1/devices/{device_id}`.
- **Credentials:** Broker passwords are never stored in SQLite, source code, logs, or GitHub. On Windows they use Windows Credential Manager (`keyring`). On Android, secrets are encrypted with Android Keystore AES-GCM.
- **Rate limiting:** Sliding-window rate limit (`120 req/min` default) protects the local HTTP API.
- **Idempotency:** Trading commands carry an `idempotency_key` to prevent duplicate order execution on flaky mobile networks.
- **Clipboard privacy:** Quick Paste only reads the clipboard on explicit user tap.
