#!/usr/bin/env python3
"""Compare the screenshot harness renders against the approved mockups.

The harness (app/src/test/kotlin/com/eyadmkv/nagham/screens/ScreenshotTest.kt) renders each real
Compose screen off-device with Robolectric at the mockup resolution, 1080x2340. This script puts
each render beside the mockup that is the approved reference for that screen, measures how far
apart they are, and writes the evidence into app/build/mockup-conformance/.

  python3 scripts/mockup_conformance.py            measure, write the sheets and summary.md
  python3 scripts/mockup_conformance.py --check    the same, then fail on drift past the baseline
  python3 scripts/mockup_conformance.py --write-baseline
                                                  record today's numbers as the baseline

Checking and writing the baseline are separate runs on purpose: a check that could also rewrite
the file it compares against would leave a passing number behind on a failing run. The write
itself is atomic, so an interrupted update leaves the old baseline in place rather than a
truncated file.

Which mockup is the approved reference for each screen is not guessed here: it is read from
mockups/conformance-references.json, one record per screen, with the language, the state the
render shows and the reason a screen is pending. A screen marked pending is measured only if it
has a reference; it is never allowed to set a baseline, because a number taken from an
unapproved target would bless the wrong design.
"""
import argparse
import json
import os
import sys
import tempfile

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RENDERS = os.path.join(ROOT, "app", "build", "screens")
MOCKUPS = os.path.join(ROOT, "mockups", "screens")
OUT = os.path.join(ROOT, "app", "build", "mockup-conformance")
REFS = os.path.join(ROOT, "mockups", "conformance-references.json")
BASELINE = os.path.join(ROOT, "mockups", "conformance-baseline.json")

# A per-channel difference at or below this is antialiasing, not a design difference.
TOLERANCE = 10
# How far past its baseline a screen may drift, in percentage points, before the check fails.
SLACK = 1.0
# Coarse grid used to say where a screen differs, in cells of 90x90 px at 3x.
COLS, ROWS = 12, 26


def load_refs():
    with open(REFS, encoding="utf-8") as f:
        return json.load(f)


def load_baseline():
    if not os.path.exists(BASELINE):
        return {}
    with open(BASELINE, encoding="utf-8") as f:
        return json.load(f).get("screens", {})


def measure(render, mockup):
    """Return (diff_percent, mean_abs, cells, diff_image) for two same-size RGB images."""
    a = np.asarray(render, dtype=np.int16)
    b = np.asarray(mockup, dtype=np.int16)
    # The largest single-channel difference at each pixel: what a person would see as a change.
    d = np.abs(a - b).max(axis=2)
    h, w = d.shape
    over = d > TOLERANCE
    diff_percent = 100.0 * float(over.sum()) / d.size
    mean_abs = float(d.mean())

    ys = np.linspace(0, h, ROWS + 1).astype(int)
    xs = np.linspace(0, w, COLS + 1).astype(int)
    cells = []
    for r in range(ROWS):
        for c in range(COLS):
            block = over[ys[r]:ys[r + 1], xs[c]:xs[c + 1]]
            if block.size == 0:
                continue
            percent = 100.0 * float(block.mean())
            if percent >= 25.0:
                cells.append({
                    "column": c,
                    "row": r,
                    "y_dp": int(ys[r] / 3),
                    "x_dp": int(xs[c] / 3),
                    "percent": round(percent, 1),
                })
    cells.sort(key=lambda cell: cell["percent"], reverse=True)

    level = np.clip(40 + d * 2, 0, 255).astype(np.uint8)
    canvas = np.full((h, w, 3), 255, dtype=np.uint8)
    canvas[over] = np.stack(
        [level[over], np.zeros(int(over.sum()), np.uint8), np.zeros(int(over.sum()), np.uint8)],
        axis=1,
    )
    return round(diff_percent, 2), round(mean_abs, 2), cells[:8], Image.fromarray(canvas)


