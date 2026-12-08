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
- Release notes, the privacy page, and the APK hosted on the portfolio and as a GitHub
  release, with the source for that build published alongside it (see `RELEASING.md`).
- The update manifest pointed at the new build.
- **Done when:** a signed release build installs over the previous one on his own phone,
  updates itself from the manifest, keeps its library and playlists, and the screens still
  match the mockups.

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
- **Done when:** an older build updates itself in place from a hosted APK and keeps its
  library, playlists and history, and a start with no network behaves exactly like a normal
  launch.

## Phase 5 — YouTube Music

A real phase, planned in the same way as the others, and the reason the app is GPL-3.0 and
outside Play. The licence and the accounts decisions are made; what remains are the gates
below, in order, before any screen changes.

**Gate 1 — technical proof.** A spike in a throwaway module: one search, one album browse,
and one track playing through Media3 from a stream resolved against YouTube Music's
InnerTube API. If that does not work cleanly, the phase stops and the local player stands.

**Gate 2 — the account surface.** Decide and write down what a signed-in account means:
whether sign-in is optional (anonymous browsing by default), what is stored on the device,
what the library shows when a track exists both locally and on YouTube Music, and the
privacy page rewritten to say the app talks to YouTube on the user's behalf.

**Gate 3 — design.** The new screens in the same system, mocked and approved before code: a
source switcher, sign-in state, a streamed-track indicator, an offline fallback for a track
that is not on the device, and the queue when it mixes local and streamed items.

**Then:**

- Reuse Metrolist's InnerTube clients under GPL-3.0, credit them in About and the README,
  keep the upstream notices.
- Nagham's own work stays: every screen, the design system, the queue, the player, the local
  library. Streaming is a second source, never a replacement, so the offline app keeps
  working exactly as it does now.
- Distribution stays APK, from the portfolio and GitHub releases, self-updating through the
  update gate; the source for each build is published with it.
- **Done when:** a track from YouTube Music plays in the app with the same transport, queue
  and artwork behaviour as a local one, a local track still plays with no connection, and the
  source for the build is available to whoever receives it.

## Later, if he wants it

Light theme pass. English strings. Android Auto. Widgets. Lyrics from embedded tags.
Playback speed and sleep timer.

### innertubex is the dependency, not a fork

The streaming phase depends on `com.github.MetrolistGroup.innertubex:innertubex` (JitPack,
GPL-3.0) rather than vendoring Metrolist's source. Pin an exact tag, verify it first: the owner
quoted v0.11.9, the README install block shows v0.13.2. Gate three's subject is
`InnerTubeExtractor.extract(...)` returning a playable audio stream; everything above it
(player, cache, queue, downloads, UI states) is ours.

## Appearance — palette, font and digits (lands with phase 3)

Three deliverables, all in Settings under المظهر:

1. **Neutral chrome.** Surfaces, dividers, icons and type carry no brand hue. Colour comes from
   the cover on the player, the wallpaper on Home, or the chosen palette.
2. **Palettes.** Presets with provenance (Radix, IBM Carbon, Nord, Catppuccin, plus the
   cover-derived Auto) and a custom entry where one colour derives the rest. Contrast gate at
   4.5:1 text, 3:1 large type, 3:1 outlines; a failing palette is refused with its numbers.
   Design in `DESIGN.md` section 15, screens 20 and 21.
3. **Digits.** Its own setting beside the language, defaulting per locale but overridable, with
   CLDR's `defaultNumberingSystem` as the reference (`COPY.md`).

Gate: every screen re-renders under every preset without a hand-tuned exception, and the two
cover edge cases (pale and monochrome) pass the contrast gate on the player.

## Lyrics — word-synced, local first

Ships with phase 3, not phase 5: it is a sheet, not a source.

1. **Local first.** Embedded lyrics tag, then `.lrc` or `.ttml` beside the file. No network.
2. **Word-synced model.** Line, word, start and end times, plus a per-track offset. Renders
   line-synced sources as whole lines; word-synced sources word by word.
