#!/usr/bin/env python3
"""Generates the monochrome 'how to connect' illustrations used in the README.

Run from the repository root:  python docs/screenshots/generate_connect_shots.py
Produces SVG (primary) plus PNG (fallback) in docs/screenshots/connect/.
"""

from __future__ import annotations

import subprocess
from pathlib import Path

OUT = Path(__file__).resolve().parent / "connect"

BG = "#000000"
CARD = "#1C1C1E"
CARD_HI = "#2C2C2E"
STROKE = "#2C2C2E"
TEXT = "#FFFFFF"
TEXT2 = "#98989D"
TEXT3 = "#636366"
FONT = "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif"
MONO = "'SF Mono', 'Cascadia Mono', Consolas, 'Courier New', monospace"

W, H = 380, 780


def esc(text: str) -> str:
    return (
        text.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    )


def text(x, y, value, size=13, fill=TEXT, weight="400", anchor="start", family=FONT, spacing=0):
    return (
        f'<text x="{x}" y="{y}" fill="{fill}" font-size="{size}" font-weight="{weight}" '
        f'font-family="{family}" text-anchor="{anchor}" letter-spacing="{spacing}">{esc(value)}</text>'
    )


def rect(x, y, w, h, r=16, fill=CARD, stroke=None, sw=1.0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}"{s}/>'


def dot(cx, cy, r=4.5, fill=TEXT):
    return f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}"/>'


def phone_frame() -> str:
    return (
        rect(4, 4, W - 8, H - 8, 40, "#000000", "#2C2C2E", 3)
        + rect(140, 14, 100, 24, 12, "#0A0A0A")
        + text(28, 32, "9:41", 12, TEXT, "600")
        + text(W - 28, 32, "5G", 11, TEXT2, "600", "end")
    )


def large_header(title: str, subtitle: str) -> str:
    return text(26, 92, title, 29, TEXT, "700") + text(26, 116, subtitle, 12.5, TEXT2)


def section_label(x, y, label):
    return text(x, y, label.upper(), 10.5, TEXT3, "600", spacing=0.8)


def field(x, y, w, label, value, placeholder=False, height=44):
    out = text(x, y, label, 11, TEXT2)
    out += rect(x, y + 8, w, height, 14, "#141416", "#2C2C2E")
    out += text(x + 14, y + 8 + height / 2 + 4.5, value, 12.5, TEXT3 if placeholder else TEXT)
    return out


def pill(x, y, w, h, label, filled=True):
    out = rect(x, y, w, h, h / 2, TEXT if filled else "none", None if filled else TEXT, 1.2)
    out += text(x + w / 2, y + h / 2 + 4.5, label, 13, "#000000" if filled else TEXT, "600", "middle")
    return out


def segmented(x, y, w, options, selected=0, h=36):
    out = rect(x, y, w, h, 12, "#141416", "#2C2C2E")
    seg = (w - 6) / len(options)
    for i, label in enumerate(options):
        sx = x + 3 + i * seg
        if i == selected:
            out += rect(sx, y + 3, seg - 2, h - 6, 10, TEXT)
        out += text(
            sx + seg / 2, y + h / 2 + 4.5, label, 11.5,
            "#000000" if i == selected else TEXT2, "600" if i == selected else "500", "middle",
        )
    return out


def tab_bar(active: str) -> str:
    out = rect(16, H - 104, W - 32, 62, 31, "#1C1C1E", "#2C2C2E")
    labels = ["Home", "Trade", "Positions", "Terminals", "Settings"]
    step = (W - 32) / len(labels)
    for i, label in enumerate(labels):
        cx = 16 + step * i + step / 2
        is_active = label == active
        if is_active:
            out += rect(cx - 36, H - 94, 72, 42, 21, TEXT)
        out += text(cx, H - 68, label, 10.5, "#000000" if is_active else TEXT2, "600" if is_active else "500", "middle")
    return out


# ---------------------------------------------------------------- step 1: companion


