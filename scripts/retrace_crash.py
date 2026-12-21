#!/usr/bin/env python3
"""Turn a Nagham crash report's obfuscated frames back into real class and method names.

A report from a release build says `wa1.y(...) -> yl1.<init>(...)`, and that is what 1.0.16 sent
back to the person who crashed: true, and useless. R8 keeps the mapping for every release, named
by the `r8-map-id` the report carries, so a report can be read without the build that produced it.

    python3 scripts/retrace_crash.py crash.txt --mappings /downloads
    python3 scripts/retrace_crash.py crash.txt --mapping nagham-v1.0.16-mapping-<id>.txt.gz

The mapping is found by the id in the report: `--mappings` is a directory holding the mapping files
published beside the APKs, named `nagham-<tag>-mapping-<id>.txt.gz` (or the plain `.txt` from the
workflow artifact). The id is R8's own hash of the
mapping content (it is not the file's sha256), and the release workflow reads it out of the APK it
just built, so the name on the file is the id a report from that build carries.

Retracing needs `retrace` from the Android SDK (`$ANDROID_HOME/cmdline-tools/latest/bin/retrace`,
or on PATH), or `r8.jar` from the Gradle cache. Exit 0 when a retrace was printed, 1 when the
mapping could not be found or did not match, 2 on a usage error.
"""
import argparse
import glob
import gzip
import hashlib
import os
import re
import shutil
import subprocess
import sys
import tempfile

MAP_ID = re.compile(r"r8-map-id-([0-9a-f]{64})")


def sha256(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        for block in iter(lambda: handle.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


def find_retrace():
    env = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    candidates = []
    if env:
        candidates.append(os.path.join(env, "cmdline-tools", "latest", "bin", "retrace"))
        candidates.append(os.path.join(env, "build-tools"))
    for candidate in candidates:
        if os.path.isfile(candidate) and os.access(candidate, os.X_OK):
            return [candidate]
        if os.path.isdir(candidate):
            found = sorted(glob.glob(os.path.join(candidate, "*", "retrace")))
            if found:
                return [found[-1]]
    on_path = shutil.which("retrace")
    if on_path:
        return [on_path]
    return None


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("report", help="the crash report text")
    parser.add_argument("--mapping", help="the mapping file for that build")
    parser.add_argument("--mappings", default=".", help="directory of published mappings")
    args = parser.parse_args(argv)

    if not os.path.isfile(args.report):
        print("no report at " + args.report, file=sys.stderr)
        return 2
    with open(args.report, encoding="utf-8", errors="replace") as handle:
        report = handle.read()

    mapping = args.mapping
    found = MAP_ID.search(report)
    if mapping is None:
        if found is None:
            print("the report carries no r8-map-id, so its build cannot be identified; "
                  "pass --mapping if you know which release it came from", file=sys.stderr)
            return 1
        wanted = found.group(1)
        matches = sorted(
            path
            for path in glob.glob(os.path.join(args.mappings, "*" + wanted + "*"))
            if path.endswith(".txt") or path.endswith(".txt.gz")
        )
        if not matches:
            print("no mapping named after " + wanted + " under " + args.mappings, file=sys.stderr)
            return 1
        mapping = matches[0]
    if not os.path.isfile(mapping):
        print("no mapping at " + mapping, file=sys.stderr)
        return 1

    print("# mapping " + mapping + " (sha256 " + sha256(mapping) + ")")

    retrace = find_retrace()
    if retrace is None:
        print("retrace not found: set ANDROID_HOME, or put retrace on PATH "
              "(cmdline-tools or build-tools ships it)", file=sys.stderr)
        return 1

    # The release asset is gzipped; retrace wants a plain file, so it is unpacked for the run. The
    # directory is a TemporaryDirectory, so it goes when the retrace has finished whether retrace
    # ran, failed or the report was never read: an unpacked mapping is the whole app in names, and
    # a mkdtemp left one behind on every invocation.
    with tempfile.TemporaryDirectory(prefix="nagham-mapping-") as scratch:
        if mapping.endswith(".gz"):
            plain = os.path.join(scratch, "mapping.txt")
            with gzip.open(mapping, "rb") as source, open(plain, "wb") as target:
                shutil.copyfileobj(source, target)
            mapping = plain
        # retrace takes the mapping as its first positional argument. It has no --mapping option:
        # it reads the flag itself as the file name and fails before retracing anything, which is
        # how both documented ways of choosing a mapping ended up blocked.
        return subprocess.call(retrace + [mapping, args.report])


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