3. **A provider chain, opt-in.** Not one service: LRCLIB, lrc.red (formerly BiniLyrics), Unison,
   SimpMusic, Megalobiz and Better Lyrics, in that order, with LyricsPlus off by default behind
   "experimental sources". Genius is metadata only and KuGou is not shipped at all. Each source's
   identity requirement, terms and attribution duty is in `specs/lyrics-providers.md`, and the
   badge on the lyrics screen is where the credit happens. Cached in Room: 30 days for hits, 7 for
   misses, 5 MB LRU cap, cancellable, skipped when offline or when the toggle is off.
4. **Native implementation, not a port.** `binimum/am-lyrics` (MPL-2.0) is the behavioural
   reference for Apple Music's word-by-word rendering. It is a Web Component, so nothing of it
   is reused in Kotlin; see `RELEASING.md` for what that means for the licence.

Gate: a word-synced track highlights the right word at 60Hz with no layout shift, the badge
names the source whenever provider data is shown, and the proxy log is empty when fetching is off.

## Phases 6–9 — after streaming, each with its own gate

These come from studying BitChord's feature list. Each one is written as a phase with a gate
so it cannot be half-built, and each names the screens it changes, because a feature that needs
no screen change is either trivial or invisible.

None of them is a paid tier. Nagham has no monetisation anywhere: nothing is sold, nothing is
upgraded, and no screen carries a price or an offer.

### Phase 6 — Higher stream quality when signed in

- **Gate:** phase 5 done, an account link that has survived seven days, and a playback
  history long enough to notice a regression (50 plays).
- **What:** a quality setting of Auto / عالي / عادي, mapped to what the source actually
  offers; the live codec and bitrate shown in Now Playing's overflow so a downgrade is never
  silent; a badge on the source row when the account is signed in.
- **Fallback when not signed in:** 128 kbps Opus, stated on the source row rather than hidden,
  and the quality row is disabled with the reason ("يتطلب تسجيل الدخول").
- **Changes:** Settings → يوتيوب ميوزيك gains جودة البث; Now Playing's overflow gains the
  live bitrate; Home's source row shows "عالي · ٢٥٦".
- **Not in it:** lossless and USB-DAC bit-perfect output. Those need add-on sources we do not
  have and a hardware test bench we cannot run.

### Phase 7 — Offline downloads of streamed tracks

- **Gate:** streamed playback stable for a release, plus a storage budget the user can see.
- **What:** download a track, an album or a playlist from a connected source into a folder the
  user picks, with the size shown before it starts, and a queue that survives the process
  being killed (resume, not restart).
- **Eviction:** least-recently-played first, never a track inside a playlist the user marked
  for offline, never the track that is playing or queued next. A download counts as complete
  only when its size and hash match.
- **Changes:** Library gains a المحمّل section; album and playlist headers gain a download
  control; Settings gains التحميلات (quality, Wi-Fi only, storage used, clear all).
- **The conflict to respect:** a downloaded stream and a local file are two sources. They do
  not merge into one list without a marker, exactly as `specs/sources.md` says.

### Phase 8 — Autoplay and radio

- **Gate:** streaming plus a play history of 50 tracks, because without history the seed is a
  guess.
- **What:** when the queue ends, continue with a radio seeded from the last track, or with the
  last 30 days of plays. Whatever it picks appears as a real queue item ("راديو من …") before
  it plays, so nothing starts that the user cannot see coming. Off by default.
- **Changes:** Queue gains the seeded item and a way to remove it; Now Playing's queue count
  includes it; Settings gains التشغيل التلقائي.
- **Not in it:** a recommendation feed on Home. The editorial card is one card, not a feed.

### Phase 9 — Backup and restore

- **Gate:** playlists and likes unchanged for one release, and it carries more weight here
  than in a Play build: a sideloaded APK has no Play backup to fall back on, and a phone lost
  means the playlists are gone.
- **What:** export one JSON file plus optional artwork into a folder the user picks; import
  merges by id and shows a dry-run summary first (counts, conflicts, what will be overwritten);
  a reminder every 30 days when the export is older than that. Never an automatic upload.
- **Changes:** Settings gains النسخ الاحتياطي (export, import, last export, reminder); first
  run offers restore when a backup file is present; the About screen's credits are unaffected.
- **The constraint:** the export must be readable without the app. Documented schema, plain
  JSON, no database dump.
