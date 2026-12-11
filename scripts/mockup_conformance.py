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

A check refuses a render set that cannot be tied to HEAD: the tests stamp the commit they drew
from into app/build/screens/renders.json, and a stamp that is missing, from a dirty tree, from an
unreadable git or from a commit that could have changed a pixel is refused by name.
--allow-stale-renders measures anyway, for a local look that proves nothing about HEAD.

The tie is to what the harness draws, not to the revision number. A commit that touches none of
RENDER_SOURCES below cannot change a pixel, which is what lets the baseline commit be checked
against the render set its parent drew: writing a number into mockups/conformance-baseline.json
moves HEAD without moving the screens. The moment a commit touches a source the screens are drawn
from, or the working tree holds an uncommitted change to one, the renders on disk are refused
again, so the exception cannot be widened into "any newer commit will do".

A check also refuses to measure against anything that moved underneath the numbers. The baseline
records the digest of every reference a measured screen is measured against and of the mapping that
chooses them, so a redrawn mockup is refused by name instead of quietly becoming the new target.
And every screen about to be measured has to be one the render stamp names: a PNG the run did not
record was written by something else, and no number taken from it says anything about this
revision. Both refusals land before the first image is read, so a refused run leaves no artifacts
that could be mistaken for a result.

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
import hashlib
import io
import json
import os
import subprocess
import sys
import tempfile

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RENDERS = os.path.join(ROOT, "app", "build", "screens")
MOCKUPS = os.path.join(ROOT, "mockups", "screens")
OUT = os.path.join(ROOT, "app", "build", "mockup-conformance")
REFS = os.path.join(ROOT, "mockups", "conformance-references.json")
STAMP = os.path.join(RENDERS, "renders.json")
BASELINE = os.path.join(ROOT, "mockups", "conformance-baseline.json")

# A per-channel difference at or below this is antialiasing, not a design difference.
TOLERANCE = 10

# Everything a change to which can change what the harness draws. The conformance harness, the
# mockup screens (mockups/screens) and this script are deliberately absent: they change how the
# screens are measured or compared, not the pixels Robolectric produces. The artwork is the one
# exception, and it is not a mockup in that sense: the harness loads every album sleeve from
# mockups/art while it draws (ScreenshotTest.art and artDir, and the provider that answers the
# fixture's art URIs), so a commit that changes only a sleeve changes the pixels and has to move
# this tree hash like any other source.
RENDER_SOURCES = (
    "app/src/main",
    "app/src/test",
    "app/build.gradle.kts",
    "build.gradle.kts",
    "settings.gradle.kts",
    "gradle.properties",
    "gradle/libs.versions.toml",
    "gradle/wrapper",
    # The workflow pins the JDK the tests run on and filters the classes that draw, and a JDK
    # change moves glyph rasterisation. It is an input to the pixels, so it is one of these.
    ".github/workflows",
    # Read by the harness while it draws rather than drawn by it: the sleeves the fixture's albums
    # answer with. See the note above.
    "mockups/art",
)

# Outside all of this, and known: Robolectric downloads its android-all runtime at test time.
# Which version is chosen is set by gradle/libs.versions.toml, which is hashed above, but the
# downloaded artifact is not pinned by digest, so a republished image could draw different pixels
# with no commit behind it. Pinning it belongs to the build's dependency handling, not here.
# How far past its baseline a screen may drift, in percentage points, before the check fails.
SLACK = 1.0
# Coarse grid used to say where a screen differs, in cells of 90x90 px at 3x.
COLS, ROWS = 12, 26


def load_refs():
    """The reference mapping, and the digest of the bytes it was parsed from.

    The digest is taken from the same bytes that were parsed, not from a second read of the file:
    a mapping replaced in between would be recorded as the one these numbers were measured
    against while the numbers came from the other.
    """
    with open(REFS, "rb") as f:
        raw = f.read()
    return json.loads(raw.decode("utf-8")), hashlib.sha256(raw).hexdigest()


