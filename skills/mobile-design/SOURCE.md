# Where this came from

- Upstream: `davila7/claude-code-templates`, path `cli-tool/components/skills/creative-design/mobile-design`
- Repository: https://github.com/davila7/claude-code-templates
- Commit of the directory when copied: `1deb97c72161` (2026-01-25)
- Licence: MIT, Copyright (c) 2025 Daniel (San) Ávila. MIT is compatible with this repository's GPL-3.0; the files keep their notices.
- Copied by hand rather than with `npx skills add davila7/claude-code-templates/mobile-design`, which resolves the repo root and reports `SKILLS_NO_VALID_SKILLS` because the skill lives under `cli-tool/components/skills/creative-design/`.

`scripts/mobile_audit.py` is a read-only analyser: no network, no subprocess, no writes. It scans React Native and Flutter sources, so it does not apply to this Kotlin/Compose app as-is; the Markdown references do.
