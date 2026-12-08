#!/usr/bin/env python3
"""Build the Nagham launcher icon from the temporary icon artwork.

    python3 scripts/build_icon.py

The artwork is one flat image: the نغم wordmark in orange on a near-black ground with
two soft swirls. Android needs it split into layers, so this script pulls the wordmark
out as an alpha layer, inpaints the ground where it was, and writes:

  * an adaptive icon (background, foreground, monochrome) at five densities
  * the legacy square and round icons at five densities
  * a 512px Play Store icon

The wordmark sits inside the 66dp safe zone of the 108dp adaptive canvas, so no launcher
mask clips it. Re-run after replacing assets/icon/icon-source.jpg.
"""

from __future__ import annotations

import pathlib

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "assets" / "icon" / "icon-source.jpg"
RES = ROOT / "app" / "src" / "main" / "res"

LAYER_DP = 108        # adaptive icon layer size
SAFE_DP = 66          # diameter of the visible area a launcher may crop to
GLYPH_DP = 56         # width the wordmark takes inside that safe zone

DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
LEGACY_PX = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

GROUND = (12, 10, 8)  # sampled from the artwork, used for the inpaint and as the XML colour


def wordmark_alpha(rgb: np.ndarray) -> np.ndarray:
    """Alpha for the orange wordmark, from how far each pixel leans orange."""
    f = rgb.astype(np.float32)
    orangeness = (f[..., 0] - f[..., 2]) / 255.0
    alpha = np.clip((orangeness - 0.22) / 0.30, 0.0, 1.0)
    # the swirls are dark brown; keep only pixels that are also bright enough
    brightness = f.max(axis=2) / 255.0
    alpha *= np.clip((brightness - 0.45) / 0.25, 0.0, 1.0)
    return alpha


