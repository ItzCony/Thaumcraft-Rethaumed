#!/usr/bin/env python3
"""Renders docs/progress.svg and the progress table in README.md from docs/progress.json.

Usage: python3 tools/progress.py   (edit docs/progress.json first)
"""
import base64
import datetime
import json
import pathlib
import re
from xml.sax.saxutils import escape as esc

ROOT = pathlib.Path(__file__).resolve().parent.parent
DATA = json.loads((ROOT / "docs/progress.json").read_text(encoding="utf-8"))

W, H, PAD = 960, 330, 32
SANS = "'Segoe UI', Inter, 'Helvetica Neue', Arial, sans-serif"
MONO = "'JetBrains Mono', Consolas, 'DejaVu Sans Mono', monospace"
BG, PANEL, LINE, TEXT, MUTED = "#12141c", "#1c1f2c", "#262a3b", "#e6edf3", "#8b90a8"
DONE, ACTIVE = "#4fd1c5", "#4c8dff"

SUBS = DATA["subsystems"]
TOTAL_WEIGHT = sum(s["weight"] for s in SUBS)
OVERALL = sum(s["weight"] * s["progress"] for s in SUBS) / TOTAL_WEIGHT


def text_width(text, size, mono=False):
    return len(text) * size * (0.61 if mono else 0.57)


def t(x, y, body, size=13, fill=TEXT, weight=400, anchor="start", font=SANS):
    return (f'<text x="{x:.1f}" y="{y:.1f}" font-family="{font}" font-size="{size}" '
            f'font-weight="{weight}" fill="{fill}" text-anchor="{anchor}">{body}</text>')


def pct(p):
    return f"{p * 100:.0f}%"