def load_baseline():
    if not os.path.exists(BASELINE):
        return {}
    with open(BASELINE, encoding="utf-8") as f:
        return json.load(f).get("screens", {})


def load_baseline_file():
    """The baseline as written: the numbers, and the references they were measured against."""
    if not os.path.exists(BASELINE):
        return {}
    with open(BASELINE, encoding="utf-8") as f:
        return json.load(f)


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def reference_bindings(refs, index):
    """The digest of every reference a measured screen is measured against, and of the mapping.

    A number in the baseline means "this render was this far from that file". If the file can
    change without the baseline noticing, the number quietly means something else, and a redraw
    that lands inside the slack passes as though nothing moved.

    [index] is the digest of the mapping bytes [refs] was parsed from, passed in rather than
    re-read here, so the mapping and its digest always describe the same bytes.
    """
    bound = {}
    for rec in refs["screens"]:
        if rec["status"] != "measured" or not rec.get("reference"):
            continue
        path = os.path.join(MOCKUPS, rec["reference"])
        if os.path.exists(path):
            bound[rec["reference"]] = sha256_file(path)
    return bound, index


def reference_refusal(refs, baseline_file, bindings):
    """Why the references on disk are not the ones the baseline was measured against, or None."""
    bound, index = bindings
    recorded = baseline_file.get("references")
    if not isinstance(recorded, dict) or not recorded:
        return (
            "the baseline records no reference digests, so every number in it could belong to a "
            "mockup that has been redrawn since. Run --write-baseline from a render set that is "
            "this revision's to bind them."
        )
    if baseline_file.get("references_index") != index:
        return (
            "the reference mapping changed: mockups/conformance-references.json is %s and the "
            "baseline was recorded against %s, so a screen may now be measured against a "
            "different mockup than its number came from. Run --write-baseline if the new "
            "mapping is the approved one."
            % (index[:12], str(baseline_file.get("references_index"))[:12])
        )
    users = {}
    for rec in refs["screens"]:
        if rec.get("reference"):
            users.setdefault(rec["reference"], []).append(rec["screen"])
    changed, unbound = [], []
    for name, digest in sorted(bound.items()):
        who = ", ".join(users.get(name, ["?"]))
        if name not in recorded:
            unbound.append("%s (measured for %s)" % (name, who))
        elif recorded[name] != digest:
            changed.append(
                "%s (measured for %s): baseline %s, on disk %s"
                % (name, who, recorded[name][:12], digest[:12])
            )
    if not changed and not unbound:
        return None
    parts = []
    if changed:
        parts.append("changed since the baseline: " + "; ".join(changed))
    if unbound:
        parts.append("not bound by the baseline: " + "; ".join(unbound))
    return (
        "the references on disk are not the ones the baseline was measured against, so its "
        "numbers no longer mean what they say. " + ". ".join(parts)
        + ". If the redraw is the approved reference, run --write-baseline."
    )


def unnamed_measured(refs, snapshot):
    """Screens this run would measure that the render stamp does not name.

    The stamp lists what the run drew. A render it does not name was written by something else -
    another test class, another run, a file left behind - and nothing ties it to this revision.
    """
    named = set((snapshot or (None, None, None, None, ()))[4] or ())
    out = []
    for rec in refs["screens"]:
        if rec["status"] != "measured" or not rec.get("reference"):
            continue
        if rec["shot"] not in named:
            out.append("%s (%s.png)" % (rec["screen"], rec["shot"]))
    return out


def git_head():
    """The commit this checkout is on, or None when git cannot answer."""
    try:
        out = subprocess.run(
            ["git", "-C", ROOT, "rev-parse", "HEAD"],
            capture_output=True, text=True, timeout=10,
        )
    except (OSError, subprocess.SubprocessError):
        return None
    return out.stdout.strip() if out.returncode == 0 else None


