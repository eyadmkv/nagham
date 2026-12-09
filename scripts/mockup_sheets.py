#!/usr/bin/env python3
"""Build the side-by-side mockup sheets for a release.

Every screen is compared against its LATEST mockup, not the first one drawn: a screen that
was redesigned has a later frame in mockups/screens/ and comparing to the superseded frame
invents drift that was already decided against. Renders come from the screenshot harness
(`:app:testDebugUnitTest --tests '*ScreenshotTest*'`, output app/build/screens/).

Usage: python3 scripts/mockup_sheets.py [--out DIR]
Writes DIR/pass-N.png (five screens per sheet, mockup left, build right) and prints the
per-screen pixel difference, worst first, so the screens worth opening come first.
"""
import argparse
import os
from PIL import Image, ImageDraw, ImageFont

# (label, latest mockup, render from the screenshot harness)
PAIRS = [
    ("Home", "mockups/screens/39-home-editorial.png", "app/build/screens/01-home.png"),
    ("Home collapsed", "mockups/screens/40-home-collapsed.png", "app/build/screens/23-home-collapsed.png"),
    ("Library", "mockups/screens/31-library-after.png", "app/build/screens/02-library.png"),
    ("Search", "mockups/screens/41-search.png", "app/build/screens/03-search.png"),
    ("Folders", "mockups/screens/06-folders.png", "app/build/screens/04-folders.png"),
    ("Settings", "mockups/screens/32-settings-after.png", "app/build/screens/05-settings.png"),
    ("Now Playing", "mockups/screens/04-now-playing.png", "app/build/screens/06-now-playing.png"),
    ("Album", "mockups/screens/42-album.png", "app/build/screens/07-album.png"),
    ("Artist", "mockups/screens/43-artist.png", "app/build/screens/08-artist.png"),
    ("About", "mockups/screens/33-about.png", "app/build/screens/09-about.png"),
    ("Playlist", "mockups/screens/44-playlist.png", "app/build/screens/10-playlist.png"),
    ("Queue", "mockups/screens/45-queue.png", "app/build/screens/11-queue.png"),
    ("Downloads", "mockups/screens/47-downloads.png", "app/build/screens/12-downloads.png"),
    ("Account", "mockups/screens/48-account.png", "app/build/screens/13-account.png"),
    ("Radio", "mockups/screens/49-radio.png", "app/build/screens/14-radio.png"),
    ("Credits", "mockups/screens/34-credits.png", "app/build/screens/15-credits.png"),
    ("Lyrics", "mockups/screens/46-lyrics.png", "app/build/screens/16-lyrics.png"),
    ("First run", "mockups/screens/13-first-run.png", "app/build/screens/17-first-run.png"),
    ("Folder contents", "mockups/screens/12-folder-contents.png", "app/build/screens/18-folder.png"),
    ("Add to playlist", "mockups/screens/14-sheet-add-to-playlist.png", "app/build/screens/19-sheet-playlist.png"),
    ("Lyrics sheet", "mockups/screens/15-sheet-lyrics.png", "app/build/screens/20-sheet-lyrics.png"),
    ("Sleep timer", "mockups/screens/16-sheet-timer.png", "app/build/screens/21-sheet-timer.png"),
    ("New playlist", "mockups/screens/11-playlist-create.png", "app/build/screens/22-new-playlist.png"),
    ("Palette", "mockups/screens/20-palette.png", "app/build/screens/22-palette.png"),
    ("Palette custom", "mockups/screens/21-palette-custom.png", "app/build/screens/23-palette-custom.png"),
]

W, H, LABEL = 432, 936, 34
PER_SHEET = 5


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default="/downloads/compare")
    out = ap.parse_args().out
    os.makedirs(out, exist_ok=True)
    rows, report = [], []
    for name, mock, build in PAIRS:
        if not (os.path.exists(mock) and os.path.exists(build)):
            report.append((name, None))
            continue
        a = Image.open(mock).convert("RGB").resize((W, H))
        b = Image.open(build).convert("RGB").resize((W, H))
        pa, pb = a.load(), b.load()
        total = n = 0
        for y in range(0, H, 4):
            for x in range(0, W, 4):
                ca, cb = pa[x, y], pb[x, y]
                total += abs(ca[0] - cb[0]) + abs(ca[1] - cb[1]) + abs(ca[2] - cb[2])
                n += 1
        report.append((name, round(total / (n * 3), 1)))
        rows.append((name, a, b))
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    for i in range(0, len(rows), PER_SHEET):
        chunk = rows[i:i + PER_SHEET]
        sheet = Image.new("RGB", (W * 2 + 36, (H + LABEL) * len(chunk) + 12 * len(chunk) + 40), (24, 24, 24))
        d = ImageDraw.Draw(sheet)
        d.text((12, 10), "MOCKUP (left)  /  BUILD (right)", fill=(230, 230, 230), font=font)
        y = 40
        for name, a, b in chunk:
            d.text((12, y + 4), name, fill=(255, 190, 120), font=font)
            sheet.paste(a, (12, y + LABEL))
            sheet.paste(b, (24 + W, y + LABEL))
            y += H + LABEL + 12
        path = os.path.join(out, "pass-%d.png" % (i // PER_SHEET + 1))
        sheet.save(path)
        print(path)
    print()
    for name, score in sorted(report, key=lambda r: -(r[1] if r[1] is not None else 999)):
        print("%-18s %s" % (name, "MISSING RENDER" if score is None else score))


if __name__ == "__main__":
    main()
