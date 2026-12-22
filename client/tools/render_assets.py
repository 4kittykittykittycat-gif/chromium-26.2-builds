#!/usr/bin/env python3
"""Render OneClient's UI assets into textures and fonts the game can load.

Minecraft's GUI has no SVG or TrueType support in Eaglercraft (TrueType needs native FreeType),
and font/GUI textures are sampled with nearest filtering. So everything is pre-rendered at the
exact physical pixel sizes the UI draws at:

* Inter Regular / Inter SemiBold / Outfit Bold as bitmap fonts at many pixel sizes
  (assets/minecraft/font/oneclient/*.json + textures/font/oneclient/*.png)
* anti-aliased rounded-corner masks (fill and 1px ring) for radii 1..48 px
* the UI icon set (OneClient's own SVG icons + line icons drawn here) at several sizes
* the OneClient logo at several sizes, the menu glow overlay and OneConfig theme thumbnails
* client/java/eagler/oneclient/gui/UiAssets.java with the font metrics and atlas layout

Run from the repo root:  python3 client/tools/render_assets.py
Needs rsvg-convert, Pillow with FreeType, and the Inter fonts (fonts-inter).
"""
import json
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile

from PIL import Image, ImageDraw, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRC = ROOT / "port/oneclient/src/main/resources/assets/oneclient/mainmenu"
THEMES_SRC = ROOT / "client/tools/themes"
RES = ROOT / "client/resources/assets/minecraft"
TEX = RES / "textures/oneclient"
FONT_TEX = RES / "textures/font/oneclient"
FONT_DEF = RES / "font/oneclient"
JAVA_OUT = ROOT / "client/java/eagler/oneclient/gui/UiAssets.java"

INTER_DIR = pathlib.Path("/usr/share/fonts/opentype/inter")
FONTS = {
    # id: (file, sizes in physical px)
    "inter": (INTER_DIR / "Inter-Regular.otf", [7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 24, 26, 28, 32, 36, 40, 48]),
    "inter_semibold": (INTER_DIR / "Inter-SemiBold.otf", [7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 24, 26, 28, 32, 36, 40, 48]),
    "outfit": (SRC / "font/Outfit-Bold.ttf", [10, 12, 14, 16, 18, 20, 24, 28, 32, 36, 40, 48, 56, 64, 72, 80, 96]),
}
CODEPOINTS = list(range(32, 127)) + list(range(160, 256)) + [0x2022, 0x2026, 0x2190, 0x2192, 0x2191, 0x2193, 0x2713, 0x2014, 0x2013, 0x201C, 0x201D, 0x2018, 0x2019]

ICON_SIZES = [10, 12, 14, 16, 18, 20, 24, 28, 32, 40, 48, 56, 64]
LOGO_SIZES = [12, 16, 20, 24, 28, 32, 40, 48, 56, 64, 72, 88, 96, 112, 128, 144, 176, 200]
MAX_RADIUS = 48
MOD_ICON_SRC = ROOT / "client/tools/mod_icons"
MOD_ICON_SIZES = [16, 20, 24, 28, 32, 40, 48, 56, 64]

