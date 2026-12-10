#!/usr/bin/env python3
"""Tests for scripts/mockup_conformance.py.

  python3 scripts/test_mockup_conformance.py
  python3 -m unittest discover -s scripts -p 'test_*.py'

No renders or Gradle build are needed: each test builds a small git repository and a one-screen
render set in a temporary directory and points the script's module-level paths at it.

Each test states the behaviour a fix has to have, not the shape of the source, so it fails on the
code that had the bug rather than on a comment that moved:

  1. A commit that changes only artwork under mockups/art changes what the harness draws, so it
     has to move the render-source tree hash; a commit that changes only mockups/screens does not.
  2. A git status that fails is not a clean tree, and validation refuses a render set it could not
     inspect instead of accepting it through the same-sources branch.
  3. The digest a baseline records for a reference is the digest of the bytes it decoded and
     measured, not of whatever the file holds by the time the baseline is written.
"""
import contextlib
import hashlib
import io
import json
import os
import subprocess
import sys
import tempfile
import unittest
from unittest import mock

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import mockup_conformance as mc  # noqa: E402

REFERENCE = "39-home-editorial.png"
SHOT = "01-home"
SIZE = (60, 130)


def png(size, colour):
    buf = io.BytesIO()
    Image.new("RGB", size, colour).save(buf, "PNG")
    return buf.getvalue()