def shot_companion() -> str:
    w, h = 760, 400
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">']
    out.append(rect(0, 0, w, h, 16, "#0B0B0C", "#2C2C2E", 2))
    out.append(rect(0, 0, w, 34, 16, "#161618"))
    for i, colour in enumerate(["#3A3A3C", "#48484A", "#545456"]):
        out.append(f'<circle cx="{22 + i * 18}" cy="17" r="5.5" fill="{colour}"/>')
    out.append(text(w / 2, 22, "UniversalMT5Companion.exe — Windows PowerShell", 11.5, TEXT3, "500", "middle"))

    x0 = 26
    out.append(text(x0, 74, "PS C:\\UniversalMT5> ", 13, TEXT2, family=MONO))
    out.append(text(x0 + 205, 74, ".\\UniversalMT5Companion.exe --lan", 13, TEXT, "600", family=MONO))
    out.append(text(x0, 108, "Universal MT5 Companion 1.4.0", 13, TEXT, family=MONO))
    out.append(text(x0, 134, "Listening on http://0.0.0.0:8765", 13, TEXT, family=MONO))

    # reachable address highlight
    out.append(rect(x0, 152, 470, 32, 8, "#141416", "#3A3A3C"))
    out.append(text(x0 + 12, 174, "Phone can use:  http://192.168.1.50:8765", 13, TEXT, "700", family=MONO))

    # pairing code block
    out.append(rect(x0, 198, 470, 96, 12, "#1C1C1E", "#3A3A3C"))
    out.append(text(x0 + 14, 222, "One-time pairing code", 12, TEXT2, family=MONO))
    out.append(text(x0 + 14, 254, "AGB8-8WVV", 22, TEXT, "700", family=MONO))
    out.append(text(x0 + 14, 278, "Valid for 5 minutes, single use.", 11.5, TEXT2, family=MONO))

    out.append(text(x0, 326, "Android app → Terminals → paste the code → Pair with Windows Companion.", 12, TEXT2, family=MONO))
    out.append(text(x0, 350, "MT5 terminal must be open and signed in on this PC before you trade.", 12, TEXT3, family=MONO))
    out.append("</svg>")
    return "".join(out)


# ---------------------------------------------------------------- step 2: pair


def shot_pair() -> str:
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">']
    out.append(phone_frame())
    out.append(large_header("Terminals", "Paired devices stream live data from your own PC."))
    out.append(section_label(24, 152, "Windows Companion"))
    out.append(rect(16, 160, W - 32, 306, 22, CARD))
    out.append(field(34, 192, W - 68, "Companion URL (LAN / Tailscale / WireGuard)", "http://192.168.1.50:8765"))
    out.append(field(34, 264, W - 68, "This Device Name", "Android Phone"))
    out.append(field(34, 336, W - 68, "One-Time Pairing Code", "AGB8-8WVV"))
    out.append(pill(34, 404, W - 68, 46, "Pair with Windows Companion"))
    out.append(section_label(24, 502, "Connection Diagnostics"))
    out.append(rect(16, 512, W - 32, 126, 22, CARD))
    out.append(text(34, 542, "Verify every hop before you trade:", 11.5, TEXT2))
    out.append(text(34, 564, "phone → companion → MT5 terminal → broker", 11.5, TEXT3))
    out.append(pill(34, 580, W - 68, 42, "Run End-to-End Test"))
    out.append(tab_bar("Terminals"))
    out.append("</svg>")
    return "".join(out)


# ---------------------------------------------------------------- step 3: diagnostics


