#!/usr/bin/env python3
"""Generates every monochrome tutorial screenshot used in the README.

Covers two galleries:
  * ``mt5-*``  — connecting MetaTrader 5 on the Windows PC (login, server list, status bar)
  * ``app-*``  — how every Universal MT5 Android screen works (dark and light mode)

Run from the repository root:

    python docs/screenshots/generate_tutorial_shots.py

Writes SVG (primary) plus PNG (fallback) into docs/screenshots/tutorial/.
These are accurate illustrations of the shipping UI, not photographs of a device.
"""

from __future__ import annotations

import subprocess
from pathlib import Path

OUT = Path(__file__).resolve().parent / "tutorial"
FONT = "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif"
MONO = "'SF Mono', 'Cascadia Mono', Consolas, 'Courier New', monospace"

W, H = 380, 780


class Palette:
    def __init__(self, dark: bool = True):
        self.dark = dark
        if dark:
            self.bg = "#000000"
            self.card = "#1C1C1E"
            self.card2 = "#141416"
            self.stroke = "#2C2C2E"
            self.text = "#FFFFFF"
            self.text2 = "#98989D"
            self.text3 = "#636366"
            self.fill = "#FFFFFF"
            self.fill_fg = "#000000"
        else:
            self.bg = "#F2F2F7"
            self.card = "#FFFFFF"
            self.card2 = "#F7F7FA"
            self.stroke = "#D8D8DE"
            self.text = "#000000"
            self.text2 = "#6C6C70"
            self.text3 = "#8E8E93"
            self.fill = "#000000"
            self.fill_fg = "#FFFFFF"


def esc(value: str) -> str:
    return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def svg_open(w, h, p: Palette) -> list[str]:
    return [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">',
        f'<rect x="0" y="0" width="{w}" height="{h}" fill="{p.bg}"/>',
    ]


def text(x, y, value, size=13, fill="#FFFFFF", weight="400", anchor="start", family=FONT, spacing=0):
    return (
        f'<text x="{x}" y="{y}" fill="{fill}" font-size="{size}" font-weight="{weight}" '
        f'font-family="{family}" text-anchor="{anchor}" letter-spacing="{spacing}">{esc(value)}</text>'
    )


def rect(x, y, w, h, r=16, fill="#1C1C1E", stroke=None, sw=1.0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}"{s}/>'


def dot(cx, cy, r=4.5, fill="#FFFFFF"):
    return f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}"/>'


# ------------------------------------------------------------------ phone chrome


def phone(p: Palette, status_left="9:41", status_right="5G") -> list[str]:
    return [
        rect(4, 4, W - 8, H - 8, 40, p.bg, p.stroke, 3),
        rect(140, 14, 100, 24, 12, p.card2),
        text(28, 32, status_left, 12, p.text, "600"),
        text(W - 28, 32, status_right, 11, p.text2, "600", "end"),
    ]


def header(p: Palette, title: str, subtitle: str, eyebrow: str | None = None) -> list[str]:
    out = []
    if eyebrow:
        out.append(text(26, 58, eyebrow.upper(), 10.5, p.text3, "600", spacing=0.8))
    out.append(text(26, 106, title, 28, p.text, "700"))
    out.append(text(26, 132, subtitle, 12.5, p.text2))
    return out


def section(p: Palette, y: int, label: str) -> list[str]:
    return [text(24, y, label.upper(), 10.5, p.text3, "600", spacing=0.8)]


def field(p: Palette, x, y, w, label, value, placeholder=False, height=44):
    out = [text(x, y, label, 11, p.text2)]
    out.append(rect(x, y + 8, w, height, 14, p.card2, p.stroke))
    out.append(text(x + 14, y + 8 + height / 2 + 4.5, value, 12.5, p.text3 if placeholder else p.text))
    return out


def button(p: Palette, x, y, w, h, label, filled=True, size=13):
    out = [rect(x, y, w, h, h / 2, p.fill if filled else "none", None if filled else p.stroke, 1.2)]
    out.append(text(x + w / 2, y + h / 2 + 4.5, label, size, p.fill_fg if filled else p.text, "600", "middle"))
    return out


