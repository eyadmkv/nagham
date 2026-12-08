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
- Every empty, error and long-title state from `docs/screens/`.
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

## Later, if he wants it

Light theme pass. English strings. Android Auto. Widgets. Lyrics from embedded tags.
Playback speed and sleep timer.