def build() -> None:
    art = Image.open(SRC).convert("RGB")
    side = art.width
    rgb = np.asarray(art)

    alpha = wordmark_alpha(rgb)
    mask = alpha > 0.35
    ys, xs = np.where(mask)
    box = (int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1)

    core = alpha > 0.95
    glyph_colour = tuple(int(v) for v in np.median(rgb[core], axis=0))

    # --- background: the ground with the wordmark painted out -----------------
    # The glyph is flat orange on a near-black ground, so paint a dilated glyph
    # mask with the ground colour, blur the result hard, and blend it back in
    # under a feathered mask. The swirls are wide and soft, so they survive it.
    any_glyph = alpha > 0.02
    m = Image.fromarray((any_glyph * 255).astype(np.uint8))
    for _ in range(10):
        m = m.filter(ImageFilter.MaxFilter(9))
    grown = np.asarray(m) > 0
    flat = rgb.astype(np.float32)
    flat[grown] = np.array(GROUND, dtype=np.float32)
    soft = np.asarray(
        Image.fromarray(flat.astype(np.uint8)).filter(ImageFilter.GaussianBlur(side / 25))
    ).astype(np.float32)
    feather = (np.asarray(m.filter(ImageFilter.GaussianBlur(side / 60))).astype(np.float32) / 255.0)[..., None]
    painted = (soft * feather + rgb * (1.0 - feather)).clip(0, 255).astype(np.uint8)
    background = Image.fromarray(painted)

    # --- foreground: the wordmark alone, flat colour, clean edges -------------
    glyph = Image.new("RGBA", (side, side), glyph_colour + (0,))
    glyph.putalpha(Image.fromarray((alpha * 255).astype(np.uint8)))
    glyph = glyph.crop(box)

    # --- monochrome layer (Android 13 themed icons) --------------------------
    mono = Image.new("RGBA", glyph.size, (255, 255, 255, 0))
    mono.putalpha(glyph.getchannel("A"))

    def layer(source: Image.Image, px: int) -> Image.Image:
        """Place a glyph on a transparent 108dp canvas, centred, at px size."""
        canvas = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        target_w = round(GLYPH_DP / LAYER_DP * px)
        target_h = round(source.height * target_w / source.width)
        g = source.resize((target_w, target_h), Image.LANCZOS)
        canvas.alpha_composite(g, ((px - target_w) // 2, (px - target_h) // 2))
        return canvas

    for name, scale in DENSITIES.items():
        px = round(LAYER_DP * scale)
        d = RES / f"mipmap-{name}"
        d.mkdir(parents=True, exist_ok=True)
        layer(glyph, px).save(d / "ic_launcher_foreground.png")
        layer(mono, px).save(d / "ic_launcher_monochrome.png")
        background.resize((px, px), Image.LANCZOS).save(d / "ic_launcher_background.png")

        # legacy icons: the artwork as it is, square and round
        lpx = LEGACY_PX[name]
        square = art.resize((lpx, lpx), Image.LANCZOS)
        square.save(d / "ic_launcher.png")
        big = art.resize((lpx * 4, lpx * 4), Image.LANCZOS)
        cm = Image.new("L", (lpx * 4, lpx * 4), 0)
        ImageDraw.Draw(cm).ellipse((0, 0, lpx * 4 - 1, lpx * 4 - 1), fill=255)
        rnd = Image.new("RGBA", (lpx * 4, lpx * 4), (0, 0, 0, 0))
        rnd.paste(big, (0, 0), cm)
        rnd.resize((lpx, lpx), Image.LANCZOS).save(d / "ic_launcher_round.png")

    # --- the adaptive icon XML ------------------------------------------------
    anydpi = RES / "mipmap-anydpi-v26"
    anydpi.mkdir(parents=True, exist_ok=True)
    xml = """<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by scripts/build_icon.py from assets/icon/icon-source.jpg. -->
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />
</adaptive-icon>
"""
    (anydpi / "ic_launcher.xml").write_text(xml, encoding="utf-8")
    (anydpi / "ic_launcher_round.xml").write_text(xml, encoding="utf-8")

    values = RES / "values" / "ic_launcher_background.xml"
    values.write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<resources>\n"
        f'    <color name="ic_launcher_background">#{GROUND[0]:02X}{GROUND[1]:02X}{GROUND[2]:02X}</color>\n'
        "</resources>\n",
        encoding="utf-8",
    )

    # --- Play Store icon ------------------------------------------------------
    art.resize((512, 512), Image.LANCZOS).save(RES.parent / "ic_launcher-playstore.png")

    # --- a preview to check by eye -------------------------------------------
    px = 432
    preview = Image.new("RGB", (px * 3 + 80, px + 170), (235, 235, 237))
    bg = background.resize((px, px), Image.LANCZOS).convert("RGBA")
    fg = layer(glyph, px)
    bg.alpha_composite(fg)
    d = round(SAFE_DP / LAYER_DP * px)
    off = (px - d) // 2
    checker = bg.copy()
    ImageDraw.Draw(checker).ellipse((off, off, off + d, off + d), outline=(255, 0, 0, 255), width=3)
    preview.paste(bg.convert("RGB"), (20, 40))
    preview.paste(checker.convert("RGB"), (px + 40, 40))
    rnd = Image.open(RES / "mipmap-xxxhdpi" / "ic_launcher_round.png").resize((px, px), Image.LANCZOS)
    preview.paste(rnd.convert("RGB"), (px * 2 + 60, 40))
    # the same icon as a launcher would show it, at real sizes
    x = 24
    for size in (192, 144, 96, 72, 48):
        small = background.resize((size, size), Image.LANCZOS).convert("RGBA")
        small.alpha_composite(layer(glyph, size))
        preview.paste(small.convert("RGB"), (x, px + 70))
        x += size + 18
    preview.save("/tmp/icon-preview.png")

    print(f"source {side}px, wordmark box {box}, colour #%02X%02X%02X" % glyph_colour)
    print("wrote adaptive, legacy, monochrome and Play Store icons; preview at /tmp/icon-preview.png")


if __name__ == "__main__":
    build()
