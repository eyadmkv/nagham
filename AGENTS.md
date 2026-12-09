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
- `skills/android/` holds Google's Android agent skills, copied as published from
  `android/skills` (Apache-2.0, commit recorded in `skills/android/SOURCE.md`). Read every
  `SKILL.md` in full before you work, and read the references a skill points to before you
  work in that area. The areas:
  - `build-system/`: `build-system/agp/agp-9-upgrade`
  - `camera/`: `camera/camerax`
  - `cars/`: `cars/android-for-cars-parked-apps`
  - `device-ai/`: `device-ai/appfunctions`, `device-ai/litert/litert-lm`, `device-ai/litert/litert-runtime`, `device-ai/ml-kit-genai-decision`, `device-ai/ml-kit-genai-embedding`, `device-ai/ml-kit-genai-prompt-api`, `device-ai/mlkit-agent-api`
  - `devtools/`: `devtools/android-cli`
  - `identity/`: `identity/digital-credentials/credential-holder`, `identity/digital-credentials/credential-issuer`, `identity/digital-credentials/credential-verifier`, `identity/digital-credentials/phone-number-verification`, `identity/restore-credentials`, `identity/verified-email`
  - `jetpack-compose/`: `jetpack-compose/adaptive`, `jetpack-compose/ink/ink-app-builder`, `jetpack-compose/ink/ink-custom-brush-builder`, `jetpack-compose/jetpack-compose-performance`, `jetpack-compose/migration/migrate-xml-views-to-jetpack-compose`
  - `media/`: `media/media3-cast-integration`
  - `migration/`: `migration/ios-to-android`
  - `navigation/`: `navigation/navigation-3`, `navigation/navigation-event`
  - `performance/`: `performance/anr-audit-and-fix`, `performance/r8-analyzer`
  - `play/`: `play/engage-sdk-integration`, `play/play-billing-library-version-upgrade`, `play/play-policy-insights`
  - `profilers/`: `profilers/android-profiler`
  - `security/`: `security/android-intent-security`, `security/android-jni-security`, `security/android-permissions-security`
  - `system/`: `system/edge-to-edge`, `system/glance-appwidget-updates-and-memory`, `system/glance-canonical-layouts`
  - `testing/`: `testing/testing-setup`
  - `tv/`: `tv/leanback-to-compose-tv-migration`
  - `wear/`: `wear/wear-compose-m3`, `wear/wear-widgets`
  - `xr/`: `xr/display-glasses-with-jetpack-compose-glimmer`, `xr/projected-hardware`
  Several of these skills are specific to this app: `jetpack-compose/`, `navigation/`,
  `performance/`, `media/` (media3), `testing/`, `system/edge-to-edge`, `security/` and
  `build-system/agp`. Read those in full before touching the matching code. Some carry
  `scripts/`; read a script before running it.
- `skills/android/SOURCE.md` records the origin, commit and Apache-2.0 licence of the Android
  skills.
- `skills/motion-design/` (MIT, `LottieFiles/motion-design-skill`) is motion direction: timing and
  easing tables, choreography, the Disney principles applied to UI, entrance/exit and state
  feedback patterns, and a quality checklist. Read `SKILL.md`,
  `reference/timing-easing-tables.md` and `reference/quality-checklist.md` before any motion work,
  and `director/choreography.md` before any staggered sequence. It is medium-neutral but its
  examples are web; where it gives a duration and `docs/DESIGN.md` §9 gives a spring, DESIGN.md
  wins.
- `skills/mobile-android-design/` (MIT, `wshobson/agents`) is the Material 3 and Jetpack Compose
  expression of mobile design: Compose components, M3 theming, Android navigation. Read it with
  `skills/mobile-design/`: the principles there, the platform code here.
- `skills/mobile-ios-design/` (MIT, same repository) is iOS and SwiftUI guidance. This app is
  Android-only, so it is reference for the cross-platform interaction conventions DESIGN.md
  already borrows, not a source of rules. Its `SOURCE.md` says the same.
- `skills/android-development/` is a single skill on Android architecture and project setup
  (MVVM, Hilt, Room, multi-module, version catalogues, feature scaffolding), MIT, from
  `dpconde/claude-android-skill`. Read `SKILL.md` and its five references in full. It is the
  target shape for structure, not a description of the current single-module tree; where it
  overlaps the Google skills, `SOURCE.md` records which to read for what.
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
