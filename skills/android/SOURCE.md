# Where this came from

- Upstream: `android/skills` (Google's Android agent skills)
- Repository: https://github.com/android/skills
- Commit copied: `3b5552aefa4cdf0fe5996a002ff4dea7f0e14fe9` (2026-12-08)
- Licence: Apache-2.0. The full text is `skills/android/LICENSE.txt`, kept beside the skills. Apache-2.0 is compatible with this repository's GPL-3.0.
- Copied as published: the 44 directories that contain a `SKILL.md`, with their `references/` and `scripts/`. Only the repository's own packaging (`.github/`, `.claude-plugin/`, `.agents/`, `.codex-plugin/`, `README.md`) was left out.

The upstream tree is grouped by area (`build-system/`, `jetpack-compose/`, `navigation/`, `performance/`, `media/`, `testing/`, `system/`, `security/`, `profilers/`, `play/`, `identity/`, `device-ai/`, `camera/`, `cars/`, `migration/`, `tv/`, `wear/`, `xr/`). That layout is kept, so a path here mirrors the upstream path exactly.

Some skills carry `scripts/` with Python. Read a script before running it; nothing in this repository runs them automatically.