def segmented(p: Palette, x, y, w, options, selected=0, h=36):
    out = [rect(x, y, w, h, 12, p.card2, p.stroke)]
    seg = (w - 6) / len(options)
    for i, label in enumerate(options):
        sx = x + 3 + i * seg
        if i == selected:
            out.append(rect(sx, y + 3, seg - 2, h - 6, 10, p.fill))
        out.append(
            text(
                sx + seg / 2, y + h / 2 + 4.5, label, 11.5,
                p.fill_fg if i == selected else p.text2, "600" if i == selected else "500", "middle",
            )
        )
    return out


def tab_bar(p: Palette, active: str) -> list[str]:
    out = [rect(16, H - 104, W - 32, 62, 31, p.card, p.stroke)]
    labels = ["Home", "Trade", "Positions", "Terminals", "Settings"]
    step = (W - 32) / len(labels)
    for i, label in enumerate(labels):
        cx = 16 + step * i + step / 2
        is_active = label == active
        if is_active:
            out.append(rect(cx - 36, H - 94, 72, 42, 21, p.fill))
        out.append(
            text(cx, H - 68, label, 10.5, p.fill_fg if is_active else p.text2, "600" if is_active else "500", "middle")
        )
    return out


def row(p: Palette, x, y, w, label, value, value_fill=None, label_size=12.5):
    return [
        text(x, y, label, label_size, p.text, "500"),
        text(x + w, y, value, 10.5, value_fill or p.text2, "600", "end"),
    ]


# ------------------------------------------------------------------ desktop chrome


def desktop_window(title: str, w=760, h=470, p: Palette | None = None) -> list[str]:
    p = p or Palette()
    return [
        rect(0, 0, w, h, 14, "#0B0B0C", "#2C2C2E", 2),
        rect(0, 0, w, 32, 14, "#161618"),
        dot(22, 16, 5.5, "#3A3A3C"),
        dot(40, 16, 5.5, "#48484A"),
        dot(58, 16, 5.5, "#545456"),
        text(w / 2, 21, title, 11.5, "#636366", "500", "middle"),
    ]


# ================================================================== MT5 screens


def mt5_login() -> str:
    """MetaTrader 5 'Login to Trade Account' dialog."""
    w, h = 720, 444
    p = Palette()
    out = svg_open(w, h, p)
    # desktop backdrop
    out.append(rect(0, 0, w, h, 0, "#0A0A0B"))
    # terminal frame with menu + toolbar hints
    out.append(rect(24, 16, w - 48, h - 32, 10, "#111113", "#26262A", 1.5))
    out.append(rect(24, 16, w - 48, 26, 10, "#17171A"))
    for i, item in enumerate(["File", "View", "Insert", "Charts", "Tools", "Window", "Help"]):
        out.append(text(44 + i * 62, 34, item, 10.5, "#8A8A90"))
    # faded market watch behind the modal
    out.append(rect(44, 60, 190, 356, 8, "#151517", "#232326"))
    out.append(text(58, 82, "Market Watch", 10.5, "#7A7A80", "600"))
    for i, sym in enumerate(["EURUSD", "GBPUSD", "USDJPY", "XAUUSD", "BTCUSD"]):
        out.append(text(58, 108 + i * 26, sym, 10.5, "#5F5F66", family=MONO))
        out.append(text(214, 108 + i * 26, "1.10" + str(i), 10.5, "#4C4C52", "400", "end", MONO))
    out.append(rect(250, 60, 200, 356, 8, "#121214", "#232326"))
    out.append(text(264, 82, "Chart", 10.5, "#5A5A60", "600"))

    # modal dialog
    dx, dy, dw, dh = 300, 92, 380, 268
    out.append(rect(dx, dy, dw, dh, 10, "#1A1A1D", "#3A3A3F", 1.5))
    out.append(rect(dx, dy, dw, 30, 10, "#232327"))
    out.append(text(dx + 16, dy + 20, "Login to Trade Account", 11.5, "#E8E8EC", "600"))
    rows = [
        ("Login:", "12345678"),
        ("Password:", "••••••••••"),
        ("Server:", "Exness-MT5Trial8"),
    ]
    y = dy + 62
    for label, value in rows:
        out.append(text(dx + 18, y + 4, label, 10.5, "#9A9AA0"))
        out.append(rect(dx + 96, y - 14, 250, 30, 6, "#101012", "#3A3A3F"))
        out.append(text(dx + 108, y + 6, value, 11, "#F2F2F6", family=MONO))
        y += 46
    out.append(rect(dx + 96, y - 14, 250, 30, 6, "#101012", "#3A3A3F"))
    out.append(text(dx + 108, y + 6, "Save account information", 10.5, "#7E7E86"))
    # buttons
    out.append(rect(dx + 176, dy + dh - 46, 90, 30, 6, "#2E2E33", "#43434A"))
    out.append(text(dx + 221, dy + dh - 26, "Cancel", 10.5, "#D6D6DA", "500", "middle"))
    out.append(rect(dx + 274, dy + dh - 46, 90, 30, 6, "#F0F0F4"))
    out.append(text(dx + 319, dy + dh - 26, "OK", 10.5, "#111113", "700", "middle"))
    # annotation pointing at the Server row
    out.append(text(dx, dy + dh + 36, "The Server name must match the app exactly — Exness-MT5Trial8.", 10.5, "#B9B9C2", "600", "start"))
    out.append("</svg>")
    return "".join(out)


