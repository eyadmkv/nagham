#!/usr/bin/env python3
"""Fail the build on any Unicode character used as an icon.

Nagham draws every icon as a vector path, in a drawable or an inline SVG. A
character from an emoji, symbol, arrow or dingbat block standing in for one is a
build error: it renders differently on every OEM font, it cannot take the
theme's tint, it cannot be mirrored for RTL, and TalkBack reads it out loud as
punctuation.

Arabic letters, Latin letters, digits in either numeral system and ordinary
punctuation are all fine. The ranges below are the ones that get pasted in as
glyphs.

Usage: python3 scripts/check_no_unicode_icons.py [paths...]
Exit 0 when clean, 1 when a glyph is found, 2 on a usage error.
"""
import os
import sys
import unicodedata

FORBIDDEN = [
    (0x2190, 0x21FF, "arrows"),
    (0x2300, 0x23FF, "misc technical"),
    (0x2460, 0x24FF, "enclosed alphanumerics"),
    (0x2500, 0x257F, "box drawing"),
    (0x2580, 0x259F, "block elements"),
    (0x25A0, 0x25FF, "geometric shapes"),
    (0x2600, 0x26FF, "misc symbols"),
    (0x2700, 0x27BF, "dingbats"),
    (0x2B00, 0x2BFF, "misc symbols and arrows"),
    (0xFE00, 0xFE0F, "variation selectors"),
    (0x1F000, 0x1FAFF, "emoji and pictographs"),
    (0xE000, 0xF8FF, "private use area"),
    (0xF0000, 0xFFFFD, "private use plane 15"),
]

EXTENSIONS = {
    ".kt", ".kts", ".java", ".xml", ".html", ".css", ".js", ".jsx", ".ts",
    ".tsx", ".svg", ".json",
}

SKIP_DIRS = {
    ".git", "build", "__pycache__", "node_modules", ".gradle", ".idea",
    "downloads", ".kotlin",
}

# This file names the ranges, so it is the one file exempt from them.
ALLOWLIST = {"scripts/check_no_unicode_icons.py"}

# The app-store-screenshots editor is vendored third-party source, not our UI: the skill's copy
# and the one the store deck runs from. Its arrows and glyphs are the author's, not ours to redraw.
VENDORED = ("skills/app-store-screenshots/", "mockups/store/src/")


def forbidden(character):
    codepoint = ord(character)
    for low, high, why in FORBIDDEN:
        if low <= codepoint <= high:
            return why
    return None


def walk(root):
    for directory, subdirectories, filenames in os.walk(root):
        subdirectories[:] = [d for d in subdirectories if d not in SKIP_DIRS]
        for filename in filenames:
            if os.path.splitext(filename)[1].lower() in EXTENSIONS:
                yield os.path.join(directory, filename)


def main(argv):
    roots = argv[1:] or ["."]
    problems = 0
    for root in roots:
        if not os.path.exists(root):
            print("no such path: " + root, file=sys.stderr)
            return 2
        for path in walk(root):
            relative = os.path.relpath(path).replace(os.sep, "/")
            if relative in ALLOWLIST or relative.startswith(VENDORED):
                continue
            try:
                with open(path, encoding="utf-8") as handle:
                    lines = handle.readlines()
            except (UnicodeDecodeError, OSError):
                continue
            for number, line in enumerate(lines, 1):
                for column, character in enumerate(line, 1):
                    why = forbidden(character)
                    if why is None:
                        continue
                    problems += 1
                    print(
                        "{}:{}:{}: U+{:04X} {} - {}. Draw it as a vector icon.".format(
                            relative, number, column, ord(character),
                            unicodedata.name(character, "unknown"), why,
                        ),
                        file=sys.stderr,
                    )
    if problems:
        print("\n{} Unicode icon glyph(s) found.".format(problems), file=sys.stderr)
        return 1
    print("no Unicode icon glyphs found")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
