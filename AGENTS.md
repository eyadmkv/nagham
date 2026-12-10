# AGENTS.md

Instructions for any agent working in this repository. Read this file first, then the skills.

## Read the skills before you work

Every skill lives under `/skills/` in this repository. **Read all of them, in full, before you
start.** Not a skim, not the headings: open each `SKILL.md` and every reference file it points
to and read it through. If a skill has a `scripts/` directory, read what the scripts do before
running them. `skills/README.md` lists what is installed and why, and each skill's `SOURCE.md`
records where it came from and its licence.

There are 23 skills, in the order to read them for this app:

1. **`skills/mobile-design/`** (MIT, davila7): the platform-neutral principles. `SKILL.md` plus
   twelve references: touch-psychology, mobile-navigation, mobile-typography, mobile-color-system,
   mobile-performance, mobile-testing, mobile-debugging, platform-android, platform-ios,
   mobile-design-thinking, decision-trees, mobile-backend. Its `scripts/mobile_audit.py` is a
   React Native and Flutter analyser and does not apply here; read the Markdown.
2. **`skills/mobile-android-design/`** (MIT, wshobson): the Material 3 and Compose expression of
   those principles. `SKILL.md` plus android-navigation, compose-components, material3-theming.
3. **`skills/android-development/`** (MIT, dpconde): architecture and project shape. `SKILL.md`
   plus architecture, compose-patterns, gradle-setup, modularization, testing. It assumes Hilt
   and a multi-module tree; this app is one module with a plain container, so read it as the
   target shape, not as the current tree.
4. **`skills/motion-design/`** (MIT, LottieFiles): `SKILL.md`, `reference/timing-easing-tables.md`
   and `reference/quality-checklist.md` before any motion work, `director/choreography.md`
   before any staggered sequence. Its examples are web; where it gives a duration and
   `docs/DESIGN.md` §9 gives a spring, DESIGN.md wins.
5. **`skills/interaction-design/`**, **`skills/visual-design-foundations/`**,
   **`skills/design-system-patterns/`**, **`skills/accessibility-compliance/`** (MIT, wshobson):
   microinteractions, colour and type systems, tokens and theming, WCAG and mobile
   accessibility. Read the first two before designing a screen, the last one before shipping one.
6. **`skills/kotlin-coroutines-expert/`** (MIT, sickn33): structured concurrency, Flow, error
   handling. Read before touching a ViewModel or a repository.
7. **`skills/android/`** (Apache-2.0, Google's `android/skills`), thirteen of its forty-four:
   `build-system/agp/agp-9-upgrade`, `devtools/android-cli`, `jetpack-compose/adaptive`,
   `jetpack-compose/jetpack-compose-performance`, `navigation/navigation-3`,
   `navigation/navigation-event`, `performance/anr-audit-and-fix`, `performance/r8-analyzer`,
   `profilers/android-profiler`, `security/android-intent-security`,
   `security/android-permissions-security`, `system/edge-to-edge`, `testing/testing-setup`.
   Read the one that matches the code you are about to touch, in full, including its references.

8. **`skills/app-store-screenshots/`** (MIT, ParthJadhav): the store screenshot builder. `SKILL.md`
   plus `style-prompts/` (18 named styles and `_QUALITY_BAR.md`), `copy-ideas.md` and `template/`,
   the Next.js editor that composes captions and device frames and exports at Play's required
   sizes. Read it before making any store screenshot. It is a tool, not a design opinion: where a
   style prompt and `docs/DESIGN.md` disagree, DESIGN.md wins, and the screens in the deck come
   from `mockups/screens/`.

When a skill is added or removed, update `skills/README.md` and this list in the same commit. A
skill that is installed but not listed here, or listed but not installed, is a bug.

## Subagents

The 166 subagents from `eyadmkv/subagents` are copied into `.claude/agents/`, one folder per
collection category. Each file keeps its upstream frontmatter and name, so Claude Code loads them
as they are and you can ask for one by name. `INDEX.md` in `eyadmkv/subagents` says what every one
does. The copy is pinned to that repo at commit `6919d34`: updating it means copying a newer commit
in, never editing the files here.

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
