#!/usr/bin/env python3
"""Check that the R8 mapping keeps every serializable model, and name it by its map id.

1.0.16 crashed on open with

    kotlinx.serialization.SerializationException: Serializer for class 'wg0' is not found

because no serializer was generated at all, and kotlinx fell back to a reflective lookup by type.
The compiler plugin is applied now, but the second half of that failure is R8's: the generated
serializer is only reachable through a rule, so a release that strips it comes back with the same
exception under a new obfuscated name. Nothing in the build failed for 1.0.16; the phone did.

This script is the release-time check for that half. It reads the mapping R8 wrote and fails if any
`@Serializable` class in the app is missing its `$$serializer`, if the class itself was renamed
(which is what turns a report into `wg0`), or if the serializer's `serializer()` method is gone.
It also reads the `r8-map-id` out of the APK, which is the id a crash report carries: the mapping
is published under that id so a report from any version can be retraced.

That id is R8's own hash of the mapping content, not a sha256 of mapping.txt (a mapping rebuilt
from tag v1.0.16 reproduces the id 610351a3... of the APK that shipped, while the file's sha256 is
different), so do not "fix" the id check into a sha256 of the file.

Usage: python3 scripts/check_r8_mapping.py MAPPING [--apk APK] [--src DIR]
Exit 0 when every model is kept, 1 when one is not, 2 on a usage error.

The last line of stdout is `map-id=<hash>` when an APK was given.
"""
import argparse
import os
import re
import sys
import zipfile

MAP_ID = re.compile(rb"r8-map-id-([0-9a-f]{64})")
CLASS_LINE = re.compile(r"^(\S+) -> (\S+):$")
MEMBER_LINE = re.compile(r"^ {4}(.+?) -> (\S+)$")
SERIALIZABLE = re.compile(r"@(?:kotlinx\.serialization\.)?Serializable\b")
DECLARATION = re.compile(
    r"\b((?:data\s+|sealed\s+|abstract\s+|open\s+|value\s+|enum\s+|annotation\s+)*"
    r"(?:class|object|interface))\s+([A-Za-z_][A-Za-z0-9_]*)"
)
PACKAGE = re.compile(r"^package\s+([\w.]+)", re.MULTILINE)


def serializable_classes(src_root):
    """Every @Serializable class the app declares: {fully qualified name: is an enum}."""
    found = {}
    for directory, _, files in os.walk(src_root):
        for name in files:
            if not name.endswith(".kt"):
                continue
            path = os.path.join(directory, name)
            with open(path, encoding="utf-8") as handle:
                text = handle.read()
            if not SERIALIZABLE.search(text):
                continue
            package = PACKAGE.search(text)
            prefix = package.group(1) + "." if package else ""
            for annotation in SERIALIZABLE.finditer(text):
                # The declaration is on one of the next few lines: annotations may be stacked.
                tail = text[annotation.end():]
                declaration = DECLARATION.search(tail[:400])
                if declaration is None:
                    continue
                found[prefix + declaration.group(2)] = "enum" in declaration.group(1).split()
    return found


def parse_mapping(path):
    """{original class: (obfuscated class, [(original member, obfuscated member)])}."""
    classes = {}
    current = None
    with open(path, encoding="utf-8", errors="replace") as handle:
        for line in handle:
            line = line.rstrip("\n")
            class_match = CLASS_LINE.match(line)
            if class_match:
                current = (class_match.group(1), [])
                classes[class_match.group(1)] = (class_match.group(2), current[1])
                continue
            member_match = MEMBER_LINE.match(line)
            if member_match and current is not None:
                current[1].append((member_match.group(1), member_match.group(2)))
    return classes


def map_id_of(apk):
    with zipfile.ZipFile(apk) as archive:
        for entry in archive.namelist():
            if not re.match(r"classes\d*\.dex$", entry):
                continue
            found = MAP_ID.search(archive.read(entry))
            if found:
                return found.group(1).decode()
    return None


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("mapping", help="app/build/outputs/mapping/release/mapping.txt")
    parser.add_argument("--apk", help="the release APK, to read the r8-map-id from")
    parser.add_argument("--src", default="app/src/main/kotlin", help="Kotlin source root")
    args = parser.parse_args(argv)

    if not os.path.isfile(args.mapping):
        print("no mapping at " + args.mapping, file=sys.stderr)
        return 2

    classes = parse_mapping(args.mapping)
    models = serializable_classes(args.src)
    if not models:
        print("no @Serializable class found under " + args.src, file=sys.stderr)
        return 2

    problems = []
    for name in sorted(models):
        is_enum = models[name]
        obfuscated = classes.get(name)
        if obfuscated is None:
            problems.append(name + " is not in the mapping at all")
            continue
        if obfuscated[0] != name:
            problems.append(
                name + " was renamed to " + obfuscated[0]
                + "; a report from this build would name the obfuscated class"
            )
        accessors = list(obfuscated[1]) + list(classes.get(name + "$Companion", ("", []))[1])
        generated = classes.get(name + "$$serializer")
        if is_enum:
            # An enum has no generated serializer class: kotlinx builds an EnumSerializer from the
            # constants, in the accessor or a cached field. Any surviving reference to it is what
            # keeps the enum serializable, so that is what is checked.
            if not any("serializer" in member.lower() for member, _ in accessors):
                problems.append(
                    name + " is an enum with no serializer reference left in it or its companion"
                )
            continue
        if generated is None:
            problems.append(name + "$$serializer was removed: the reflective lookup is back")
            continue
        if generated[0] != name + "$$serializer":
            problems.append(name + "$$serializer was renamed to " + generated[0])
        kept = [member for member, _ in generated[1]]
        # A substring test is not enough: "serialize(" sits inside "deserialize(", so a mapping
        # that lost serialize() but kept deserialize() passed. The name has to start a token, and
        # the lookbehind allows the line-number prefix a mapping entry carries.
        for needed in ("getDescriptor", "serialize", "deserialize"):
            pattern = re.compile(r"(?<![A-Za-z0-9_$])" + needed + r"\(")
            if not any(pattern.search(member) for member in kept):
                problems.append(name + "$$serializer lost " + needed + "()")

    for name in sorted(models):
        print("mapped  " + name + " -> " + classes.get(name, ("missing", []))[0])

    if args.apk:
        found = map_id_of(args.apk)
        if found is None:
            problems.append("no r8-map-id in " + args.apk + "; the APK is not a minified build")
        else:
            print("map-id=" + found)

    if problems:
        for problem in problems:
            print("FAIL  " + problem, file=sys.stderr)
        return 1
    print("ok    " + str(len(models)) + " serializable classes kept, with their serializers")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
