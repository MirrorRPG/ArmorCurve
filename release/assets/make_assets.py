"""Generate the Armor Curve storefront art from the real curve math.

Run from the repo root:
    python release/assets/make_assets.py

Sources of truth:
  src/main/resources/icon.png                 - the mod icon
  src/main/java/.../ArmorCurveMath.java       - the curve formula replicated below

Output: release/assets/out/*.png (store icon, two 1920x1080 gallery slides).
"""

from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
ICON = ROOT / "src" / "main" / "resources" / "icon.png"
OUT = Path(__file__).resolve().parent / "out"
OUT.mkdir(parents=True, exist_ok=True)

FONT_DIR = Path("C:/Windows/Fonts")
FONT_BOLD = FONT_DIR / "segoeuib.ttf"
FONT_SEMI = FONT_DIR / "bahnschrift.ttf"
FONT_REG = FONT_DIR / "segoeui.ttf"

INK_DEEP = (13, 11, 9)
INK_WARM = (36, 28, 22)
GOLD = (217, 167, 74)
GOLD_SOFT = (232, 192, 106)
CREAM = (242, 233, 220)
MUTED = (138, 127, 114)
BORDER = (58, 47, 37)
VANILLA = (110, 106, 99)
GREEN = (123, 216, 143)


def font(path: Path, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(path), size)


def radial_backdrop(w: int, h: int, inner=INK_WARM, outer=INK_DEEP) -> Image.Image:
    """RGB radial gradient. ImageDraw on RGBA would overwrite alpha, so draw in RGB."""
    img = Image.new("RGB", (w, h), outer)
    px = img.load()
    cx, cy = w / 2, h / 2
    max_d = math.hypot(cx, cy)
    for y in range(h):
        dy = y - cy
        for x in range(w):
            t = min(1.0, math.hypot(x - cx, dy) / max_d * 1.2)
            t = t * t * (3 - 2 * t)
            px[x, y] = (
                int(inner[0] + (outer[0] - inner[0]) * t),
                int(inner[1] + (outer[1] - inner[1]) * t),
                int(inner[2] + (outer[2] - inner[2]) * t),
            )
    return img