def source_tree(rev):
    """A hash of the files that decide what the harness draws, as of [rev].

    Two commits with the same tree here cannot have produced different screens, whatever else
    changed between them. None when git cannot answer, which the caller refuses on rather than
    treating as a match.
    """
    try:
        out = subprocess.run(
            ["git", "-C", ROOT, "ls-tree", "-r", rev, "--"] + list(RENDER_SOURCES),
            capture_output=True, text=True, timeout=20,
        )
    except (OSError, subprocess.SubprocessError):
        return None
    if out.returncode != 0:
        return None
    return hashlib.sha256(out.stdout.encode("utf-8", "replace")).hexdigest()


def dirty_render_sources():
    """Render sources with uncommitted changes in the working tree, as paths.

    None when git cannot answer, which the caller refuses on rather than reading as a clean tree.
    A status that failed is not the same answer as a status that found nothing: a corrupt index
    makes git status exit non-zero while rev-parse and ls-tree still answer, and an empty list
    there would let the same-sources branch accept a render set drawn from a tree git could not
    inspect.
    """
    try:
        out = subprocess.run(
            # Untracked files are asked for explicitly: status.showUntrackedFiles=no in someone's
            # config would otherwise hide a new source file and read as a clean tree. Same reason
            # app/build.gradle.kts asks for it when it stamps the renders.
            ["git", "-C", ROOT, "status", "--porcelain", "--untracked-files=all", "--"]
            + list(RENDER_SOURCES),
            capture_output=True, text=True, timeout=20,
        )
    except (OSError, subprocess.SubprocessError):
        return None
    if out.returncode != 0:
        return None
    return [line[3:] for line in out.stdout.splitlines() if line.strip()]


def stamped_commit():
    """The commit the renders on disk say they were drawn at, or None when they say nothing."""
    try:
        with open(STAMP, encoding="utf-8") as f:
            return (json.load(f).get("commit") or None)
    except (OSError, ValueError):
        return None


def stamp_snapshot():
    """Everything the renders on disk say about the run that drew them, or None.

    The commit alone cannot tell two render sets apart: a rerun at the same HEAD keeps the
    commit and moves the timestamp, and a run over uncommitted work keeps it too and flips the
    dirty flag. Measuring reads the directory over several seconds, so the whole stamp is what
    has to stay put, not just the revision in it.
    """
    try:
        with open(STAMP, encoding="utf-8") as f:
            stamp = json.load(f)
    except (OSError, ValueError):
        return None
    return (
        stamp.get("commit") or None,
        stamp.get("dirty"),
        stamp.get("drawn_at") or None,
        # The language the run started in: the app's language is one global mutable, so a set
        # drawn under a different one is a different set of screens even at the same commit.
        stamp.get("locale") or None,
        tuple(stamp.get("shots") or ()),
    )


def describe_stamp(snapshot):
    """A stamp snapshot in one line for a refusal message."""
    if snapshot is None:
        return "no stamp"
    commit, dirty, drawn_at, locale, _ = snapshot
    return "%s%s, %s, drawn %s" % (
        (commit or "no commit")[:7],
        "" if dirty is None else (", dirty tree" if dirty else ", clean tree"),
        locale or "locale unrecorded",
        drawn_at or "at an unrecorded time",
    )


def render_stamp_refusal():
    """The refusal and the commit it was checked against, read once.

    The head is read here and handed back so the caller records the commit the stamp was actually
    validated against. Reading it again when the baseline is written would let a commit that
    landed in between be recorded as the one these renders came from.
    """
    head = git_head()
    return _stamp_refusal_message(head), head