# 24x24 line icons, stroke drawn in white (Untitled UI style like OneClient's own)
S = 'fill="none" stroke="white" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"'
LINE_ICONS = {
    "grid": f'<g {S}><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></g>',
    "layout": f'<g {S}><rect x="3" y="3" width="18" height="18" rx="2.5"/><path d="M3 9h18M9 21V9"/></g>',
    "sword": f'<g {S}><path d="M14.5 17.5 3 6V3h3l11.5 11.5"/><path d="m13 19 6-6M16 16l4 4M19 21l2-2"/></g>',
    "sparkle": f'<g {S}><path d="M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z"/><path d="M19 15l.8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8z"/></g>',
    "eye": f'<g {S}><path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></g>',
    "tool": f'<g {S}><path d="M14.7 6.3a4 4 0 0 0 5 5L22 13.6l-2 2-2.3-2.3a4 4 0 0 1-5-5L10.4 6 6 10.4l2.3 2.3-6 6a1.4 1.4 0 0 0 2 2l6-6 2.3 2.3"/></g>',
    "users": f'<g {S}><circle cx="9" cy="8" r="4"/><path d="M2 21v-1a6 6 0 0 1 6-6h2a6 6 0 0 1 6 6v1"/><path d="M16 3.1a4 4 0 0 1 0 7.8M22 21v-1a6 6 0 0 0-4-5.6"/></g>',
    "user": f'<g {S}><circle cx="12" cy="8" r="4"/><path d="M4 21v-1a7 7 0 0 1 7-7h2a7 7 0 0 1 7 7v1"/></g>',
    "palette": f'<g {S}><path d="M12 22a10 10 0 1 1 10-10c0 2.8-2.2 4-4 4h-1.5a2 2 0 0 0-1.5 3.3c.4.5.5 1 .5 1.4 0 .8-.7 1.3-1.5 1.3z"/><circle cx="7.5" cy="11" r="1"/><circle cx="10" cy="7" r="1"/><circle cx="15" cy="7" r="1"/></g>',
    "move": f'<g {S}><path d="M5 9l-3 3 3 3M9 5l3-3 3 3M15 19l-3 3-3-3M19 9l3 3-3 3M2 12h20M12 2v20"/></g>',
    "x": f'<g {S}><path d="M18 6 6 18M6 6l12 12"/></g>',
    "search": f'<g {S}><circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/></g>',
    "chevron_left": f'<g {S}><path d="m15 18-6-6 6-6"/></g>',
    "chevron_right": f'<g {S}><path d="m9 18 6-6-6-6"/></g>',
    "chevron_down": f'<g {S}><path d="m6 9 6 6 6-6"/></g>',
    "gear": f'<g {S}><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></g>',
    "star": f'<g {S}><path d="m12 2 3.1 6.3 6.9 1-5 4.9 1.2 6.8L12 17.8 5.8 21l1.2-6.8-5-4.9 6.9-1z"/></g>',
    "star_fill": '<path fill="white" d="m12 2 3.1 6.3 6.9 1-5 4.9 1.2 6.8L12 17.8 5.8 21l1.2-6.8-5-4.9 6.9-1z"/>',
    "check": f'<g {S}><path d="M20 6 9 17l-5-5"/></g>',
    "plus": f'<g {S}><path d="M12 5v14M5 12h14"/></g>',
    "trash": f'<g {S}><path d="M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/></g>',
    "copy": f'<g {S}><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></g>',
    "edit": f'<g {S}><path d="M12 20h9M16.5 3.5a2.1 2.1 0 1 1 3 3L7 19l-4 1 1-4z"/></g>',
    "download": f'<g {S}><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3"/></g>',
    "refresh": f'<g {S}><path d="M21 12a9 9 0 1 1-2.6-6.4L21 8M21 3v5h-5"/></g>',
    "home": f'<g {S}><path d="M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/></g>',
    "pause": f'<g {S}><rect x="6" y="4" width="4" height="16" rx="1"/><rect x="14" y="4" width="4" height="16" rx="1"/></g>',
    "anchor": f'<g {S}><circle cx="12" cy="5" r="3"/><path d="M12 8v14M5 12H2a10 10 0 0 0 20 0h-3"/></g>',
    "magnet": f'<g {S}><path d="M6 15V7a6 6 0 0 1 12 0v8a6 6 0 0 1-12 0zM6 9h4M14 9h4"/></g>',
    "info": f'<g {S}><circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/></g>',
}
# OneClient's own 27x27 icons
SVG_ICONS = {
    "singleplayer": "user-01.svg",
    "multiplayer": "users-01.svg",
    "globe": "globe-01.svg",
    "settings": "settings-02.svg",
    "mods": "settings-04.svg",
    "close": "x-close.svg",
    "fullscreen": "maximize-02.svg",
    "vanilla": "minecraft-block.svg",
    "oneclient": "footer-logo.svg",
}


def svg_text_for_size(text: str, size: int) -> str:
    text = re.sub(r"var\(--[a-z0-9-]+,\s*([^)]+)\)", r"\1", text)
    return text.replace('width="100%"', f'width="{size}"').replace('height="100%"', f'height="{size}"')


