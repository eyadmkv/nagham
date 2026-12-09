# Where this came from

- Upstream: `dpconde/claude-android-skill`
- Repository: https://github.com/dpconde/claude-android-skill
- Commit copied: `edfca5e36ceb7532708c28fd2fd5215a9f01d105`
- Licence: MIT, Copyright (c) 2025 David Perez. The text is `skills/android-development/LICENSE`; MIT is compatible with this repository's GPL-3.0.
- Copied as published: `SKILL.md`, `references/` (architecture, compose-patterns, gradle-setup, modularization, testing), `scripts/generate_feature.py`, `assets/templates/`. The upstream `README.md` and `.gitignore` were left out.

## Overlap with the other skills in this repo

This skill covers Android architecture and project setup: MVVM, Hilt, Room, multi-module layouts, version catalogues, and a script that scaffolds a feature. Nothing in `skills/android/` (Google's collection) covers architecture or modularization, so it is complementary, not a duplicate, and both stay.

Where they do touch, this is the split:
- `references/testing.md` here and `skills/android/testing/testing-setup` both talk about tests. Read this one for the test strategy and layering, the Google one for the current testing libraries and setup.
- `references/compose-patterns.md` here and the `skills/android/jetpack-compose/` skills both cover Compose. Read this one for how state and ViewModels are shaped, the Google ones for Compose-specific APIs, adaptive layouts and performance.
- `references/gradle-setup.md` here and `skills/android/build-system/agp/agp-9-upgrade` both touch Gradle. This one is the baseline setup; the Google one is the AGP 9 migration.

One caveat for this app: the guidance assumes Hilt and a multi-module layout, and Nagham today is a single module with a plain app container. Read it as the target shape, not as a description of the current tree.
