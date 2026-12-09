# Where this came from

- Upstream: `LottieFiles/motion-design-skill`
- Repository: https://github.com/LottieFiles/motion-design-skill (the page he sent, qai.io/skills/lottiefiles/motion-design-skill, is a listing for this repo, not the source itself)
- Commit copied: `d77a9fc8cb371cab1ba5420df5bfd232cd14c9bb`
- Licence: MIT, stated in the repository's `LICENSE` and in the skill's own front matter. MIT is compatible with this repository's GPL-3.0.
- Copied as published: `skills/motion-design/` in full (SKILL.md, `director/`, `patterns/`, `reference/`). Only the repository's README and `.gitignore` were left out.

## What it is, and what it is not

It is motion direction: timing and easing tables, choreography, the Disney principles as applied to UI, entrance and exit patterns, state feedback, ambient loops, and a quality checklist. The examples lean web (CSS, Framer Motion, GSAP, Lottie), but the timing, easing and choreography rules are medium-neutral.

It does not know Compose. Where it gives a duration or an easing curve and this app's `docs/DESIGN.md` §9 gives a spring, DESIGN.md wins: the app moves on springs, and a spring has no duration to copy.

## How it is used here

- `reference/timing-easing-tables.md` and `reference/quality-checklist.md` are the two to read before any motion change.
- `patterns/state-feedback.md` and `patterns/entrance-exit.md` cover the press, toggle and sheet moments this app already has.
- `director/choreography.md` is the one that matters for staggered sequences, such as the nav pill's geometry moving before its indicator appears.
