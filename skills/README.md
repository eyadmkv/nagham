# Skills in this repository

What is installed, where it came from, and what was deliberately left out. `AGENTS.md` at the
repository root is the instruction: read every skill here in full before working.

## Installed (24 skills)

| Skill | Source | Licence | Why it is here |
| --- | --- | --- | --- |
| `apple-design/` | dickwu/apple-design-skill | MIT | Apple's HIG as a review lens: 123 guideline pages plus a right-to-left page that confirms our flip rules. Craft and accessibility checklist only - where it and our mockups or Compose/Material disagree, they win. Read the SOURCE.md before using it. |
| `mobile-design/` | davila7/claude-code-templates | MIT | Platform-neutral mobile design thinking: touch targets, thumb zones, gestures, performance habits. The principles. |
| `mobile-android-design/` | wshobson/agents | MIT | The Material 3 and Compose expression of those principles. |
| `android-development/` | dpconde/claude-android-skill | MIT | Architecture and project shape: MVVM, Room, modularization, version catalogues. Target shape, not the current tree. |
| `motion-design/` | LottieFiles/motion-design-skill | MIT | Timing and easing tables, choreography, quality checklist. Read before any motion change. |
| `interaction-design/` | wshobson/agents | MIT | Microinteraction patterns and the rules for press, toggle and scroll feedback. |
| `visual-design-foundations/` | wshobson/agents | MIT | Colour systems, spacing, iconography, typography systems. |
| `design-system-patterns/` | wshobson/agents | MIT | Tokens, theming architecture, component architecture. |
| `accessibility-compliance/` | wshobson/agents | MIT | WCAG and mobile accessibility: what an icon-only bar owes TalkBack. |
| `kotlin-coroutines-expert/` | sickn33/agentic-awesome-skills | MIT | Structured concurrency, Flow, error handling: how every screen gets its state. |
| `android/` (13 skills) | android/skills (Google) | Apache-2.0 | See below. |
| `app-store-screenshots/` | ParthJadhav/app-store-screenshots | MIT | Builds store screenshot decks: scaffolds a Next.js editor that sets captions, device frames and layered elements and exports at every required Play and App Store size. A tool, not a design opinion. |

Inside `skills/android/`, kept: `build-system/agp/agp-9-upgrade`, `devtools/android-cli`,
`jetpack-compose/adaptive`, `jetpack-compose/jetpack-compose-performance`,
`navigation/navigation-3`, `navigation/navigation-event`, `performance/anr-audit-and-fix`,
`performance/r8-analyzer`, `profilers/android-profiler`, `security/android-intent-security`,
`security/android-permissions-security`, `system/edge-to-edge`, `testing/testing-setup`.

Each skill carries its own `SOURCE.md` with origin, URL, commit and licence, except the Google
ones, which share `skills/android/SOURCE.md`.

## Left out, and why

- **`mobile-ios-design`** (wshobson) was installed on request, then removed: this app is
  Android-only, and HIG and SwiftUI guidance describes a platform this repository does not ship.
- **Google's `skills/android/`, 31 of 44 removed**: camera, cars, tv, wear, xr, device-ai, the six
  identity and credential skills, the three Play billing and policy skills, Glance widgets, the
  XML-to-Compose migration, Ink, Cast, `security/android-jni-security` (no JNI here), and
  `migration/ios-to-android`. None of them describes anything this app does, and a skill nobody
  reads is noise that makes the ones that matter harder to find.
- **`sickn33/agentic-awesome-skills`, all but one**: a catalogue of over ten thousand skills.
  `android-dev` and `android-jetpack-compose-expert` duplicate the Google set and the
  architecture skill less well; `android-ui-journey-testing` is a device-driven ADB harness,
  flagged `risk: critical`, and there is no device in this workflow; the APK split-signing and
  split-install audits assume split APKs, and this app ships one; `expo-ui-jetpack-compose`,
  `docker-compose` and the rest are other platforms entirely.
- **`wshobson/agents`, the other 179 skills**: backend, databases, kubernetes, web, React Native,
  SEO and the rest are not this app.
- **`davila7/claude-code-templates`' `scripts/mobile_audit.py`** is kept but not usable here: it
  analyses React Native and Flutter sources.
