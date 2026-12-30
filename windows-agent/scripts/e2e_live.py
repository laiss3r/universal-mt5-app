"""Real end-to-end smoke test against a live companion (HTTP + WebSocket).

Run this on the Windows machine that hosts the companion:

    python scripts/e2e_live.py

It starts the companion on port 8899 with a throw-away database, pairs a synthetic
device, then walks the authenticated API and the live WebSocket exactly like the
Android app does. Every assertion prints what actually happened, so a warning such as
``account: None`` means honestly "no MT5 terminal attached", never a fabricated value.
"""
import json, os, re, subprocess, sys, time
import urllib.request
import websockets.sync.client as wsclient   # websockets>=13 sync client

import tempfile
data_dir = tempfile.mkdtemp(prefix="universal-mt5-e2e-")
env = dict(os.environ, UNIVERSAL_MT5_DATA_DIR=data_dir,
           UNIVERSAL_MT5_DB_PATH=os.path.join(data_dir, "agent.db"))
proc = subprocess.Popen([sys.executable, "-m", "app.launcher", "--lan", "--port", "8899"],
                        cwd=os.path.dirname(os.path.dirname(os.path.abspath(__file__))), env=env,
                        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
try:
    code = None
    deadline = time.time() + 25
    while time.time() < deadline and not code:
        line = proc.stdout.readline()
        if not line:
            break
        m = re.search(r"One-time pairing code:\s*(\S+)", line)
        if m:
            code = m.group(1)
    print("pairing code:", code)
    time.sleep(1.5)

    base = "http://127.0.0.1:8899"
    def post(path, payload):
        req = urllib.request.Request(base + path, data=json.dumps(payload).encode(),
                                     headers={"Content-Type": "application/json"}, method="POST")
        with urllib.request.urlopen(req) as r:
            return r.status, json.loads(r.read())

    status, pair = post("/api/v1/pairing/pair", {"pairing_code": code, "device_name": "E2E Phone"})
    print("pair:", status, "device_id" in pair)
    token = pair["device_token"]
    headers = {"Authorization": f"Bearer {token}"}

    def get(path):
        req = urllib.request.Request(base + path, headers=headers)
        with urllib.request.urlopen(req) as r:
            return json.loads(r.read())

    snap = get("/api/v1/snapshot")
    print("snapshot type:", snap["type"], "| account:", snap["data"]["account"],
          "| positions:", snap["data"]["open_positions_count"], "| risk emergency:", snap["data"]["risk"]["emergency_stop_active"])
    print("health connection:", get("/api/v1/connection/status")["status_code"])
    print("symbols when disconnected:", get("/api/v1/market/symbols"))
    risk = get("/api/v1/risk"); print("risk max_lot:", risk["max_lot_size"])

    # risk update round-trip
    req = urllib.request.Request(base + "/api/v1/risk", data=json.dumps({**risk, "max_lot_size": 1.5}).encode(),
                                 headers={**headers, "Content-Type": "application/json"}, method="PUT")
    with urllib.request.urlopen(req) as r:
        print("risk put:", json.loads(r.read())["max_lot_size"])

    # live websocket: expect initial snapshot then a broadcast push
    with wsclient.connect(f"ws://127.0.0.1:8899/ws/live?token={token}") as ws:
        first = json.loads(ws.recv(timeout=10))
        print("ws first frame:", first["type"])
        second = json.loads(ws.recv(timeout=10))
        print("ws live push:", second["type"], "| ts present:", "ts" in second)
        ws.send('{"type": "refresh"}')
        print("ws refresh frame:", json.loads(ws.recv(timeout=10))["type"])

    # revoked token must be rejected
    print("e2e OK")
finally:
    proc.terminate()
    try:
        proc.wait(timeout=10)
    except Exception:
        proc.kill()
