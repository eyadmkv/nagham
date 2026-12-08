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

## Crash blocker acceptance

- A deliberate uncaught exception in the main process shows the error screen, writes
  `cacheDir/share/last-crash.txt` with version, device, Android level and timestamp, and
  exits without a loop.
- An exception thrown inside the crash screen itself exits with the system handler; the
  screen is never shown twice in one process.
- The handler is not installed in `:crash` (unit test on the process-name check).
- Restart returns to the last tab, the library rescans, and playback resumes within one
  track change of where it died.
- Share produces a plain-text intent carrying the trace, with the `FileProvider` grant.
- About → crash log shows the last trace after a cold start.
- The crash path makes no network call, proven by a test that fails on any socket opened
  from the reporter.

## Update gate acceptance

- Manifest validation: bad version string, non-https URL, wrong host and a bad checksum are
  each treated as "no update" with no crash and no user-visible error.
- Newer `versionCode` shows the soft sheet; `mandatory: true` shows the blocking gate; equal
  or older shows nothing.
- Download: a checksum mismatch deletes the partial file and reports failure; a good download
  installs in place through `PackageInstaller` and keeps the app's data.
- `canRequestPackageInstalls()` false routes to the unknown-sources settings and resumes on
  return.
- Offline, HTTP 500, timeout and malformed JSON all leave the app opening normally, with no
  dialog on launch.
- Two launches inside six hours produce one check; the manual check in Settings always runs.
- When the installer is `com.android.vending`, the manifest check returns null.
- The manifest is the only network request the app makes, asserted by the same socket test
  used for the crash path, run over a full session.

## No-glyph lint

The icon rule in `DESIGN.md` section 16 is enforced by a build check, not by review.

**What it scans.** Every `res/values*/strings.xml`, every Kotlin and Compose source, and every
`.json` copy file, for characters that are pictographs, dingbats, arrows, bullets, geometric
marks or emoji: U+2190–U+2BFF, U+1F000–U+1FAFF, U+2713, U+2714, U+2717, U+00D7, U+2022,
U+2026, U+25A0–U+25FF, U+266A, U+266B, U+FE0F, and any character whose Unicode category is
`So`, `Sk` or `Sm` when it appears outside a numeric or mathematical context.

**What it fails on.** A hit anywhere except an explicit allowlist entry. The allowlist is for
punctuation that is genuinely typography: the interpunct `·` in metadata lines, the Arabic
comma and question mark, the en dash. Everything else fails with `file:line: U+2713 CHECK MARK
is a glyph; use an ImageVector`.

**Where it runs.** `./gradlew lintNoGlyphs` as part of `check`, so CI fails before a build is
produced. A pre-commit hook runs the same task on staged files.

**Second check, same task.** Every clickable `Image`/`Icon` must carry a `contentDescription`
or an explicit `contentDescription = null` with a comment saying it is decorative. An
icon-only control with neither fails.

## Icon set audit

Run once when the set is assembled and again whenever a glyph is added:

- Every icon sits on the 24×24 grid with 2dp padding inside its box.
- Stroke is 1.8 at 24dp for the set, drawn as vectors, no raster.
- Round caps and joins everywhere; no mixed square/round within one icon.
- No two icons share a silhouette; at 16dp the set is still distinguishable.
- No filled glyphs except the primary play/pause.
- Each icon's name matches its single meaning in the app.
