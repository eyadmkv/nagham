# Where this came from

- Upstream: `ParthJadhav/app-store-screenshots`, path `skills/app-store-screenshots`
- Repository: https://github.com/ParthJadhav/app-store-screenshots
- Commit of the directory when copied: `e889033b68f418952cc65ba897fe2b1ec63d1564` (9 December 2026)
- Licence: MIT, Copyright (c) 2026 Parth Jadhav. MIT is compatible with this repository's GPL-3.0; the files keep their notices.
- Copied by hand rather than with `npx skills add ParthJadhav/app-store-screenshots`: that CLI is real and works, but it installs to `.agents/skills/` plus a `skills-lock.json`, which is not where this repository keeps skills.

Contents: `SKILL.md`, `style-prompts/` (18 named styles plus `_QUALITY_BAR.md`), `style-prompts.md`,
`copy-ideas.md`, `iphone-duo.md`, `mockup.png`, `scripts/capture-iphone-duo.sh`, and `template/`,
the Next.js editor the skill copies into a project. `template/` is 6 MB of source; its own
`.gitignore` covers `node_modules`, `.next` and build output, and none of that is committed here.