def mt5_servers() -> str:
    """MT5 server drop-down with broker demo/live servers."""
    w, h = 720, 470
    p = Palette()
    out = svg_open(w, h, p)
    out.append(rect(0, 0, w, h, 0, "#0A0A0B"))
    out.append(rect(24, 16, w - 48, h - 32, 10, "#111113", "#26262A", 1.5))
    out.append(rect(24, 16, w - 48, 26, 10, "#17171A"))
    for i, item in enumerate(["File", "View", "Insert", "Charts", "Tools", "Window", "Help"]):
        out.append(text(44 + i * 62, 34, item, 10.5, "#8A8A90"))

    dx, dy, dw = 300, 92, 380
    out.append(rect(dx, dy, dw, 250, 10, "#1A1A1D", "#3A3A3F", 1.5))
    out.append(rect(dx, dy, dw, 30, 10, "#232327"))
    out.append(text(dx + 16, dy + 20, "Login to Trade Account", 11.5, "#E8E8EC", "600"))
    for i, (label, value) in enumerate([("Login:", "12345678"), ("Password:", "••••••••••")]):
        y = dy + 62 + i * 46
        out.append(text(dx + 18, y + 4, label, 10.5, "#9A9AA0"))
        out.append(rect(dx + 96, y - 14, 250, 30, 6, "#101012", "#3A3A3F"))
        out.append(text(dx + 108, y + 6, value, 11, "#F2F2F6", family=MONO))

    # server dropdown opened
    out.append(text(dx + 18, dy + 158, "Server:", 10.5, "#9A9AA0"))
    out.append(rect(dx + 96, dy + 140, 250, 30, 6, "#101012", "#5C5C64"))
    out.append(text(dx + 108, dy + 160, "Exness-MT5Trial8", 11, "#F2F2F6", family=MONO))
    servers = [
        "Exness-MT5Trial8         demo",
        "Exness-MT5Real12         live",
        "Deriv-Demo               demo",
        "XMGlobal-MT5 5           live",
    ]
    ly = dy + 172
    out.append(rect(dx + 96, ly, 250, 4 + len(servers) * 26, 6, "#202024", "#43434A"))
    for i, srv in enumerate(servers):
        if i == 0:
            out.append(rect(dx + 100, ly + 2 + i * 26, 242, 24, 4, "#33333A"))
        out.append(text(dx + 108, ly + 19 + i * 26, srv, 10.5, "#E9E9EE", family=MONO))
    out.append(text(dx, dy + 302, "Pick a demo line first, then copy the exact name into the app.", 10.5, "#B9B9C2", "600"))
    out.append("</svg>")
    return "".join(out)


