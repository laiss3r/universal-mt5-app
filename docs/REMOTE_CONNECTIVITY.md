# Remote Connectivity (Zero-Cost Options)

1. **Local Wi-Fi (LAN):** Phone and Windows PC on the same network. Use `http://<PC-LAN-IP>:8765`.
2. **Tailscale Personal (Optional):** Install Tailscale on Windows and Android for an encrypted WireGuard mesh with no port forwarding. Use the Windows machine's `100.x.y.z` address.
3. **Self-Hosted WireGuard (Optional):** Run your own WireGuard peer tunnel for direct private connectivity.

Never expose the agent port directly to the public internet without TLS and VPN authentication.