def grain(img: Image.Image, amount: int = 5) -> Image.Image:
    noise = Image.effect_noise(img.size, 16).convert("L").point(lambda v: v // 5)
    return Image.blend(img, Image.merge("RGB", (noise, noise, noise)), amount / 100)


def backdrop(w: int, h: int) -> Image.Image:
    return grain(radial_backdrop(w, h), 5).convert("RGBA")


def curve(knee: float, dr_at_knee: float, asymptote: float, softness: float):
    if softness <= 0.0:
        if dr_at_knee <= 0.0:
            softness = max(0.01, knee)
        else:
            softness = max(0.01, (asymptote - dr_at_knee) * knee / dr_at_knee)

    def dr(armor: float) -> float:
        armor = max(0.0, armor)
        if armor <= knee:
            return dr_at_knee * armor / knee
        excess = armor - knee
        return dr_at_knee + (asymptote - dr_at_knee) * excess / (excess + softness)

    return dr


def vanilla(armor: float) -> float:
    return min(max(0.0, armor), 20.0) / 25.0


VANILLA_CURVE = curve(20.0, 0.80, 0.80, 0.0)
RPG_CURVE = curve(30.0, 0.80, 0.95, 0.0)
CUSTOM_CURVE = curve(20.0, 0.60, 0.98, 18.0)


def draw_graph(draw: ImageDraw.ImageDraw, box: tuple[int, int, int, int],
               curves: list[tuple[object, tuple[int, int, int], bool]],
               view_max: float = 60.0, label_knee: float | None = None,
               asymptote: float | None = None) -> None:
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    draw.rounded_rectangle((x0 - 34, y0 - 34, x1 + 34, y1 + 46), radius=16,
                           fill=(22, 17, 13), outline=BORDER, width=2)
    for armor in range(0, int(view_max) + 1, 10):
        px = x0 + round(armor / view_max * w)
        draw.line((px, y0, px, y1), fill=(50, 42, 35), width=1)
    for pct in range(0, 101, 20):
        py = y1 - round(pct / 100.0 * h)
        draw.line((x0, py, x1, py), fill=(50, 42, 35), width=1)
        draw.text((x0 - 64, py - 12), f"{pct}%", font=font(FONT_REG, 22), fill=MUTED)
    draw.line((x0, y1, x1, y1), fill=(94, 75, 56), width=2)
    draw.line((x0, y0, x0, y1), fill=(94, 75, 56), width=2)
    for armor in range(0, int(view_max) + 1, 10):
        px = x0 + round(armor / view_max * w)
        draw.text((px - 12, y1 + 10), str(armor), font=font(FONT_REG, 22), fill=MUTED)
    draw.text((x0 + w // 2 - 34, y1 + 44), "armor", font=font(FONT_REG, 24), fill=MUTED)

    for fn, color, fill in curves:
        if fill:
            poly = [(x0, y1)]
            for px in range(x0, x1 + 1, 3):
                armor = (px - x0) / w * view_max
                py = y1 - round(fn(armor) * h)
                poly.append((px, py))
            poly.append((x1, y1))
            overlay = Image.new("RGBA", draw._image.size, (0, 0, 0, 0))
            ImageDraw.Draw(overlay).polygon(poly, fill=(color[0], color[1], color[2], 34))
            draw._image.alpha_composite(overlay)
        pts = []
        for px in range(x0, x1 + 1, 2):
            armor = (px - x0) / w * view_max
            py = y1 - round(fn(armor) * h)
            pts.append((px, py))
        draw.line(pts, fill=color, width=5 if fill else 3, joint="curve")

    if label_knee is not None and label_knee <= view_max:
        px = x0 + round(label_knee / view_max * w)
        for py in range(y0, y1, 12):
            draw.line((px, py, px, min(py + 6, y1)), fill=(120, 82, 72), width=2)
        draw.text((px + 12, y0 + 8), f"knee {int(label_knee)}", font=font(FONT_SEMI, 24),
                  fill=(176, 120, 106))
    if asymptote is not None and asymptote > 0.81:
        py = y1 - round(asymptote * h)
        for px in range(x0, x1, 16):
            draw.line((px, py, min(px + 8, x1), py), fill=(96, 88, 78), width=2)
        draw.text((x1 - 84, py - 34), f"{round(asymptote * 100)}%", font=font(FONT_SEMI, 24),
                  fill=MUTED)


def make_store_icon() -> None:
    icon = Image.open(ICON).convert("RGB").resize((512, 512), Image.NEAREST)
    icon.save(OUT / "icon_512.png", optimize=True)


def badge(draw: ImageDraw.ImageDraw, x: int, y: int, label: str) -> int:
    f = font(FONT_SEMI, 26)
    tw = draw.textlength(label, font=f)
    draw.rounded_rectangle((x, y, x + tw + 44, y + 52), radius=26,
                           outline=(110, 86, 44), width=2)
    draw.text((x + 22, y + 11), label, font=f, fill=CREAM)
    return int(x + tw + 44 + 18)


def make_gallery_hero() -> None:
    w, h = 1920, 1080
    canvas = backdrop(w, h)
    d = ImageDraw.Draw(canvas)

    icon = Image.open(ICON).convert("RGBA").resize((132, 132), Image.NEAREST)
    canvas.alpha_composite(icon, (96, 74))
    d = ImageDraw.Draw(canvas)
    d.text((258, 78), "ARMOR CURVE", font=font(FONT_BOLD, 78), fill=CREAM)
    d.text((260, 178), "Armor past the vanilla cap should still matter.",
           font=font(FONT_SEMI, 32), fill=GOLD_SOFT)
    d.line((96, 244, 1824, 244), fill=(82, 64, 36), width=2)

    draw_graph(d, (980, 340, 1730, 830),
               [(VANILLA_CURVE, VANILLA, False), (RPG_CURVE, GOLD, True)],
               view_max=60.0, label_knee=30.0, asymptote=0.95)
    d.line((980, 916, 1030, 916), fill=VANILLA, width=4)
    d.text((1042, 902), "vanilla", font=font(FONT_REG, 25), fill=MUTED)
    d.line((1180, 916, 1230, 916), fill=GOLD, width=5)
    d.text((1242, 902), "RPG preset", font=font(FONT_REG, 25), fill=CREAM)

    lines = [
        ("One curve over the whole range", "Vanilla armor reduction stops at a flat clamp."),
        ("Linear knee, then a soft tail", "Knee, reduction at knee, asymptote and softness."),
        ("In-game editor, live graph", "Draft against the vanilla reference; writes on Apply."),
        ("Off by default", "Vanilla math stays untouched until you switch it on."),
    ]
    y = 310
    for head, sub in lines:
        d.ellipse((100, y + 10, 114, y + 24), fill=GOLD)
        d.text((134, y), head, font=font(FONT_SEMI, 31), fill=CREAM)
        d.text((134, y + 40), sub, font=font(FONT_REG, 24), fill=MUTED)
        y += 116

    bx = 96
    for label in ["NeoForge", "Server-side logic", "Optional client editor", "Config sync"]:
        bx = badge(d, bx, 946, label)
    canvas.convert("RGB").save(OUT / "gallery_1_hero_1920x1080.png", optimize=True)


def make_gallery_presets() -> None:
    w, h = 1920, 1080
    canvas = backdrop(w, h)
    d = ImageDraw.Draw(canvas)
    d.text((96, 74), "Tune the whole progression", font=font(FONT_BOLD, 62), fill=CREAM)
    d.text((98, 154), "Presets for a known shape, custom sliders for every number.",
           font=font(FONT_REG, 30), fill=GOLD_SOFT)

    panels = [
        ("VANILLA", "Knee 20, flat at 80%.\nIdentical to vanilla.", VANILLA_CURVE, VANILLA),
        ("RPG", "Linear to 30, soft tail\ntoward 95%.", RPG_CURVE, GOLD),
        ("CUSTOM", "Knee 20, 60% at knee,\ntail toward 98%.", CUSTOM_CURVE, GREEN),
    ]
    x = 180
    for name, sub, fn, color in panels:
        draw_graph(d, (x, 340, x + 420, 780), [(fn, color, True)], view_max=60.0)
        d.text((x, 866), name, font=font(FONT_BOLD, 36), fill=color)
        d.multiline_text((x, 916), sub, font=font(FONT_REG, 24), fill=MUTED, spacing=8)
        x += 560
    canvas.convert("RGB").save(OUT / "gallery_2_presets_1920x1080.png", optimize=True)


def main() -> None:
    make_store_icon()
    make_gallery_hero()
    make_gallery_presets()
    print("wrote", ", ".join(sorted(p.name for p in OUT.glob("*.png"))))


if __name__ == "__main__":
    main()