def _stamp_refusal_message(head):
    """Why the renders on disk are not this revision's screens, or None when they are.

    A render drawn at an earlier revision can still land inside the pixel threshold and pass,
    which is the one failure this harness exists to prevent. So the tests stamp what they drew
    from, and a check refuses anything it cannot tie to HEAD. A dirty tree and an unreadable git
    are refused by name, because a local run has to be able to tell which one it hit.
    """
    if not os.path.exists(STAMP):
        return (
            "the renders carry no stamp: nothing recorded which commit drew them. Run the "
            "screenshot tests again, then check. If you have just deleted the renders, Gradle "
            "may still consider the test task up to date: force it with --rerun-tasks."
        )
    try:
        with open(STAMP, encoding="utf-8") as f:
            stamp = json.load(f)
    except (OSError, ValueError) as exc:
        return (
            "the render stamp %s cannot be read (%s). Run the screenshot tests again, then check."
            % (os.path.relpath(STAMP, ROOT), exc)
        )

    commit = (stamp.get("commit") or "").strip()
    dirty = stamp.get("dirty")
    if dirty is None:
        return (
            "the renders do not say whether the tree they were drawn from was clean: git status "
            "could not be read when the tests ran, so a local change cannot be ruled out. Run the "
            "screenshot tests again from a working git checkout, or pass --allow-stale-renders "
            "for a local look that proves nothing about HEAD."
        )
    if dirty:
        return (
            "the renders were drawn from a working tree with uncommitted changes%s, so they are "
            "no revision's screens and nothing here can be checked against HEAD. Commit them and "
            "run the screenshot tests again, or pass --allow-stale-renders for a local look that "
            "proves nothing about HEAD."
            % (" at " + commit[:7] if commit else "")
        )
    if not commit:
        return (
            "the renders do not say which commit they came from: git could not be read when the "
            "tests ran. Run the screenshot tests again from a git checkout, or pass "
            "--allow-stale-renders for a local look that proves nothing about HEAD."
        )
    if head is None:
        return (
            "the renders were drawn at %s, but this checkout's HEAD cannot be read, so there is "
            "nothing to compare the stamp against. Run the check from a git checkout, or pass "
            "--allow-stale-renders to measure without that proof." % commit[:7]
        )
    if commit != head:
        drawn = source_tree(commit)
        now = source_tree(head)
        if drawn is None or now is None:
            return (
                "the renders were drawn at %s and HEAD is %s, and the sources that decide what "
                "the harness draws cannot be compared between them, so they cannot be tied to "
                "this revision. Run the screenshot tests again, then check."
                % (commit[:7], head[:7])
            )
        if drawn != now:
            return (
                "the renders were drawn at %s and HEAD is %s, and the sources the harness draws "
                "from have changed between the two: they are not this revision's screens. Run "
                "the screenshot tests again, then check." % (commit[:7], head[:7])
            )
        # Same render sources: nothing between the two commits can have changed a pixel, so this
        # is still the set HEAD draws. That is what a baseline-only commit relies on. The tree
        # still has to be inspectable: a status git could not read leaves a local change to a
        # render source possible, and an empty answer here would read as clean.
        changed = dirty_render_sources()
        if changed is None:
            return (
                "the renders were drawn at %s, HEAD is %s with the same render sources, but git "
                "could not report whether the working tree has uncommitted changes under them, so "
                "a local change cannot be ruled out. Run the check from a working git checkout, "
                "or pass --allow-stale-renders for a local look that proves nothing about HEAD."
                % (commit[:7], head[:7])
            )
        if changed:
            return (
                "the renders were drawn at %s, HEAD is %s with the same render sources, but the "
                "working tree has uncommitted changes under %s: the renders on disk are not what "
                "this tree draws. Commit or discard them and run the screenshot tests again."
                % (commit[:7], head[:7], ", ".join(changed[:3]) + (" and more" if len(changed) > 3 else ""))
            )
        return None
    changed = dirty_render_sources()
    if changed is None:
        return (
            "the renders were drawn at %s, which is HEAD, but git could not report whether the "
            "working tree has uncommitted changes under the render sources, so they cannot be "
            "tied to this revision. Run the check from a working git checkout, or pass "
            "--allow-stale-renders for a local look that proves nothing about HEAD." % commit[:7]
        )
    if changed:
        return (
            "the renders were drawn at %s, but the working tree has uncommitted changes under "
            "%s, so they are not what this tree draws. Commit or discard them and run the "
            "screenshot tests again."
            % (commit[:7], ", ".join(changed[:3]) + (" and more" if len(changed) > 3 else ""))
        )
    return None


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
    ap.add_argument(
        "--allow-stale-renders",
        action="store_true",
        help="measure whatever is in app/build/screens even when it was not drawn at HEAD; "
        "for looking only, it cannot be combined with --write-baseline",
    )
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

    # --allow-stale-renders is for looking, not for writing. A write replaces the numbers every
    # later check is measured from, and the flag exists to measure a set that is not proven to be
    # HEAD's. The write path refuses a stale set anyway, but a clean HEAD-stamped set under the
    # flag would have written verified: false from a validation that never ran before the
    # measurement, so the file would record inspection as provenance.
    if args.write_baseline and args.allow_stale_renders:
        print(
            "--write-baseline and --allow-stale-renders are separate intents: one records the "
            "reference every later check is measured from, the other measures a set that is not "
            "proven to be HEAD's. Run --allow-stale-renders on its own to look, and "
            "--write-baseline on its own when the renders are HEAD's."
        )
        return 2

    if args.check or args.write_baseline:
        # A baseline written from another revision's renders is as wrong as a check run against
        # them: it records a number no commit produced and every later check is measured from it.
        # The write path refuses on the same terms as the check, so the two cannot disagree about
        # which renders a number came from.
        verb = "check" if args.check else "baseline"
        validated_head = None
        # What the render set on disk said about the run that drew it, read before the loop
        # touches a single image. The loop reads those files by path for several seconds, so
        # this is the only thing that can tell whether it measured one render set or two.
        stamped_before = stamp_snapshot()
        if args.allow_stale_renders:
            print(
                "warning: --allow-stale-renders: this %s measures whatever is in app/build/screens "
                "and does not prove those renders are HEAD's. Run the tests for a real %s."
                % (verb, verb)
            )
        else:
            refusal, validated_head = render_stamp_refusal()
            if refusal:
                print("%s refused: %s" % (verb, refusal))
                return 1
            # The stamp may name an earlier commit: a baseline commit moves HEAD without
            # moving a pixel, and that is the case the source-tree comparison exists for. Say
            # both, so the line never claims a render set was drawn at a commit it was not.
            drawn_at = stamped_before[0]
            if drawn_at and drawn_at != validated_head:
                print(
                    "renders drawn at %s, accepted at HEAD %s: the sources the harness draws "
                    "from are identical at both" % (drawn_at[:7], validated_head[:7])
                )
            else:
                print("renders stamped at %s, which is HEAD" % validated_head[:7])
        verified = not args.allow_stale_renders
        # A write cannot reach the payload unvalidated any more, so this is true for every
        # baseline that gets written. It stays in the file because the file outlives the gate:
        # if the write ever learns to skip validation again, it must not claim verified numbers.

    refs, refs_index = load_refs()
    baseline_file = load_baseline_file()
    baseline = baseline_file.get("screens", {})
    # The digests this run validated the references against before measuring, held so the loop can
    # prove the files it decoded are still the ones that were checked. None outside check mode.
    bound = None

    if args.check or args.write_baseline:
        # Two more ways a comparison can pass while comparing the wrong things: a render the
        # stamp never named, and a reference that moved after the number was taken. Both refuse
        # before anything is measured, so a refused run leaves no artifacts to mistake for a
        # result.
        if not args.allow_stale_renders:
            unnamed = unnamed_measured(refs, stamped_before)
            if unnamed:
                print(
                    "%s refused: the render stamp does not name %d screen(s) this run would "
                    "measure: %s. The run that drew them did not record them, so nothing here "
                    "can say they are this revision's screens." % (verb, len(unnamed), ", ".join(unnamed))
                )
                return 1
        if args.check:
            bindings = reference_bindings(refs, refs_index)
            bound = bindings[0]
            refusal = reference_refusal(refs, baseline_file, bindings)
            if refusal:
                print("check refused: " + refusal)
                return 1

    os.makedirs(OUT, exist_ok=True)

    rows = []
    failures = []
    new_baseline = {}
    # The digest of each reference as it was actually decoded, not as the file reads afterwards.
    measured_digests = {}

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
        # The bytes that were decoded are the bytes that are hashed, and they are read once. A
        # second read would let a reference replaced in between be measured as the old image and
        # recorded with the new one's digest, which is a baseline number bound to a mockup it was
        # never measured against.
        with open(mockup_path, "rb") as f:
            mockup_bytes = f.read()
        mockup_digest = hashlib.sha256(mockup_bytes).hexdigest()
        mockup = Image.open(io.BytesIO(mockup_bytes)).convert("RGB")
        if mockup.size != render.size:
            unusable("size differs: mockup %s, render %s" % (mockup.size, render.size))
            continue
        if rec["status"] == "measured":
            # Only a screen that may set a number binds its reference; a pending screen is
            # measured for review and its target is being replaced.
            measured_digests[rec["reference"]] = mockup_digest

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

    if args.check or args.write_baseline:
        # Gradle rewrites app/build/screens in place, and this run has been reading it by path
        # since before the first image. A set replaced while the loop ran leaves the numbers a
        # mix of two revisions, which is the one thing a drift alarm must never report: a pass
        # for a set that no longer exists, or a baseline no single commit produced. Compare the
        # stamp with the one read before the loop, not merely with HEAD, because a set swapped
        # for another valid one passes a HEAD check twice, and not merely the commit, because a
        # rerun at the same HEAD keeps the commit and moves everything else.
        stamped_after = stamp_snapshot()
        if stamped_after != stamped_before:
            print(
                "%s refused: the render set changed while the screens were being measured "
                "(%s before; %s after), so these numbers mix two render sets. Nothing was "
                "written. Run again on a settled render set."
                % (verb, describe_stamp(stamped_before), describe_stamp(stamped_after))
            )
            return 1

        if bound is not None:
            moved = [
                "%s: validated %s, decoded %s" % (name, bound[name][:12], digest[:12])
                for name, digest in sorted(measured_digests.items())
                if name in bound and bound[name] != digest
            ]
            if moved:
                print(
                    "check refused: a reference changed while the screens were being measured, "
                    "so these numbers are not measured against the mockups the baseline was "
                    "checked against: %s. Nothing was written. Run again on a settled tree."
                    % "; ".join(moved)
                )
                return 1

    if args.write_baseline:
        # The write is the durable act, so it proves the stamp again here rather than relying on
        # the check above: --allow-stale-renders skips that one on purpose, and a baseline taken
        # from another checkout's renders is the number every later check is measured from.
        refusal, _ = render_stamp_refusal()
        if refusal:
            print("baseline not written: " + refusal)
            return 1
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
            "note": "The diff percentage each measured screen had in the render set this file "
                    "was last written from, recorded against the commit below. It is a drift "
                    "alarm, not an approval: a screen that sits at 28% is not 72% conformant, "
                    "it is 28% away from its mockup and no further away than it was that day. "
                    "Screens marked pending in conformance-references.json are deliberately "
                    "absent: their approved reference is being replaced, so a number from "
                    "today would bless the wrong design. references and references_index are the "
                    "digests of the mockups and of the mapping these numbers were measured "
                    "against: a check refuses to measure against a reference that has moved "
                    "since, because the number would no longer mean what it says.",
            "tolerance": TOLERANCE,
            # A write under --allow-stale-renders was not validated against HEAD, so it does not
            # get to claim HEAD produced these numbers: it records the commit the renders say
            # they came from, if any, and says the provenance is unverified. A validated write
            # records the commit the stamp was checked against, not one read again later. Either
            # way it is the stamp this run measured against, proved unchanged since.
            "measured_at": validated_head if verified else (stamped_before or (None,))[0],
            "verified": verified,
            "screens": new_baseline,
            "references": measured_digests,
            "references_index": refs_index,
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