def mt5_status() -> str:
    """MT5 status bar proving the terminal is connected to the broker (monochrome)."""
    w, h = 720, 384
    p = Palette()
    out = svg_open(w, h, p)
    out.append(rect(0, 0, w, h, 0, "#0A0A0B"))
    out.append(rect(24, 16, w - 48, h - 32, 10, "#111113", "#26262A", 1.5))
    out.append(rect(24, 16, w - 48, 26, 10, "#17171A"))
    for i, item in enumerate(["File", "View", "Insert", "Charts", "Tools", "Window", "Help"]):
        out.append(text(44 + i * 62, 34, item, 10.5, "#8A8A90"))

    # trade panel
    out.append(rect(44, 60, 300, 200, 8, "#151517", "#232326"))
    out.append(text(58, 82, "Trade", 10.5, "#8A8A90", "600"))
    for i, (k, v) in enumerate(
        [("Symbol", "EURUSD"), ("Volume", "0.10 lots"), ("Type", "Market Execution"), ("Price", "1.10452")]
    ):
        out.append(text(58, 110 + i * 26, k, 10.5, "#6E6E75"))
        out.append(text(200, 110 + i * 26, v, 10.5, "#C9C9D0", family=MONO))
    out.append(rect(58, 206, 124, 30, 6, "#2A2A30", "#43434A"))
    out.append(text(120, 225, "New Order", 10, "#E4E4EA", "600", "middle"))

    # chart panel
    out.append(rect(356, 60, 340, 200, 8, "#121214", "#232326"))
    out.append(text(372, 82, "EURUSD, H1", 10.5, "#8A8A90", "600"))
    for i in range(12):
        x = 376 + i * 26
        top = 118 + (i * 11) % 68
        body_h = 22 + (i * 6) % 26
        shade = "#4A4A52" if i % 3 else "#2E2E35"
        out.append(rect(x, top, 10, body_h, 2, shade))
        out.append(rect(x + 4, top - 8, 2, body_h + 16, 0, "#3A3A42"))

    out.append(text(44, 296, "This bottom bar must read Connected before you place a trade.", 10, "#B9B9C2", "600"))

    # status bar
    out.append(rect(24, h - 58, w - 48, 30, 0, "#17171A"))
    out.append(dot(52, h - 43, 5, "#FFFFFF"))
    out.append(text(66, h - 39, "12345678  Exness-MT5Trial8  (demo)  ·  Hedge", 10.5, "#C9C9D0", family=MONO))
    out.append(text(w - 56, h - 39, "2 142 / 8 000 KB  ·  Connected", 10.5, "#9A9AA0", "500", "end", MONO))
    out.append("</svg>")
    return "".join(out)


# ================================================================== app screens

FOOTER_Y = 652


def credit(p: Palette) -> list[str]:
    return [text(W / 2, FOOTER_Y, "Developed with love by Laiser (@laiss3r)", 9.5, p.text3, "500", "middle")]


