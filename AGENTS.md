# AGENTS.md

Instructions for any agent working in this repository. Read this file first, then the skills.

## Read the skills before you work

Every skill lives under `/skills/` in this repository. **Read all of them, in full, before you
start.** Not a skim, not the headings: open each `SKILL.md` and every reference file it points
to and read it through. If a skill has a `scripts/` directory, read what the scripts do before
running them.

- `skills/mobile-design/SKILL.md` is the entry point for the mobile design skill, with its
  references (`touch-psychology.md`, `mobile-navigation.md`, `mobile-typography.md`,
  `mobile-color-system.md`, `mobile-performance.md`, `mobile-testing.md`, `mobile-debugging.md`,
  `platform-android.md`, `platform-ios.md`, `mobile-design-thinking.md`, `decision-trees.md`,
  `mobile-backend.md`) and `scripts/mobile_audit.py`. Read the Markdown; the audit script is
  written for React Native and Flutter, so on this Kotlin/Compose app it informs nothing on its
  own.
- `skills/mobile-design/SOURCE.md` records where the skill came from and its licence.
- When a new skill is added under `/skills/`, read it in full the same way, and add its entry
  here.

A skill that was not read is not applied. If a skill contradicts a rule below, the rule below
wins and the conflict gets reported rather than silently resolved.

## Hard rules for this repository

- **Identity.** The application id is `com.eyadmkv.nagham`. The package names, the signing
  config and the update manifest all key off it; do not change it.
- **Licence.** GPL-3.0 from the first commit. Every published build owes its corresponding
  source to whoever receives it: a public tag, or a source archive beside the APK. Read
  `docs/RELEASING.md` before any release; it also covers why this app is distributed outside
  Play, and the innertubex obligation when the streaming phase lands.
- **Icons.** No Unicode or emoji glyphs in the UI. Every icon is a Lucide vector in
  `res/drawable`, wired through `Ic`. `scripts/check_no_unicode_icons.py` is the check, and
  `scripts/lucide_to_vectors.py` is how the vectors are generated.
- **Mockup parity before every release.** Render every screen with the screenshot harness, build
  the side-by-side sheets with `scripts/mockup_sheets.py`, compare each screen against its
  **latest** mockup, fix what differs, re-render, and send the sheets with the release. This is
  item 2 of the release checklist in `docs/RELEASING.md`; it is not optional and it is not a
  one-off.
- **Arabic first.** Arabic is the default language, RTL the default direction, Arabic-Indic the
  default digits. English ships too (ar, ar-EG, en). Every string lives in resources, never in
  Kotlin.
- **No monetisation.** No ads, no purchases, no subscriptions, no tracking, anywhere in the app
  or on the site.
- **Real assets only.** Every image lives in `mockups/`. No stock filler, no template
  gradients, no lorem.
- **The checklist never lies.** A release checklist ticks only what actually shipped. A
  checklist that lies is worse than a short one.
- **One report per release**, with the APK link and its hash. No progress chatter.
