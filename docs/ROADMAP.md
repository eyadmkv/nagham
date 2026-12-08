# ROADMAP.md

Four phases. Each one ends with something that can be looked at on a phone and compared to
`mockups/screens/`. Nothing in a later phase starts before the earlier one is signed off.

## Phase 1 — the app plays music (foundation)

- Project setup: Kotlin, Compose, Material 3, min SDK 26, version catalog, Hilt, no network
  permission in the manifest.
- Theme: Cairo typography, the M3 shape scale from `DESIGN.md`, `dynamicDarkColorScheme`
  with the committed warm scheme as fallback below Android 12.
- Permission flow and MediaStore scan with the filter from `ARCHITECTURE.md`.
- Library screen (track list only), Album screen, playback through Media3 with a
  `MediaSessionService`.
- Mini player, and Now Playing with working seek, transport and queue advance.
- **Done when:** a real device with a real library can browse albums, play a track, seek,
  skip, and keep playing with the screen off.

## Phase 2 — all seven screens

- Home: continue card, shelves, most played.
- Library: chips for albums, artists, folders, recently added.
- Queue sheet: reorder, remove, jump.
- Folders: storage tree, counts, rescan with progress and result.
- Search: query, chips, grouped results, empty and no-results states.
- Playlists: create, rename, add/remove, reorder.
- Settings: sort order, resume toggle, rescan, about.
- Every empty, error and long-title state from `screens/`.
- **Done when:** every screen in `mockups/screens/` exists in the build and matches it
  within 2dp in the screenshot suite.

## Phase 3 — the feel

- Motion: container transform mini → Now Playing as a draggable, interruptible transition;
  shared-axis album → player; sheet springs with rubber-banding; fade-through tabs; artwork
  cross-fade on track change.
- Translucency: frosted mini player and queue sheet, top app bars frosting as content
  scrolls beneath, artwork running under the status bar.
- Large-title collapse on Home and Library.
- Swipe on artwork for next/previous, with the artwork following the finger.
- Haptics at the moments listed in `DESIGN.md`.
- `.m3u` import and export, both directions, with unmatched-entry reporting.
- Performance pass: cold start, scan time, frame timing on the transitions, list
  recycling in the library and queue.
- **Done when:** the build feels like the mockups moving, and the phase-3 checks in
  `TESTING.md` pass on a mid-range device.

## Phase 4 — release

- Signing config with the keystore outside the repo, version code scheme, R8 rules.
- Screenshot CI comparing builds to `mockups/screens/` on every PR.
- Accessibility pass: TalkBack labels for every control, 48dp targets, contrast checks on
  both schemes, reduce-motion fallbacks.
- Play Console: listing copy, screenshots from the real build, data-safety form (no data
  collected, no network), content rating.
- Privacy page and APK hosting alongside the portfolio, as with Tessera.
- **Done when:** a signed release build is installed from Play on the user's own phone and
  the seven screens still match the mockups.

## Crash blocker — ships with the first installable build

Not a phase-4 nicety: the first build anyone installs from the portfolio has no adb behind
it, so the error screen has to exist before that build does.

- `CrashReporter`: handler installed in `Application.onCreate`, skipped in `:crash`, trace
  file with the version and device header, single-launch guard, process killed after.
- `CrashActivity` in its own process, plain views only, states for checking, update
  available, up to date and offline.
- Restart, and share-the-details through a `FileProvider`.
- About → crash log, so a trace can be read after a cold start.
- **Done when:** a thrown exception opens the screen, restart returns to a working app, the
  trace is shareable, and a failure inside the screen itself exits instead of looping.

## Update gate — before the first public APK

- Manifest endpoint on the portfolio, validation of version, host and checksum.
- Check on launch with a six-hour floor, plus a manual check in Settings.
- Soft sheet for a normal release; blocking gate for a breaking one.
- Download with progress, SHA-256 verification, `PackageInstaller` session install, the
  unknown-sources permission flow.
- Stand down to Play In-App Updates when the installer is Play.
- **Done when:** an older build updates itself in place from a hosted APK and keeps its
  library, playlists and history, and a start with no network behaves exactly like a normal
  launch.

## Phase 5 (optional) — YouTube Music, with gates

Not part of v1 and not started. It is written down because it changes the licence, the
privacy promise and the distribution of the whole app, so it has to be a decision, not a
feature added quietly. Facts behind it are in `ARCHITECTURE.md` and `RELEASING.md`.

**Gate 1 — licence and distribution.** He accepts that reusing Metrolist's GPL-3.0 protocol
work makes the app GPL-3.0, that the full source of every build is published, and that this
build cannot ship on Play. If any of those is a no, the phase stops here, or becomes a
separate GPL-3.0 app with its own package name.

**Gate 2 — accounts and privacy.** He decides whether sign-in exists (anonymous browsing
only, or a real account), what is stored on the device, and rewrites the privacy promise
accordingly. The network stops being the single exception and becomes a core capability.

**Gate 3 — technical proof.** A spike, before any screen changes: one search, one album
browse, one track playing through Media3 from an InnerTube-resolved stream, in a throwaway
module. If that does not work cleanly, the phase ends there.

**If the gates pass:**

- Reuse Metrolist's API clients under GPL-3.0, credit them in About and the README, keep the
  upstream notices.
- Nagham's own work stays: every screen, the design system, the queue, the player, the local
  library. Streaming becomes a second source, never a replacement, so the offline app keeps
  working.
- New screens in the same system: a source switcher, a sign-in state, a streamed track
  indicator, and the offline-fallback state for a track that is not on the device.
- Distribution: APK from the portfolio plus GitHub releases, self-updating through the update
  gate; no Play listing for this build.

## Later, if he wants it

Light theme pass. English strings. Android Auto. Widgets. Lyrics from embedded tags.
Playback speed and sleep timer.