def app_home(dark=True) -> str:
    p = Palette(dark)
    out = svg_open(W, H, p)
    out += phone(p)
    out += header(p, "Universal MT5", "Live Stream Active", "Local-First Remote MT5")

    out.append(rect(16, 142, W - 32, 144, 24, p.card))
    out.append(text(34, 166, "Connection Layers", 13, p.text, "600"))
    out.append(text(W - 34, 166, "CONNECTED", 9.5, p.text2, "600", "end"))
    layers = [
        ("Android → Companion Agent", "Connected"),
        ("Companion → MT5 Terminal", "Connected"),
        ("MT5 Terminal → Broker", "Authorized"),
    ]
    y = 194
    for label, status in layers:
        out.append(dot(40, y - 4, 4.5, p.text))
        out.append(text(56, y, label, 12.5, p.text))
        out.append(text(W - 34, y, status, 10.5, p.text2, "600", "end"))
        y += 28

    out += section(p, 310, "Account Summary")
    out.append(rect(16, 320, W - 32, 142, 22, p.card))
    tiles = [("Balance", "1 000.00"), ("Equity", "1 012.50"), ("Free Margin", "999.75"), ("Used Margin", "12.50")]
    for i, (label, value) in enumerate(tiles):
        x = 34 + (i % 2) * ((W - 68) / 2)
        yy = 346 + (i // 2) * 58
        out.append(text(x, yy, label, 11, p.text2))
        out.append(text(x, yy + 24, value, 18, p.text, "600"))

    out += section(p, 492, "Quick Actions")
    for i, (title, sub) in enumerate([("Link MT5", "Add account"), ("Trade", "Market Watch")]):
        x = 16 + i * ((W - 32) / 2 + 5)
        out.append(rect(x, 502, (W - 42) / 2, 62, 20, p.card))
        out.append(text(x + 16, 528, title, 13, p.text, "600"))
        out.append(text(x + 16, 548, sub, 10.5, p.text2))
    out.append(rect(16, 574, W - 32, 56, 20, p.card))
    out.append(text(34, 598, "Setup Guide — connect for free", 12.5, p.text, "600"))
    out.append(text(34, 616, "8 steps · PC + phone · no paid services", 10, p.text2))
    out.append(text(W - 34, 604, "→", 14, p.text2, "600", "end"))
    out += credit(p)
    out += tab_bar(p, "Home")
    out.append("</svg>")
    return "".join(out)


def app_terminals() -> str:
    p = Palette()
    out = svg_open(W, H, p)
    out += phone(p)
    out += header(p, "Terminals", "Paired · LAN, Tailscale or WireGuard.", "Pairing & Network")

    out.append(rect(16, 142, W - 32, 108, 22, p.card))
    out.append(text(34, 164, "Companion URL", 11, p.text2))
    out.append(rect(34, 172, W - 68, 38, 12, p.card2, p.stroke))
    out.append(text(48, 196, "http://192.168.1.50:8765", 12, p.text))
    out.append(text(34, 232, "Paired as  Android Phone", 10.5, p.text2))
    out.append(rect(W - 128, 214, 94, 28, 14, "none", p.stroke, 1.1))
    out.append(text(W - 81, 233, "Unpair", 10.5, p.text, "600", "middle"))

    out += section(p, 272, "Connection Diagnostics")
    steps = [
        ("Companion address", "OK"),
        ("Phone → companion", "OK"),
        ("Companion → MT5 terminal", "OK"),
        ("Terminal → broker", "OK"),
        ("Live WebSocket stream", "OK"),
    ]
    out.append(rect(16, 282, W - 32, 34 + len(steps) * 32, 22, p.card))
    y = 312
    for label, status in steps:
        out += row(p, 34, y, W - 68, label, status, p.text)
        y += 32
    out += button(p, 34, 490, W - 68, 40, "Run End-to-End Test")

    out += section(p, 562, "Registered Terminals")
    out.append(rect(16, 572, W - 32, 86, 22, p.card))
    out.append(text(34, 600, "Exness (12345678)", 12.5, p.text, "600"))
    out.append(text(34, 620, "Exness-MT5Trial8 · 12345678", 10.5, p.text2))
    out.append(rect(W - 118, 586, 84, 28, 14, p.fill))
    out.append(text(W - 76, 605, "Active", 10.5, p.fill_fg, "600", "middle"))
    out += tab_bar(p, "Terminals")
    out.append("</svg>")
    return "".join(out)


def app_link_account() -> str:
    p = Palette()
    out = svg_open(W, H, p)
    out += phone(p)
    out += header(p, "Link MT5 Account", "Pick your terminal, then enter credentials.", "Terminal Setup")

    out += section(p, 152, "Terminal Platform")
    platforms = [
        ("Windows", "MT5 Desktop — Primary", True),
        ("MacBook", "macOS Terminal (Experimental)", False),
        ("VPS", "Remote MT5 Terminal", False),
    ]
    y = 160
    for title, sub, selected in platforms:
        out.append(rect(16, y, W - 32, 52, 18, p.card))
        out.append(text(34, y + 22, title, 12.5, p.text, "600"))
        out.append(text(34, y + 40, sub, 10, p.text2))
        if selected:
            out.append(text(W - 34, y + 22, "Selected", 10, p.text, "600", "end"))
        y += 56

    out += section(p, 340, "Account Type")
    out += segmented(p, 16, 350, W - 32, ["Demo", "Live"], 0)

    out += section(p, 412, "Broker Credentials")
    out.append(rect(16, 422, W - 32, 244, 22, p.card))
    out += field(p, 34, 446, W - 68, "Broker", "Exness", height=30)
    out += field(p, 34, 504, W - 68, "Broker Server", "Exness-MT5Trial8", height=30)
    out += field(p, 34, 562, W - 68, "Account ID / Login", "12345678", height=30)
    out += button(p, 34, 614, W - 68, 38, "Connect MT5", size=12.5)
    out += tab_bar(p, "Home")
    out.append("</svg>")
    return "".join(out)


def app_trade() -> str:
    p = Palette()
    out = svg_open(W, H, p)
    out += phone(p)
    out += header(p, "Trade", "EURUSD · H1 · bid 1.10452 · ask 1.10466", "Live Market Watch")

    for i, sym in enumerate(["EURUSD", "GBPUSD", "USDJPY"]):
        x = 16 + i * 96
        out.append(rect(x, 142, 88, 28, 14, p.fill if i == 0 else p.card))
        out.append(text(x + 44, 160, sym, 10, p.fill_fg if i == 0 else p.text2, "600", "middle"))

    out += segmented(p, 16, 180, W - 32, ["M5", "M15", "H1", "H4"], 2, 32)

    out.append(rect(16, 216, W - 32, 186, 22, p.card))
    for i in range(11):
        x = 34 + i * 29
        top = 244 + (i * 13) % 58
        body_h = 20 + (i * 7) % 24
        shade = p.text if i % 3 else p.text3
        out.append(rect(x, top, 11, body_h, 2, shade))
        out.append(rect(x + 4.5, top - 8, 2, body_h + 16, 0, shade))
    out.append(text(34, 388, "120 candles · streamed from your terminal", 9, p.text3))

    out += section(p, 424, "Order Ticket · EURUSD")
    out.append(rect(16, 434, W - 32, 202, 22, p.card))
    out += segmented(p, 32, 448, W - 64, ["BUY", "SELL"], 0, 32)
    out += field(p, 32, 500, (W - 74) / 2, "Volume (Lots)", "0.10", height=36)
    out += field(p, 42 + (W - 74) / 2, 500, (W - 74) / 2, "Stop Loss", "1.10200", height=36)
    out += button(p, 32, 586, W - 64, 42, "Review BUY Order")
    out += tab_bar(p, "Trade")
    out.append("</svg>")
    return "".join(out)


def app_confirm() -> str:
    p = Palette()
    out = svg_open(W, H, p)
    out += phone(p)
    out += header(p, "Trade", "Every order needs an explicit confirmation.", "Live Market Watch")

    out.append(rect(16, 148, W - 32, 118, 22, p.card))
    out.append(text(34, 174, "Order Ticket · EURUSD", 12.5, p.text, "600"))
    for i, (label, value) in enumerate(
        [("Symbol", "EURUSD"), ("Volume", "0.10 lots"), ("Stop Loss", "1.10200")]
    ):
        yy = 200 + i * 22
        out.append(text(34, yy, label, 10.5, p.text2))
        out.append(text(W - 34, yy, value, 10.5, p.text, "600", "end"))

    out += section(p, 292, "Confirmation Sheet")
    out.append(rect(16, 302, W - 32, 196, 24, p.card, p.stroke, 1.5))
    out.append(text(36, 334, "Confirm Live Trade", 15, p.text, "700"))
    out.append(text(36, 360, "BUY 0.10 lots EURUSD · SL 1.10200", 11.5, p.text2))
    out.append(text(36, 384, "This sends a real order to your MT5 terminal.", 10, p.text3))
    out.append(text(36, 402, "Live accounts also require confirmation on the PC.", 10, p.text3))
    out += button(p, 36, 424, (W - 92) / 2, 42, "Cancel", filled=False)
    out.append(rect(36 + (W - 92) / 2 + 12, 424, (W - 92) / 2, 42, 21, p.fill))
    out.append(
        text(36 + (W - 92) / 2 + 12 + (W - 92) / 4, 450, "Send to MT5", 12.5, p.fill_fg, "600", "middle")
    )
    out.append(text(W / 2, 528, "Nothing is sent until you tap Send to MT5.", 10, p.text3, "500", "middle"))
    out += credit(p)
    out += tab_bar(p, "Trade")
    out.append("</svg>")
    return "".join(out)


def app_positions() -> str:
    p = Palette()
    out = svg_open(W, H, p)
    out += phone(p)
    out += header(p, "Positions", "2 open · 1 pending · 14 deals", "Portfolio")
    out += segmented(p, 16, 142, W - 32, ["Open", "Pending", "History"], 0)

    cards = [
        ("BUY EURUSD", "Ticket 900001 · 0.10 lots", "+10.00", "Open 1.10452 · Now 1.10552 · SL 1.10200 · TP —"),
        ("SELL XAUUSD", "Ticket 900002 · 0.05 lots", "-4.25", "Open 2401.10 · Now 2402.00 · SL 2405.00 · TP 2390.00"),
    ]
    y = 190
    for side, meta, pnl, detail in cards:
        out.append(rect(16, y, W - 32, 132, 20, p.card))
        out.append(text(34, y + 26, side, 13, p.text, "600"))
        out.append(text(W - 34, y + 26, pnl, 13, p.text, "600", "end"))
        out.append(text(34, y + 46, meta, 10.5, p.text2))
        out.append(text(34, y + 64, detail, 9, p.text3))
        out.append(rect(34, y + 80, 106, 28, 14, p.card2, p.stroke))
        out.append(text(87, y + 98, "Modify SL/TP", 9.5, p.text2, "600", "middle"))
        out.append(rect(150, y + 80, 70, 28, 14, p.card2, p.stroke))
        out.append(text(185, y + 98, "Close", 9.5, p.text2, "600", "middle"))
        y += 144

    out.append(rect(16, y + 6, W - 32, 104, 20, p.card))
    out.append(text(34, y + 32, "Volume to close (blank = full position)", 10.5, p.text2))
    out.append(rect(34, y + 42, W - 68, 36, 12, p.card2, p.stroke))
    out.append(text(48, y + 65, "0.05", 11.5, p.text))
    out += credit(p)
    out += tab_bar(p, "Positions")
    out.append("</svg>")
    return "".join(out)


def app_settings() -> str:
    p = Palette()
    out = svg_open(W, H, p)
    out += phone(p)
    out += header(p, "Settings", "Appearance, risk management, security.", "Preferences")

    out += section(p, 160, "Appearance")
    out.append(rect(16, 170, W - 32, 68, 22, p.card))
    out.append(text(34, 196, "Dark Mode", 12.5, p.text))
    out.append(text(34, 215, "Monochrome iOS 27 Liquid Glass", 10.5, p.text2))
    out.append(rect(W - 88, 188, 54, 32, 16, p.fill))
    out.append(dot(W - 50, 204, 12, p.fill_fg))

    out += section(p, 266, "Risk Management")
    out.append(rect(16, 276, W - 32, 178, 22, p.card))
    out.append(text(34, 302, "Emergency Stop", 12.5, p.text))
    out.append(text(34, 321, "Halts all new order execution", 10.5, p.text2))
    out.append(rect(W - 88, 294, 54, 32, 16, p.card2, p.stroke))
    out.append(dot(W - 78, 310, 12, p.text))
    out += field(p, 34, 350, (W - 78) / 2, "Max Lot Size", "1.50", height=32)
    out += field(p, 44 + (W - 78) / 2, 350, (W - 78) / 2, "Max Positions", "5", height=32)
    out += field(p, 34, 402, (W - 78) / 2, "Max Daily Loss", "200", height=32)
    out += field(p, 44 + (W - 78) / 2, 402, (W - 78) / 2, "Drawdown %", "5", height=32)

    out.append(rect(16, 470, W - 32, 62, 20, p.card))
    out.append(text(34, 496, "Connect for free — setup guide", 12.5, p.text, "600"))
    out.append(text(34, 515, "8 steps from download to first trade", 10, p.text2))

    out += section(p, 558, "About")
    out.append(rect(16, 568, W - 32, 84, 22, p.card))
    out.append(text(34, 594, "Universal MT5 v1.5.2", 12.5, p.text, "600"))
    out.append(text(34, 613, "100% free and open source.", 10, p.text2))
    out.append(rect(34, 624, W - 68, 1, 0, p.stroke))
    out.append(text(34, 642, "Developed with love by Laiser", 11, p.text, "600"))
    out += tab_bar(p, "Settings")
    out.append("</svg>")
    return "".join(out)


def app_guide() -> str:
    p = Palette()
    out = svg_open(W, H, p)
    out += phone(p)
    out += header(p, "Connect in 8 steps", "Everything below costs nothing.", "Free Setup Guide")

    steps = [
        ("1", "Download the free Windows companion", "UniversalMT5Companion.exe from Releases"),
        ("2", "Start it in LAN mode", ".\\UniversalMT5Companion.exe --lan  (+ firewall)"),
        ("3", "Copy the address and one-time code", "Phone can use: http://192.168.1.50:8765"),
        ("4", "Pair this phone", "Terminals → paste code → Pair"),
        ("5", "Verify every hop", "Run End-to-End Test · 10 real checks"),
    ]
    y = 150
    for number, title, body in steps:
        out.append(rect(16, y, W - 32, 84, 18, p.card))
        out.append(rect(34, y + 16, 26, 24, 9, p.card2, p.stroke))
        out.append(text(47, y + 32, number, 11, p.text, "700", "middle"))
        out.append(text(68, y + 23, title, 11.5, p.text, "600"))
        out.append(text(34, y + 60, body, 9.5, p.text2))
        y += 92

    out.append(text(W / 2, y + 20, "Steps 6–8: MT5 sign-in, linking the account, risk limits.", 9, p.text3, "500", "middle"))
    out.append(text(W / 2, y + 42, "Developed with love by Laiser (@laiss3r)", 9, p.text3, "500", "middle"))
    out += tab_bar(p, "Settings")
    out.append("</svg>")
    return "".join(out)


SHOTS = {
    # MetaTrader 5 on the PC
    "mt5-01-login-dialog": mt5_login,
    "mt5-02-pick-server": mt5_servers,
    "mt5-03-connected-status": mt5_status,
    # Android app
    "app-01-home-dark": lambda: app_home(True),
    "app-02-terminals": app_terminals,
    "app-03-link-account": app_link_account,
    "app-04-trade": app_trade,
    "app-05-confirm-live-trade": app_confirm,
    "app-06-positions": app_positions,
    "app-07-settings": app_settings,
    "app-08-setup-guide": app_guide,
    "app-09-home-light": lambda: app_home(False),
}


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, builder in SHOTS.items():
        markup = builder()
        if not markup.rstrip().endswith("</svg>"):
            markup += "</svg>"
        svg_path = OUT / f"{name}.svg"
        svg_path.write_text(markup, encoding="utf-8")
        subprocess.run(
            ["convert", "-background", "none", "-density", "180", str(svg_path), str(OUT / f"{name}.png")],
            check=True,
        )
        print("wrote", svg_path.name, "+", f"{name}.png")


if __name__ == "__main__":
    main()