def side_by_side(mockup, render):
    w, h = mockup.size
    sheet = Image.new("RGB", (w * 2 + 6, h), (24, 24, 24))
    sheet.paste(mockup, (0, 0))
    sheet.paste(render, (w + 6, 0))
    return sheet


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true", help="fail when a screen drifts past its baseline")
    ap.add_argument("--write-baseline", action="store_true", help="record today's numbers as the baseline")
    ap.add_argument("--sheets", action="store_true", help="also write contact sheets for review")
    args = ap.parse_args()

    # One run verifies against the baseline, the other replaces it. Allowing both would let a
    # failing check write the numbers that would have made it pass.
    if args.check and args.write_baseline:
        print(
            "--check and --write-baseline are separate runs: one compares against the baseline, "
            "the other replaces it. Run --check to verify, and --write-baseline on its own when "
            "the new numbers are the ones you want to keep."
        )
        return 2

    refs = load_refs()
    baseline = load_baseline()
    os.makedirs(OUT, exist_ok=True)

    rows = []
    failures = []
    new_baseline = {}

    for rec in refs["screens"]:
        shot = rec["shot"]
        render_path = os.path.join(RENDERS, shot + ".png")
        row = {
            "shot": shot,
            "screen": rec["screen"],
            "language": rec["language"],
            "state": rec["state"],
            "status": rec["status"],
            "reference": rec.get("reference"),
            "reason": rec.get("reason"),
        }
        def unusable(note):
            """A screen the harness or the manifest could not compare.

            In check mode that is a failure for any screen the manifest calls measured: a check
            that passes because nothing could be compared is worse than no check, because it
            reads as "matches the mockup". Pending screens are exempt on purpose.
            """
            row.update({"measured": False, "note": note})
            rows.append(row)
            if args.check and rec["status"] == "measured":
                failures.append("%s could not be compared: %s" % (rec["screen"], note))

        if not os.path.exists(render_path):
            unusable("no render: the harness did not draw this screen")
            continue
        render = Image.open(render_path).convert("RGB")
        row["render_size"] = "%dx%d" % render.size
        if not rec.get("reference"):
            unusable("pending: no approved reference to measure against")
            continue
        mockup_path = os.path.join(MOCKUPS, rec["reference"])
        if not os.path.exists(mockup_path):
            unusable("missing mockup file %s" % rec["reference"])
            continue
        mockup = Image.open(mockup_path).convert("RGB")
        if mockup.size != render.size:
            unusable("size differs: mockup %s, render %s" % (mockup.size, render.size))
            continue

        percent, mean_abs, cells, diff = measure(render, mockup)
        row.update({"measured": True, "diff_percent": percent, "mean_abs": mean_abs, "cells": cells})

        mockup.save(os.path.join(OUT, shot + "-mockup.png"))
        render.save(os.path.join(OUT, shot + "-render.png"))
        diff.save(os.path.join(OUT, shot + "-diff.png"))
        side_by_side(mockup, render).save(os.path.join(OUT, shot + "-side-by-side.png"))
        with open(os.path.join(OUT, shot + ".json"), "w", encoding="utf-8") as f:
            json.dump(row, f, ensure_ascii=False, indent=2)

        if rec["status"] == "measured":
            new_baseline[shot] = percent
            allowed = baseline.get(shot)
            if args.check:
                if allowed is None:
                    # No entry means no threshold, and no threshold means the screen could drift
                    # to any number and still pass. That is a failure, not a pass.
                    failures.append(
                        "%s has no entry in mockups/conformance-baseline.json, so it has no "
                        "threshold to check (today it measures %.2f%%). Run --write-baseline "
                        "to record it." % (rec["screen"], percent)
                    )
                elif percent > allowed + SLACK:
                    failures.append(
                        "%s drifted from %.2f%% to %.2f%% (allowed %.2f%%): the render no longer matches "
                        "mockups/screens/%s. See app/build/mockup-conformance/%s-side-by-side.png"
                        % (rec["screen"], allowed, percent, allowed + SLACK, rec["reference"], shot)
                    )
        rows.append(row)

    measured = [r for r in rows if r.get("measured")]
    measured.sort(key=lambda r: r["diff_percent"], reverse=True)

    lines = [
        "# Mockup conformance",
        "",
        "Generated by `scripts/mockup_conformance.py` from the harness renders in",
        "`app/build/screens/`. Each row is one real screen rendered off-device at 1080x2340 beside",
        "the mockup that is the approved reference for it. Diff is the share of pixels that differ",
        "by more than %d levels on any channel." % TOLERANCE,
        "",
        "| # | Screen | Diff | Render | Reference | Status | Worst region (dp from top) |",
        "| --- | --- | --- | --- | --- | --- | --- |",
    ]
    for i, r in enumerate(measured, 1):
        worst = r["cells"][0] if r.get("cells") else None
        where = "y=%s, %s%%" % (worst["y_dp"], worst["percent"]) if worst else "-"
        lines.append(
            "| %d | %s | %.2f%% | `%s.png` | `%s` | %s | %s |"
            % (i, r["screen"], r["diff_percent"], r["shot"], r["reference"], r["status"], where)
        )
    pending = [r for r in rows if not r.get("measured")]
    if pending:
        lines += ["", "## Not measured", ""]
        for r in pending:
            lines.append("- **%s** (`%s`): %s" % (r["screen"], r["shot"], r.get("note") or r.get("reason") or "-"))
    with open(os.path.join(OUT, "summary.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    with open(os.path.join(OUT, "summary.json"), "w", encoding="utf-8") as f:
        json.dump({"tolerance": TOLERANCE, "screens": rows}, f, ensure_ascii=False, indent=2)

    if args.sheets:
        write_sheets(measured)

    if args.write_baseline:
        # A baseline written from an incomplete run silently drops the screens that failed to
        # render, and a dropped screen is a screen with no gate. Refuse instead.
        required = [rec["shot"] for rec in refs["screens"] if rec["status"] == "measured"]
        uncovered = [shot for shot in required if shot not in new_baseline]
        if uncovered:
            print(
                "baseline not written: %d of %d measured screens were not compared (%s). "
                "Fix the render or the reference and run again."
                % (len(uncovered), len(required), ", ".join(uncovered))
            )
            return 1
        payload = {
            "note": "Diff percentage each measured screen had when the conformance harness "
                    "landed, 10 December 2026. Screens marked pending in "
                    "conformance-references.json are deliberately absent: their approved "
                    "reference is being replaced, so a number from today would bless the "
                    "wrong design.",
            "tolerance": TOLERANCE,
            "screens": new_baseline,
        }
        # Written beside the real file and swapped in, so a run that dies mid-write leaves the
        # previous baseline readable instead of a half-written one. The temporary file carries a
        # unique name and is closed before the swap: two overlapping runs that shared one name
        # could otherwise write through an open descriptor into the file the other had already
        # published, and a shorter payload would leave trailing bytes behind.
        fd, tmp = tempfile.mkstemp(
            dir=os.path.dirname(BASELINE), prefix=".conformance-baseline-", suffix=".tmp"
        )
        try:
            with os.fdopen(fd, "w", encoding="utf-8") as f:
                json.dump(payload, f, ensure_ascii=False, indent=2)
                f.flush()
                os.fsync(f.fileno())
            os.replace(tmp, BASELINE)
        finally:
            # Only this run's file, which is why the name is unique.
            if os.path.exists(tmp):
                os.remove(tmp)
        print("wrote %s for %d screens" % (os.path.relpath(BASELINE, ROOT), len(new_baseline)))

    print("\n".join(lines[6:]))
    print("\n%d measured, %d not measured. Artifacts: app/build/mockup-conformance/"
          % (len(measured), len(pending)))
    if failures:
        print("\nFAILED: the render no longer matches the mockup on %d screen(s):" % len(failures))
        for f_ in failures:
            print("  " + f_)
        return 1
    return 0


def write_sheets(measured, per_sheet=6, scale=0.5):
    """Contact sheets so a reviewer can see several screens at once."""
    if not measured:
        return
    w, h = 1080, 2340
    cw, ch = int(w * scale), int(h * scale)
    for n in range(0, len(measured), per_sheet):
        group = measured[n:n + per_sheet]
        cols = 3
        rowsn = (len(group) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * (cw * 2 + 6) + 12, rowsn * (ch + 12)), (24, 24, 24))
        for i, r in enumerate(group):
            pair = Image.open(os.path.join(OUT, r["shot"] + "-side-by-side.png")).resize(
                (cw * 2, ch), Image.LANCZOS
            )
            sheet.paste(pair, (6 + (i % cols) * (cw * 2 + 6), 6 + (i // cols) * (ch + 12)))
        sheet.save(os.path.join(OUT, "sheet-%d.png" % (n // per_sheet + 1)))


if __name__ == "__main__":
    sys.exit(main())