def svg():
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">',
           "<defs>",
           f'<linearGradient id="bar" gradientUnits="userSpaceOnUse" x1="{PAD}" y1="0" x2="{W - PAD}" y2="0">'
           f'<stop offset="0" stop-color="{DONE}"/><stop offset=".5" stop-color="{ACTIVE}"/>'
           '<stop offset="1" stop-color="#a371f7"/></linearGradient>',
           f'<linearGradient id="mini"><stop offset="0" stop-color="{DONE}"/>'
           f'<stop offset="1" stop-color="#a371f7"/></linearGradient>',
           f'<radialGradient id="glow" cx="1" cy="0" r=".9"><stop offset="0" stop-color="#4c8dff" stop-opacity=".16"/>'
           '<stop offset="1" stop-color="#4c8dff" stop-opacity="0"/></radialGradient>',
           f'<clipPath id="barclip"><rect x="{PAD}" y="150" width="{W - 2 * PAD}" height="14" rx="7"/></clipPath>',
           "</defs>",
           f'<rect x=".5" y=".5" width="{W - 1}" height="{H - 1}" rx="16" fill="{BG}" stroke="{LINE}"/>',
           f'<rect x=".5" y=".5" width="{W - 1}" height="{H - 1}" rx="16" fill="url(#glow)"/>']

    # header: icon, title, subtitle, overall percentage
    icon = base64.b64encode((ROOT / "docs/icon.png").read_bytes()).decode()
    out.append(f'<rect x="{PAD}" y="28" width="56" height="56" rx="12" fill="{PANEL}" stroke="{LINE}"/>')
    out.append(f'<image x="{PAD + 8}" y="36" width="40" height="40" style="image-rendering:pixelated" '
               f'href="data:image/png;base64,{icon}"/>')
    out.append(t(PAD + 72, 54, esc(DATA["title"]), 24, weight=700))
    out.append(t(PAD + 72, 78, esc(DATA["subtitle"]), 13, MUTED, font=MONO))
    whole = f"{OVERALL * 100:.1f}"
    out.append(f'<text x="{W - PAD}" y="66" font-family="{SANS}" fill="{TEXT}" text-anchor="end">'
               f'<tspan font-size="44" font-weight="800">{whole}</tspan>'
               f'<tspan font-size="22" font-weight="600" fill="{MUTED}" dx="2">%</tspan></text>')
    out.append(t(W - PAD, 88, "Ported", 13, MUTED, anchor="end"))

    # platform pills (left) and chips (right)
    x = PAD
    for p in DATA["platforms"]:
        w = text_width(p["label"], 12) + 26
        out.append(f'<rect x="{x}" y="106" width="{w:.1f}" height="26" rx="13" fill="none" '
                   f'stroke="{p["color"]}" stroke-width="1.5"/>')
        out.append(t(x + w / 2, 123, esc(p["label"]), 12, p["color"], 600, "middle"))
        if p.get("struck"):
            out.append(f'<line x1="{x + 11}" y1="119" x2="{x + w - 11:.1f}" y2="119" stroke="{p["color"]}" stroke-width="1.5"/>')
        x += w + 10
    x = W - PAD
    for c in reversed(DATA["chips"]):
        label = f'{c["icon"]}  {c["label"]}'
        w = text_width(label, 12) + 26
        x -= w
        accent = c.get("accent")
        fill = f'fill="{accent}" fill-opacity=".14"' if accent else f'fill="{PANEL}"'
        out.append(f'<rect x="{x:.1f}" y="106" width="{w:.1f}" height="26" rx="13" {fill}/>')
        out.append(t(x + w / 2, 123, esc(label), 12, accent or TEXT, 600, "middle"))
        x -= 10

    # segmented bar: segment width ~ subsystem weight, fill ~ subsystem progress
    gap, bar_w = 3, W - 2 * PAD
    avail = bar_w - gap * (len(SUBS) - 1)
    x = PAD
    out.append('<g clip-path="url(#barclip)">')
    for s in SUBS:
        w = avail * s["weight"] / TOTAL_WEIGHT
        out.append(f'<rect x="{x:.1f}" y="150" width="{w:.1f}" height="14" fill="{LINE}"/>')
        if s["progress"] > 0:
            out.append(f'<rect x="{x:.1f}" y="150" width="{max(w * s["progress"], 2):.1f}" height="14" fill="url(#bar)"/>')
        x += w + gap
    out.append("</g>")

    # legend, two rows
    per_row = (len(SUBS) + 1) // 2
    col = bar_w / per_row
    for i, s in enumerate(SUBS):
        cx, y = PAD + (i % per_row) * col, 196 + (i // per_row) * 24
        if s["progress"] >= 0.999:
            dot = f'<circle cx="{cx + 5:.1f}" cy="{y - 4}" r="5" fill="{DONE}"/>'
        elif s["progress"] > 0:
            dot = (f'<circle cx="{cx + 5:.1f}" cy="{y - 4}" r="7.5" fill="{ACTIVE}" fill-opacity=".25"/>'
                   f'<circle cx="{cx + 5:.1f}" cy="{y - 4}" r="4.5" fill="{ACTIVE}"/>')
        else:
            dot = f'<circle cx="{cx + 5:.1f}" cy="{y - 4}" r="4.5" fill="none" stroke="{MUTED}" stroke-width="1.5"/>'
        out.append(dot)
        out.append(f'<text x="{cx + 17:.1f}" y="{y}" font-family="{SANS}" font-size="12.5" fill="{TEXT}">'
                   f'{esc(s["short"])}<tspan fill="{MUTED}" dx="6">{pct(s["progress"])}</tspan></text>')

    out.append(f'<line x1="{PAD}" y1="240" x2="{W - PAD}" y2="240" stroke="{LINE}"/>')

    # metrics
    mgap = 32
    cw = (bar_w - mgap * (len(DATA["metrics"]) - 1)) / len(DATA["metrics"])
    for i, m in enumerate(DATA["metrics"]):
        x = PAD + i * (cw + mgap)
        out.append(t(x, 266, f'<tspan fill="{ACTIVE}">{esc(m["icon"])}</tspan>  {esc(m["label"])}', 13, weight=600))
        out.append(t(x + cw, 266, f'{m["done"]} / {m["total"]}', 13, MUTED, anchor="end", font=MONO))
        out.append(f'<rect x="{x:.1f}" y="278" width="{cw:.1f}" height="6" rx="3" fill="{LINE}"/>')
        if m["done"]:
            out.append(f'<rect x="{x:.1f}" y="278" width="{cw * m["done"] / m["total"]:.1f}" height="6" rx="3" fill="url(#mini)"/>')

    today = datetime.date.today().isoformat()
    out.append(t(PAD, H - 18, "Bar segments are sized by each subsystem's share of the original 1.12.2 code", 11, MUTED))
    out.append(t(W - PAD, H - 18, f"updated {today}", 11, MUTED, anchor="end", font=MONO))
    out.append("</svg>")
    return "\n".join(out) + "\n"


def readme_table():
    rows = ["| | Subsystem | Progress | Notes |", "|---|---|---|---|"]
    for s in SUBS:
        p = s["progress"]
        status = "✅" if p >= 0.999 else "🚧" if p > 0 else "⬜"
        filled = round(p * 10)
        bar = "█" * filled + "░" * (10 - filled)
        rows.append(f'| {status} | **{s["name"]}** | `{bar}` {pct(p)} | {s["notes"]} |')
    return (f"**Overall: {OVERALL * 100:.1f} % ported** "
            "(each subsystem weighted by its share of the original code).\n\n" + "\n".join(rows))


def main():
    (ROOT / "docs/progress.svg").write_text(svg(), encoding="utf-8")
    readme = ROOT / "README.md"
    text = readme.read_text(encoding="utf-8")
    new = re.sub(r"(<!-- progress:start -->\n).*?(<!-- progress:end -->)",
                 lambda m: m.group(1) + readme_table() + "\n" + m.group(2), text, flags=re.S)
    readme.write_text(new, encoding="utf-8")
    print(f"overall {OVERALL * 100:.1f}% -> docs/progress.svg, README.md")


if __name__ == "__main__":
    main()