class ConformanceScriptTest(unittest.TestCase):
    """A throwaway git checkout with one measured screen in it."""

    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.root = os.path.realpath(self._tmp.name)
        self._saved = {}
        for name in ("ROOT", "RENDERS", "MOCKUPS", "OUT", "REFS", "STAMP", "BASELINE"):
            self._saved[name] = getattr(mc, name)
        mc.ROOT = self.root
        mc.RENDERS = os.path.join(self.root, "app", "build", "screens")
        mc.OUT = os.path.join(self.root, "app", "build", "mockup-conformance")
        mc.REFS = os.path.join(self.root, "mockups", "conformance-references.json")
        mc.STAMP = os.path.join(mc.RENDERS, "renders.json")
        mc.MOCKUPS = os.path.join(self.root, "mockups", "screens")
        mc.BASELINE = os.path.join(self.root, "mockups", "conformance-baseline.json")

        self.git("init", "-q")
        self.git("config", "user.email", "conformance@example.test")
        self.git("config", "user.name", "Conformance test")
        self.base = self.commit("sources", {
            "app/src/main/Main.kt": "// the app\n",
            "app/src/test/Harness.kt": "// the harness\n",
            "gradle.properties": "org.gradle.jvmargs=-Xmx1g\n",
            "mockups/art/lekhfa.jpg": "sleeve, first version\n",
        })

    def tearDown(self):
        for name, value in self._saved.items():
            setattr(mc, name, value)
        self._tmp.cleanup()

    # -- helpers ---------------------------------------------------------------------------

    def git(self, *args):
        return subprocess.run(
            ["git", "-C", self.root] + list(args), capture_output=True, text=True, check=True
        )

    def write(self, rel, data):
        path = os.path.join(self.root, rel)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "wb") as f:
            f.write(data if isinstance(data, bytes) else data.encode("utf-8"))
        return path

    def read(self, rel):
        with open(os.path.join(self.root, rel), "rb") as f:
            return f.read()

    def commit(self, message, files):
        for rel, data in files.items():
            self.write(rel, data)
        self.git("add", "-A")
        self.git("commit", "-q", "-m", message)
        return self.git("rev-parse", "HEAD").stdout.strip()

    def write_stamp(self, commit, dirty, shots=(SHOT,)):
        return self.write(os.path.join("app", "build", "screens", "renders.json"), json.dumps({
            "commit": commit,
            "dirty": dirty,
            "drawn_at": "2026-12-11T00:00:00Z",
            "locale": "ar",
            "shots": list(shots),
        }))

    def render_set(self):
        """One measured screen, its reference and its render, committed so the tree is clean."""
        self.reference_bytes = png(SIZE, (10, 20, 30))
        self.render_bytes = png(SIZE, (12, 22, 32))
        mapping = json.dumps({
            "note": "test mapping",
            "screens": [{
                "shot": SHOT,
                "screen": "Home",
                "language": "ar",
                "state": "idle",
                "status": "measured",
                "reference": REFERENCE,
            }],
        }, indent=2)
        self.mapping_bytes = mapping.encode("utf-8")
        head = self.commit("the render set", {
            "mockups/screens/" + REFERENCE: self.reference_bytes,
            "mockups/conformance-references.json": mapping,
        })
        # Written after the commit: app/build is not a render source, and the stamp has to name
        # this commit for the write to be accepted.
        self.write("app/build/screens/" + SHOT + ".png", self.render_bytes)
        self.write_stamp(commit=head, dirty=False)
        return head

    def run_main(self, *argv):
        out = io.StringIO()
        with mock.patch.object(sys, "argv", ["mockup_conformance.py"] + list(argv)), \
                contextlib.redirect_stdout(out):
            code = mc.main()
        return code, out.getvalue()

    def failing_status(self):
        """git status exits 128 while rev-parse and ls-tree still answer, as a corrupt index does."""
        real = subprocess.run

        def run(command, *args, **kwargs):
            if isinstance(command, (list, tuple)) and "status" in command:
                return subprocess.CompletedProcess(command, 128, "", "fatal: index file corrupt")
            return real(command, *args, **kwargs)

        return mock.patch.object(mc.subprocess, "run", side_effect=run)

    # -- 1. the artwork is a render source -------------------------------------------------

    def test_artwork_is_a_render_source(self):
        """A commit that changes only mockups/art changes the pixels, so it moves the tree hash."""
        self.assertIn("mockups/art", mc.RENDER_SOURCES)
        second = self.commit("art only", {"mockups/art/lekhfa.jpg": "sleeve, second version\n"})
        self.assertNotEqual(mc.source_tree(self.base), mc.source_tree(second))

    def test_mockup_screens_stay_out_of_the_render_tree(self):
        """The exception is the artwork: the mockup screens themselves still cannot move a pixel."""
        redrawn = self.commit("mockup only", {
            "mockups/screens/39-home-editorial.png": png(SIZE, (250, 250, 250)),
        })
        self.assertEqual(mc.source_tree(self.base), mc.source_tree(redrawn))

    # -- 2. a status that failed is not a clean tree ---------------------------------------

    def test_dirty_render_sources_answers_three_ways(self):
        self.assertEqual(mc.dirty_render_sources(), [])
        self.write("app/src/main/Main.kt", "// edited, not committed\n")
        self.assertEqual(mc.dirty_render_sources(), ["app/src/main/Main.kt"])
        self.git("checkout", "--", "app/src/main/Main.kt")
        # A new file is a change too, even when someone's config hides untracked files.
        self.write("app/src/main/New.kt", "// new, not committed\n")
        self.assertEqual(mc.dirty_render_sources(), ["app/src/main/New.kt"])
        os.remove(os.path.join(self.root, "app/src/main/New.kt"))
        with self.failing_status():
            self.assertIsNone(mc.dirty_render_sources())

    def test_validation_refuses_a_status_it_could_not_read(self):
        """HEAD, clean tree, unreadable status: the renders cannot be tied to this revision."""
        self.render_set()
        self.assertIsNone(mc._stamp_refusal_message(self.base))
        with self.failing_status():
            refusal = mc._stamp_refusal_message(self.base)
        self.assertIsNotNone(refusal)
        self.assertIn("could not report", refusal)

    def test_same_sources_branch_refuses_a_status_it_could_not_read(self):
        """The equivalence branch: renders drawn at an earlier commit, same render sources."""
        head = self.commit("docs only", {"docs/README.md": "not a pixel\n"})
        self.assertEqual(mc.source_tree(self.base), mc.source_tree(head))
        self.write_stamp(commit=self.base, dirty=False)
        self.assertIsNone(mc._stamp_refusal_message(head))
        with self.failing_status():
            refusal = mc._stamp_refusal_message(head)
        self.assertIsNotNone(refusal)
        self.assertIn("could not report", refusal)

    def test_check_refuses_an_unreadable_status(self):
        """The refusal reaches the run, not just the helper: the check exits 1 and writes nothing."""
        head = self.render_set()
        self.write("mockups/conformance-baseline.json", json.dumps({
            "screens": {SHOT: 0.0},
            "references": {REFERENCE: hashlib.sha256(self.reference_bytes).hexdigest()},
            "references_index": hashlib.sha256(self.mapping_bytes).hexdigest(),
        }))
        self.git("add", "-A")
        self.git("commit", "-q", "-m", "baseline")
        self.write_stamp(commit=head, dirty=False)
        with self.failing_status():
            code, out = self.run_main("--check")
        self.assertEqual(code, 1, out)
        self.assertIn("could not report", out)
        self.assertFalse(os.path.exists(os.path.join(mc.OUT, "summary.md")))

    # -- 3. the digest binds the bytes that were decoded -----------------------------------

    def swapping_measure(self, swaps):
        """Run the real measurement, then apply each swap: after decode, before the baseline."""
        real = mc.measure

        def measure(render, mockup):
            result = real(render, mockup)
            for rel, data in swaps.items():
                self.write(rel, data)
            return result

        return mock.patch.object(mc, "measure", side_effect=measure)

    def test_baseline_binds_the_reference_it_decoded(self):
        self.render_set()
        swapped = png(SIZE, (200, 100, 50))
        with self.swapping_measure({"mockups/screens/" + REFERENCE: swapped}):
            code, out = self.run_main("--write-baseline")
        self.assertEqual(code, 0, out)
        with open(mc.BASELINE, encoding="utf-8") as f:
            payload = json.load(f)
        # The swap really happened, and the recorded digest is still the mockup that was measured.
        self.assertEqual(self.read("mockups/screens/" + REFERENCE), swapped)
        self.assertEqual(
            payload["references"][REFERENCE],
            hashlib.sha256(self.reference_bytes).hexdigest(),
        )

    def test_baseline_binds_the_mapping_it_parsed(self):
        self.render_set()
        other = json.dumps({"note": "a different mapping", "screens": []}).encode("utf-8")
        with self.swapping_measure({"mockups/conformance-references.json": other}):
            code, out = self.run_main("--write-baseline")
        self.assertEqual(code, 0, out)
        with open(mc.BASELINE, encoding="utf-8") as f:
            payload = json.load(f)
        self.assertEqual(self.read("mockups/conformance-references.json"), other)
        self.assertEqual(
            payload["references_index"], hashlib.sha256(self.mapping_bytes).hexdigest()
        )

    def test_check_refuses_a_reference_that_moved_after_it_was_checked(self):
        self.render_set()
        code, out = self.run_main("--write-baseline")
        self.assertEqual(code, 0, out)

        real = mc.reference_refusal
        swapped = png(SIZE, (200, 100, 50))

        def refusal(*args, **kwargs):
            result = real(*args, **kwargs)
            # Replaced after the baseline was checked and before the screen is decoded.
            self.write("mockups/screens/" + REFERENCE, swapped)
            return result

        with mock.patch.object(mc, "reference_refusal", side_effect=refusal):
            code, out = self.run_main("--check")
        self.assertEqual(code, 1, out)
        self.assertIn("a reference changed while the screens were being measured", out)


if __name__ == "__main__":
    unittest.main(verbosity=2)
