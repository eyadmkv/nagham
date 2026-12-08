# TESTING.md

The app is one module, so the test strategy is layered rather than modular: fast tests for
logic, screenshot tests for the look, and a short list of things only a real device can
prove.

## 1. Unit tests (JVM)

- `MediaStoreRepository`: the scan filter (music-only, >30s), sort orders, folder grouping
  from `RELATIVE_PATH`, and the mapping to `Track`/`Album`/`Artist`.
- `M3uParser` / `M3uWriter`: UTF-8 and legacy-charset files, relative and absolute entries,
  `#EXTINF` with and without artist, missing files, duplicate entries, round-trip equality.
- Playlist reconciliation: tracks that vanish are marked unavailable, not deleted; a track
  that returns becomes available again.
- Search matching: diacritic-insensitive, alef/ya normalisation, Arabic-Indic digit input.
- Time formatting: Arabic-Indic numerals, tabular alignment, elapsed + remaining always
  equal to duration.
- View models with a fake repository: each screen's `UiState` for loading, content, empty,
  no-permission and error.

## 2. Screenshot tests (the look)

This is the part that keeps the build honest against `../mockups/screens/`.

- Render each of the seven screens in Robolectric/Paparazzi at 360×780dp, 3× density,
  with the committed warm scheme and a fixed fake library (the same album art and track
  names the mockups use, from `../mockups/art/`).
- Compare against `../mockups/screens/NN-*.png` with a small per-pixel tolerance, and fail the
  build on drift.
- Golden images are regenerated only when a design change is approved, and the mockups are
  updated in the same commit. A build that changes the look without changing the mockups is
  a failing build.
- A second run with the cool scheme (`-b` renders) checks that no screen has a hardcoded
  colour: anything that does not re-theme shows up as a diff.

## 3. RTL checks

- Instrumented: every screen renders with `LayoutDirection.Rtl`, and a test asserts the
  transport order (previous on the right, next on the left), that the slider fills from the
  right, and that elapsed sits right of remaining.
- Text tests assert Arabic-Indic digits in times, counts and durations, and that Latin
  content is bidi-isolated.
- Long-title fixtures: a 60-character Arabic title, a 60-character Latin title, a mixed
  one, and one with parentheses and a number, so truncation is proven rather than assumed.

## 4. Device tests

- Scan: 2,000 tracks on internal storage plus a card; measure time and assert the counts.
- Permission: deny, grant, revoke while the app is open, and partial (folder) grants.
- Playback: screen off, headphones unplugged, audio focus loss to a call, Bluetooth
  reconnect, a file deleted mid-playback.
- Process death: search query, scroll position and player state restore.
- Transitions at 60fps on a mid-range device, checked with Macrobenchmark frame timing.

## 5. CI

- `./gradlew test` and the screenshot suite on every pull request.
- The screenshot job uploads the diff images as artifacts so a regression is visible, not
  just red.
- A lint gate for hardcoded strings (`HardcodedText`) and for any added permission, so the
  no-network rule cannot be broken quietly.