def rasterize(svg: str, w: int, h: int) -> Image.Image:
    with tempfile.TemporaryDirectory() as d:
        src = pathlib.Path(d) / "i.svg"
        out = pathlib.Path(d) / "o.png"
        src.write_text(svg, encoding="utf-8")
        subprocess.run(["rsvg-convert", "-w", str(w), "-h", str(h), "-o", str(out), str(src)], check=True)
        img = Image.open(out).convert("RGBA")
        img.load()
        return img


def whiten(img: Image.Image) -> Image.Image:
    out = Image.new("RGBA", img.size, (255, 255, 255, 255))
    out.putalpha(img.getchannel("A"))
    return out


# --------------------------------------------------------------------------- fonts

def build_font(fid: str, path: pathlib.Path, size: int):
    font = ImageFont.truetype(str(path), size)
    ascent, descent = font.getmetrics()
    line_h = ascent + descent
    notdef = bytes(font.getmask("\uffff"))
    glyphs = []
    for cp in CODEPOINTS:
        ch = chr(cp)
        if cp != 32 and cp != 160:
            mask = font.getmask(ch)
            if mask.getbbox() is None or bytes(mask) == notdef:
                continue
        glyphs.append(ch)
    advances = [max(1, round(font.getlength(ch))) for ch in glyphs]
    cell_w = max(advances) + 4
    cell_h = line_h + 1
    cols = 16
    rows = (len(glyphs) + cols - 1) // cols
    atlas = Image.new("RGBA", (cols * cell_w, rows * cell_h), (255, 255, 255, 0))
    draw = ImageDraw.Draw(atlas)
    grid = []
    for i, ch in enumerate(glyphs):
        cx = (i % cols) * cell_w
        cy = (i // cols) * cell_h
        if i % cols == 0:
            grid.append([])
        grid[-1].append(ch)
        # Draw into a cell-sized image so overhangs (the tail of "j" reaches left) are clipped
        # to this cell instead of bleeding into the neighbour, which would make Minecraft
        # measure the neighbour ("i") as wider than it is.
        cell = Image.new("RGBA", (cell_w, cell_h), (255, 255, 255, 0))
        ImageDraw.Draw(cell).text((0, ascent), ch, font=font, fill=(255, 255, 255, 255), anchor="ls")
        atlas.alpha_composite(cell, (cx, cy))
        # Minecraft measures a bitmap glyph by its rightmost visible pixel and adds 1, so a
        # near-invisible pixel at advance-2 gives each glyph its real advance (incl. spaces).
        adv = advances[i]
        if adv >= 2:
            x = cx + adv - 2
            y = cy + cell_h - 1
            r, g, b, a = atlas.getpixel((x, y))
            if a == 0:
                atlas.putpixel((x, y), (255, 255, 255, 1))
    for row in grid:
        while len(row) < cols:
            row.append("\u0000")
    name = f"{fid}_{size}"
    atlas.save(FONT_TEX / f"{name}.png", optimize=True)
    definition = {"providers": [{
        "type": "bitmap",
        "file": f"minecraft:font/oneclient/{name}.png",
        "height": cell_h,
        "ascent": 7,
        "chars": ["".join(r) for r in grid],
    }]}
    (FONT_DEF / f"{name}.json").write_text(json.dumps(definition, ensure_ascii=False), encoding="utf-8")
    return line_h, ascent


# --------------------------------------------------------------------------- corners

def coverage(px: int, py: int, n: int, inner: float, outer: float) -> float:
    # pixel (px,py) inside an n x n top-left corner cell; circle centre at (n, n)
    sub = 6
    hit = 0
    for sy in range(sub):
        for sx in range(sub):
            x = px + (sx + 0.5) / sub
            y = py + (sy + 0.5) / sub
            d = ((x - n) ** 2 + (y - n) ** 2) ** 0.5
            if inner <= d <= outer:
                hit += 1
    return hit / (sub * sub)


def build_corners():
    total_w = MAX_RADIUS * (MAX_RADIUS + 1) // 2
    for kind in ("fill", "ring"):
        img = Image.new("RGBA", (total_w, MAX_RADIUS * 4), (255, 255, 255, 0))
        for n in range(1, MAX_RADIUS + 1):
            ox = n * (n - 1) // 2
            inner = 0.0 if kind == "fill" else max(0.0, n - 1.0)
            tl = [[0] * n for _ in range(n)]
            for y in range(n):
                for x in range(n):
                    tl[y][x] = int(round(255 * coverage(x, y, n, inner, float(n))))
            for o in range(4):  # 0 TL, 1 TR, 2 BL, 3 BR
                for y in range(n):
                    for x in range(n):
                        sx = x if o in (0, 2) else n - 1 - x
                        sy = y if o in (0, 1) else n - 1 - y
                        a = tl[sy][sx]
                        if a:
                            img.putpixel((ox + x, o * MAX_RADIUS + y), (255, 255, 255, a))
        img.save(TEX / f"corners_{kind}.png", optimize=True)


# --------------------------------------------------------------------------- icons, logo, overlay

def icon_sources():
    out = {}
    for name, body in LINE_ICONS.items():
        out[name] = lambda s, body=body: f'<svg xmlns="http://www.w3.org/2000/svg" width="{s}" height="{s}" viewBox="0 0 24 24">{body}</svg>'
    for name, file in SVG_ICONS.items():
        text = (SRC / file).read_text(encoding="utf-8")
        out[name] = lambda s, text=text: svg_text_for_size(text, s)
    return out


def build_icons():
    sources = icon_sources()
    names = list(sources)
    for size in ICON_SIZES:
        atlas = Image.new("RGBA", (len(names) * size, size), (0, 0, 0, 0))
        for i, name in enumerate(names):
            # small icons: draw at 2x then downsample for cleaner strokes
            hi = rasterize(sources[name](size * 2), size * 2, size * 2).resize((size, size), Image.LANCZOS)
            atlas.alpha_composite(whiten(hi), (i * size, 0))
        atlas.save(TEX / f"icons_{size}.png", optimize=True)
    return names


def build_logos():
    text = (SRC / "logo.svg").read_text(encoding="utf-8")
    for size in LOGO_SIZES:
        img = whiten(rasterize(svg_text_for_size(text, size * 2), size * 2, size * 2).resize((size, size), Image.LANCZOS))
        img.save(TEX / f"logo_{size}.png", optimize=True)


def build_overlay():
    """Port of MenuBackgroundPass: flat tint, bottom gradient and four soft blue glows."""
    w, h = 640, 360
    img = Image.new("RGBA", (w, h), (0x11, 0x17, 0x1C, int(255 * 0.10)))
    grad = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    for y in range(h):
        t = y / (h - 1)
        a = 0.0 if t <= 0.199 else min(1.0, (t - 0.199) / (0.960 - 0.199)) * 0.25
        gd.line([(0, y), (w, y)], fill=(0x10, 0x16, 0x1B, int(255 * a)))
    img = Image.alpha_composite(img, grad)
    for ax, ay, rf, alpha in [(0.177, -0.080, 0.401, 0.15), (-0.117, 1.023, 0.401, 0.15), (1.024, 0.190, 0.322, 0.10), (0.699, 1.119, 0.295, 0.10)]:
        layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        px = layer.load()
        cx, cy, r = w * ax, h * ay, w * rf
        for y in range(h):
            for x in range(w):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 / r
                if d < 1.0:
                    s = 1.0 - d
                    px[x, y] = (0x18, 0x78, 0xF1, int(255 * alpha * s * s * (3 - 2 * s)))
        img = Image.alpha_composite(img, layer)
    img.save(TEX / "menu_overlay.png", optimize=True)


THEMES = ["polyfrosted-dark", "polyfrosted-light", "catppuccin-latte", "catppuccin-frappe", "catppuccin-macchiato", "catppuccin-mocha", "nord", "nord-light"]


def build_theme_thumbs():
    for t in THEMES:
        svg = (THEMES_SRC / f"{t}.svg").read_text(encoding="utf-8")
        rasterize(svg, 168, 108).save(TEX / f"theme_{t.replace('-', '_')}.png", optimize=True)


def card_glow():
    """Radial highlight used on mod cards (OneConfig's modCard radial gradient)."""
    w, h = 128, 128
    img = Image.new("RGBA", (w, h), (255, 255, 255, 0))
    px = img.load()
    for y in range(h):
        for x in range(w):
            d = (((x + 0.5) / w - 0.5) ** 2 + ((y + 0.5) / h - 0.5) ** 2) ** 0.5 / 0.7071
            px[x, y] = (255, 255, 255, int(255 * min(1.0, d)))
    img.save(TEX / "card_glow.png", optimize=True)


def build_mod_icons():
    """Atlases of mod icons (client/tools/mod_icons/<module id>.png), one row per size."""
    files = sorted(MOD_ICON_SRC.glob("*.png")) if MOD_ICON_SRC.is_dir() else []
    ids = [f.stem for f in files]
    if not ids:
        return [], []
    for size in MOD_ICON_SIZES:
        atlas = Image.new("RGBA", (len(ids) * size, size), (0, 0, 0, 0))
        for i, f in enumerate(files):
            im = Image.open(f).convert("RGBA").resize((size, size), Image.LANCZOS)
            atlas.alpha_composite(im, (i * size, 0))
        atlas.save(TEX / f"mod_icons_{size}.png", optimize=True)
    return ids, MOD_ICON_SIZES


# --------------------------------------------------------------------------- java

def write_java(font_metrics, icon_names, mod_ids, mod_sizes):
    lines = []
    lines.append("package eagler.oneclient.gui;")
    lines.append("")
    lines.append("/** Generated by client/tools/render_assets.py. Do not edit. */")
    lines.append("final class UiAssets {")
    lines.append("   private UiAssets() {")
    lines.append("   }")
    lines.append("")
    for fid, rows in font_metrics.items():
        sizes = ", ".join(str(s) for s, _, _ in rows)
        heights = ", ".join(str(h) for _, h, _ in rows)
        ascents = ", ".join(str(a) for _, _, a in rows)
        up = fid.upper()
        lines.append(f"   static final int[] {up}_SIZES = {{{sizes}}};")
        lines.append(f"   static final int[] {up}_LINE = {{{heights}}};")
        lines.append(f"   static final int[] {up}_ASCENT = {{{ascents}}};")
    lines.append(f"   static final int[] ICON_SIZES = {{{', '.join(map(str, ICON_SIZES))}}};")
    lines.append(f"   static final int[] LOGO_SIZES = {{{', '.join(map(str, LOGO_SIZES))}}};")
    lines.append(f"   static final int ICON_COUNT = {len(icon_names)};")
    lines.append(f"   static final int MAX_RADIUS = {MAX_RADIUS};")
    lines.append("   static final String[] MOD_ICON_IDS = {" + ", ".join('"' + i + '"' for i in mod_ids) + "};")
    lines.append("   static final int[] MOD_ICON_SIZES = {" + ", ".join(map(str, mod_sizes)) + "};")
    lines.append("")
    for i, n in enumerate(icon_names):
        lines.append(f"   static final int ICON_{n.upper()} = {i};")
    lines.append("}")
    JAVA_OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main() -> int:
    for d in (TEX, FONT_TEX, FONT_DEF):
        if d.exists():
            shutil.rmtree(d)
        d.mkdir(parents=True)
    metrics = {}
    for fid, (path, sizes) in FONTS.items():
        rows = []
        for s in sizes:
            line_h, asc = build_font(fid, path, s)
            rows.append((s, line_h + 1, asc))
        metrics[fid] = rows
    build_corners()
    names = build_icons()
    build_logos()
    build_overlay()
    build_theme_thumbs()
    card_glow()
    Image.new("RGBA", (1, 1), (255, 255, 255, 255)).save(TEX / "white.png")
    sat = Image.new("RGBA", (18, 9), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sat)
    sd.rectangle([0, 0, 8, 8], outline=(255, 200, 40, 255))
    sd.rectangle([9, 0, 13, 8], outline=(255, 200, 40, 255))
    sat.save(TEX / "appleskin.png")
    mod_ids, mod_sizes = build_mod_icons()
    write_java(metrics, names, mod_ids, mod_sizes)
    total = sum(p.stat().st_size for p in RES.rglob("*") if p.is_file())
    count = sum(1 for p in RES.rglob("*") if p.is_file())
    print(f"{count} asset files, {total / 1024:.0f} KiB; {len(names)} icons")
    return 0


if __name__ == "__main__":
    sys.exit(main())
