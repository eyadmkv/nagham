# apple-design

- Source: dickwu/apple-design-skill
- URL: https://github.com/dickwu/apple-design-skill
- Commit: f3379aca87f2c25ce934a121aefc7c1d2e8b0cdb
- Licence: MIT (see `LICENSE`, Copyright (c) 2026 Peilin Wu)
- Installed: 2026-12-09

## What it is

A design reviewer grounded in Apple's Human Interface Guidelines: 123 pages pulled from
developer.apple.com with a routing table, an always-load set, a code-audit reference, a curated
Liquid Glass guide, an archived-guidelines summary, and `scripts/pull-hig.mjs` to regenerate the
references.

## How it is used here

As a **review lens for craft**, not as a platform specification. Nagham is Android/Compose and
Arabic-first, and the shape of every screen is fixed by `mockups/screens/`. Where this skill and
our mockups or Compose/Material disagree, the mockups and the platform win, and the disagreement is
worth writing down rather than silently following either.

What it is good for here: the accessibility, layout, typography, motion and right-to-left pages as
a checklist to review a screen against, and `references/code-audit.md` when auditing code. Its
right-to-left page agrees with what this repository already does - flip progress and navigation,
never flip numerals or artwork - which is a useful outside confirmation rather than a new rule.

It is not a source of Apple-flavoured components. It is not copied to the other apps; that is a
scope the owner has not given.
