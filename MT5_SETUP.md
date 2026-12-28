# MetaTrader 5 Setup

1. Install MetaTrader 5 Desktop from your broker (Exness, Deriv, XM, IC Markets, Pepperstone, etc.).
2. Log in at least once on the desktop terminal to verify the exact **server name** and credentials.
3. Optional MQL5 Bridge:
   - Copy `mql5/Include/UniversalMT5Protocol.mqh` to `<MT5 Data Folder>/MQL5/Include/`.
   - Copy `mql5/Experts/UniversalMT5Bridge.mq5` to `<MT5 Data Folder>/MQL5/Experts/`.
   - Compile in MetaEditor (`F7`).
   - In MT5: **Tools → Options → Expert Advisors → Allow WebRequest for listed URL**, and add `http://127.0.0.1:8765`.
   - Attach the EA to a chart only if you need terminal-side heartbeats.