def shot_diagnostics() -> str:
    steps = [
        ("Companion address", "http://192.168.1.50:8765", "OK"),
        ("Phone → companion", "Companion reachable (CONNECTED).", "OK"),
        ("Companion → MT5 terminal", "MT5 terminal attached.", "OK"),
        ("Terminal → broker", "Broker session authorized.", "OK"),
        ("Pairing token", "Stored encrypted with Android Keystore.", "OK"),
        ("Authenticated snapshot", "Balance 1000.0 USD", "OK"),
        ("Live WebSocket stream", "Connected to /ws/live.", "OK"),
        ("Market Watch", "182 symbols returned by the terminal.", "OK"),
        ("Chart data", "120 H1 candles for EURUSD.", "OK"),
        ("Risk policy", "Max 1.5 lots · 5 positions.", "OK"),
    ]
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">']
    out.append(phone_frame())
    out.append(large_header("Diagnostics", "Every hop verified in one tap."))
    top = 140
    out.append(rect(16, top, W - 32, 34 + len(steps) * 44 + 8, 22, CARD))
    y = top + 30
    for label, detail, status in steps:
        out.append(text(34, y, label, 12.5, TEXT, "500"))
        out.append(text(W - 34, y, status, 10.5, TEXT, "700", "end"))
        out.append(text(34, y + 15, detail, 10.5, TEXT2))
        y += 44
    out.append(tab_bar("Terminals"))
    out.append("</svg>")
    return "".join(out)


# ---------------------------------------------------------------- step 4: linked


def shot_connected() -> str:
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">']
    out.append(phone_frame())
    out.append(large_header("Universal MT5", "Free, local-first MT5 remote terminal."))

    # 3-layer connection card
    out.append(rect(16, 136, W - 32, 150, 22, CARD))
    out.append(text(34, 164, "Connection Status", 13, TEXT, "600"))
    layers = [
        ("Android → Companion", "Connected"),
        ("Companion → Terminal", "Connected"),
        ("Terminal → Broker", "Authorized"),
    ]
    y = 192
    for label, status in layers:
        out.append(dot(40, y - 4))
        out.append(text(56, y, label, 12.5, TEXT))
        out.append(text(W - 34, y, status, 10.5, TEXT2, "600", "end"))
        y += 32

    # account tiles
    tiles = [("BALANCE", "1 000.00"), ("EQUITY", "1 012.50"), ("FREE MARGIN", "999.75"), ("FLOATING P&L", "+11.75")]
    for i, (label, value) in enumerate(tiles):
        col, row = i % 2, i // 2
        x = 16 + col * ((W - 32) / 2) + 6
        yy = 302 + row * 82
        out.append(rect(x, yy, (W - 44) / 2, 72, 18, CARD))
        out.append(text(x + 14, yy + 24, label, 9.5, TEXT3, "600", spacing=0.6))
        out.append(text(x + 14, yy + 50, value, 17, TEXT, "600"))

    out.append(section_label(24, 500, "Quick Actions"))
    out.append(rect(16, 510, W - 32, 54, 18, CARD))
    out.append(text(34, 543, "Link MT5 Account", 13, TEXT, "600"))
    out.append(text(W - 34, 543, "→", 14, TEXT2, "600", "end"))
    out.append(rect(16, 574, W - 32, 54, 18, CARD))
    out.append(text(34, 607, "Run Connection Test", 13, TEXT, "600"))
    out.append(text(W - 34, 607, "→", 14, TEXT2, "600", "end"))
    out.append(text(W / 2, 660, "Developed with love by Laiser", 10.5, TEXT3, "500", "middle"))
    out.append(tab_bar("Home"))
    out.append("</svg>")
    return "".join(out)


SHOTS = {
    "01-companion-startup": shot_companion,
    "02-pair-from-phone": shot_pair,
    "03-run-diagnostics": shot_diagnostics,
    "04-connected-and-ready": shot_connected,
}


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, builder in SHOTS.items():
        svg_path = OUT / f"{name}.svg"
        svg_path.write_text(builder(), encoding="utf-8")
        png_path = OUT / f"{name}.png"
        subprocess.run(
            ["convert", "-background", "none", "-density", "180", str(svg_path), str(png_path)],
            check=True,
        )
        print(f"wrote {svg_path.relative_to(OUT.parent.parent.parent)} and {png_path.name}")


if __name__ == "__main__":
    main()
