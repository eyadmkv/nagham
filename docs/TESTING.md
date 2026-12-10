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

- `ScreenshotTest` renders the real composables off-device with Robolectric at the mockup
  resolution, 360×780dp at 480dpi = 1080×2340px, with the committed warm scheme and a fixed
  fake library (the same album art and track names the mockups use, from `../mockups/art/`).
  It writes one PNG per screen to `app/build/screens/`.
- The test task empties `app/build/screens/` before every run, so a filtered or interrupted run
  cannot leave an older PNG behind for the conformance script to measure and pass. What the
  script sees is only what the run just drew; a screen with no render is a failure in check
  mode, not a silent pass.
- Each run also writes `app/build/screens/renders.json`: the commit Gradle read from git, whether
  the tree was clean, and the list of screens it drew. `--check` refuses a render set it cannot
  tie to HEAD, and says which case it hit, because a render drawn at an earlier revision can sit
  inside the pixel threshold and pass while showing the wrong screen. The cases are: no stamp,
  an unreadable stamp, a dirty tree, a tree whose cleanliness could not be read, an unreadable
  git, or a different commit. Each message says to run the tests again rather than printing a
  diff. `--allow-stale-renders` measures anyway and prints that the result proves nothing about
  HEAD; it is for a local look at a tree that is not ready to commit.
- Cleanliness has three answers, not two. `git status --porcelain --untracked-files=all` is asked
  for untracked files explicitly, because a `status.showUntrackedFiles=no` config would otherwise
  hide a new source file, and a status read that fails is stamped as unknown rather than clean.
  The conformance script asks the same question the same way, and refuses a render set when its
  own status read fails: a corrupt index makes `git status` exit non-zero while `rev-parse` and
  `ls-tree` still answer, and a failed status there is not a clean tree.
- `build/screens` is a declared output of the test task, so deleting it makes the task out of
  date instead of leaving the check with no stamp, and the task is never restored from the build
  cache: a cached run would hand the check a stamp from whichever commit filled the cache.
- What counts as a render source is the list in `scripts/mockup_conformance.py`, and the artwork
  under `mockups/art/` is on it. The harness loads every sleeve from there while it draws, so a
  commit that changes only a sleeve changes the pixels and has to move the tree hash that ties a
  render set to a commit. The mockup screens themselves stay off the list: redrawing one changes
  what a render is compared against, not the render.
- `scripts/mockup_conformance.py` puts each render beside the mockup that is the approved
  reference for that screen, measures the share of pixels that differ by more than 10 levels on
  any channel, and writes a side-by-side, a diff and the numbers into
  `app/build/mockup-conformance/`, with `summary.md` ranked by how far off each screen is.
  It reads each reference and the reference mapping once: the digest it records in the baseline
  is the digest of the bytes it decoded and measured, so a mockup replaced mid-run cannot be
  recorded with a number taken from the one before it.
- Which mockup is the reference is a record per screen in
  `mockups/conformance-references.json`: the file, the language, the state the render shows,
  and why a screen is pending. A screen whose approved design is being replaced is marked
  pending, is not measured, and cannot set a baseline. A golden taken from today's
  implementation proves stability, not fidelity.
- `mockups/conformance-baseline.json` holds the diff each measured screen had when the harness
  landed. `--check` fails when a screen drifts more than one percentage point past its
  baseline, so a change that moves a screen away from its mockup is a failing build. Nothing
  else regenerates the baseline: a design change updates the mockup and the baseline in the
  same commit. **A design change and its baseline re-record ship in the same pull request.**
  The check runs in CI on the renders the run itself drew, so a mockup that changes without the
  re-record turns the build red: the recorded digest no longer matches the file on disk, and
  the check refuses rather than measuring against a target the numbers were not taken from.
  That is the intended behaviour, not a flake. `--check` and `--write-baseline` are separate
  runs, and the script refuses to
  do both at once: a check that could rewrite the file it compares against would leave a
  passing number behind on a failing run. The write swaps a finished file in, so an
  interrupted update leaves the old baseline readable.
- A second run with the cool scheme (`-b` renders) checks that no screen has a hardcoded
  colour: anything that does not re-theme shows up as a diff.
- The script's own behaviour is tested by `scripts/test_mockup_conformance.py`, which needs no
  renders and no Gradle build: `python3 scripts/test_mockup_conformance.py`. Each case builds a
  throwaway git repository and a one-screen render set, and states the behaviour rather than the
  source: an artwork-only commit moves the render tree, a commit that changes only a mockup
  screen does not, a status that failed is refused, and the recorded digest belongs to the
  reference that was decoded.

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

Five workflows in `.github/workflows/`, each with one job that can fail on its own:

| Workflow | Runs | What it proves |
| --- | --- | --- |
| `build.yml` | push to main, every pull request | debug assembles, and release assembles with minification on |
| `lint.yml` | push to main, every pull request | `lintDebug` clean, report uploaded even on failure |
| `test.yml` | push to main, every pull request | `testDebugUnitTest`: plain JUnit plus Robolectric, then the conformance check on the screens that job just drew; reports and renders uploaded |
| `icons.yml` | push to main, every pull request | no Unicode character stands in for an icon |
| `release.yml` | a `v*` tag, or by hand | the APK is signed with the release key and the source ships with it |

- **One task, two kinds of test.** `testDebugUnitTest` runs the plain JUnit tests and the
  Robolectric ones together; `testOptions.unitTests.isIncludeAndroidResources = true` is what
  gives Robolectric the merged manifest and resources. Robolectric's runtime image is cached
  between runs, keyed on `gradle/libs.versions.toml`.
- **Instrumented tests** run on an emulator in `test.yml` on main and on request, not on every
  pull request: they need KVM, and the pull request loop should stay fast.
- **The screenshot suite** is the Robolectric harness in `test.yml`: the `screens` job draws every
  screen on the head commit, and the comparison step right after it is the gate.
- **The conformance check is a gate in CI**, not a local ritual. `python3
  scripts/mockup_conformance.py --check` runs on the renders the `screens` job just drew, with
  numpy and pillow installed on the runner, and it fails the build. A red run uploads the
  side-by-side and diff sheets with the renders, so the failure shows where a screen moved.
  Because the check measures only the set that run drew, it also proves the render set is the
  head commit's rather than something left on a runner.
- **Lint is a gate**, not advice: hardcoded strings and any added permission fail it, so the
  no-network rule cannot be broken quietly.
- **The icon check** is `scripts/check_no_unicode_icons.py` and it runs locally too:
  `python3 scripts/check_no_unicode_icons.py .` It already caught four check marks used as
  glyphs in the palette mockup, which are now a vector icon.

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
