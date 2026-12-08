# PRD.md — Nagham

Product requirements for v1 of نغم / Nagham, a local music player for Android.

## 1. Who it is for

Someone with a large library of audio files already on their phone: albums ripped or
downloaded over years, Egyptian and Arabic music first, plus whatever else they keep. They
listen in the car, on walks, at night, and through headphones at a desk. They are not
looking for new music inside a player; they are looking for *their* music, fast.

The primary user is Eyad (Cairo, Android, Arabic). The design decisions in this document
are his: local only, Material You, Arabic-first, mockups before code.

## 2. The problem

Android's built-in players and the big streaming apps all assume a network and an account.
They bury local files under a "library" that mostly advertises their catalogue, they want a
login, and their Arabic support is a translated afterthought: LTR transport, Latin digits,
and a layout that was designed for English then mirrored by a framework.

Meanwhile the phone already holds the music. What is missing is a player that treats those
files as the whole product: fast to open, quick to search, honest about what is on the
device, and laid out natively for Arabic.

## 3. Goals

1. Open the app and be one tap from playing something from the device library.
2. Find a track by name, artist, album or folder in under five seconds.
3. Look like it belongs to the phone (Material You) and to Arabic (Cairo, RTL, Arabic-Indic
   numerals) rather than like a template.
4. Never require a network, an account, or a permission beyond reading audio.
5. Match the approved mockups 1:1 in the build.

## 4. In v1

- Library from MediaStore: tracks, albums, artists, folders, with a manual rescan.
- Playback with a persistent mini player and a full Now Playing screen.
- Queue: view, reorder, remove, jump to a track.
- Playlists: create, rename, add/remove tracks, reorder.
- Search across tracks, albums, artists and folders.
- Resume where you left off, plus play counts and recently played.
- `.m3u` / `.m3u8` import and export.
- Dynamic colour from the wallpaper (Android 12+), with the committed warm scheme as the
  fallback below 12.
- Arabic RTL interface, Arabic-Indic numerals.
- Settings: scan folders, rescan, sort order, resume behaviour, about.

## 5. Explicitly not in v1

- No streaming, no online catalogue, no recommendations, no radio in v1. A YouTube Music
  phase is written up in `ROADMAP.md` as an optional later phase with its own gates, because
  it changes the licence, the privacy promise and the distribution of the whole app.
- No accounts, sign-in, sync, cloud backup or sharing between devices.
- No analytics, no crash reporting upload, no ads. The only network call is the update
  manifest; nothing else opens a socket.
- No podcasts, audiobooks, video or lyrics fetching.
- No equaliser, DSP, crossfade or gapless tuning beyond what Media3 gives for free.
- No Android Auto, Wear OS, widgets, or home-screen shortcuts (v1.1 candidates).
- No light theme in v1 (dark is the designed theme; light is a later pass).
- No iOS or desktop app.


### Out of scope permanently

These are not "later". They are excluded so they do not creep back in through a screenshot or
a feature list:

- **A TV build.** Compose for TV is a different layout system, a different input model (no
  touch, no drag) and a different set of screens; the floating pill navigation has no D-pad
  equivalent. It would be a second app.
- **Discord presence.** It needs a socket to a third-party service and a user token, and it
  broadcasts what someone is listening to. That is a privacy surface this app does not take.
- **Spotify Canvas.** Third-party video assets of unknown licence, fetched per track, over the
  top of an app whose promise is that the local path works with no connection.
- **Replay-style listening statistics** are post-v1, not out of scope: they need a play-history
  store the app does not have yet, and v1 promises a player, not a year in review.

## 6. Feature set, screen by screen

### Home — استمع
Greeting-free, wordmark + page title. A continue card for the last track ("تابع من حيث
توقفت") with remaining time. Horizontally scrolling shelves: recently played, most played
this month, recently added. A compact list of the most played tracks. Persistent mini
player. Purpose: resume in one tap, or start something familiar.

### Library — المكتبة
Medium title with library totals (tracks · albums · size). Filter chips: all, songs,
albums, artists, folders, recently added. Content switches between a 3-up album grid, an
artist list, a folder list and a track list. Sorted by the user's chosen order.

### Album
Large centred artwork, album title, artist, year · track count · total duration, a play
button, and the track list with numbers, durations and the playing track marked. Track
actions: play, add to queue, add to playlist.

### Now Playing
Full-bleed artwork backdrop, 312dp artwork, title/artist/album, seek bar with elapsed
(right) and remaining (left), transport (shuffle, previous, play/pause FAB, next, repeat),
and a footer row (lyrics, queue, output). The player is reachable by dragging the mini
player up and dismissable by dragging it down.

### Queue
The current track's artwork dimmed behind a bottom sheet listing the queue in order, the
playing row tinted and marked "يُشغَّل الآن", a counter ("٣ من ٩"), an edit mode for
reordering and removal, and tap-to-jump.

### Folders — المجلدات
The real local-player screen: internal storage → folders with track counts, a rescan row
showing the last scan time and library size, and an explicit "إعادة مسح المكتبة" action.
This is where the user sees what the app actually found.

### Search — البحث
A pill search field with cancel, filter chips (songs, albums, artists, recordings), and
grouped results with a result count. Matches Arabic with diacritic-insensitivity and
normalised alef/ya forms.

## 7. Local-file behaviour

- MediaStore is the source of truth. The app never copies, moves, renames or deletes a
  user's audio file. Ever.
- Scan filter: `IS_MUSIC` or a long-form audio MIME over 30 seconds, so ringtones, alarms
  and voice notes stay out.
- Permission: `READ_MEDIA_AUDIO` (API 33+), `READ_EXTERNAL_STORAGE` below. If the user
  grants only a folder subset, that subset is the library.
- New files appear through a `ContentObserver` re-query, not a background filesystem walk.
- Files that disappear are marked unavailable rather than deleted from playlists, so a
  playlist survives a storage unmount or a card swap.
- Playlists travel as `.m3u8` through the system file picker, in both directions.

## 8. Language and RTL stance

- **v1 ships Arabic only.** Interface copy is Modern Standard Arabic with Egyptian
  phrasing where it reads more naturally; track metadata stays as the user's files have it.
- **RTL is the native layout**, not a mirrored one. The transport mirrors (previous on the
  right, next on the left), the progress bar fills from the right, elapsed time sits on the
  right and remaining on the left, and they always sum to the track length.
- Numerals are Arabic-Indic (٠–٩), tabular in every time and count.
- All strings live in `strings.xml` from the first commit; no user-facing string is
  hardcoded in a composable. Adding English (and a third language) later is then a
  translation pass, not a refactor. This is the stance to confirm: Nagham's three-language
  question is open, and v1 does not ship English.
- Latin content inside Arabic lines (file extensions, non-Arabic artist names) is wrapped
  in a bidi isolate so it never reorders the line.

## 9. Success criteria

- Cold start to a usable library under 1.5s on a mid-range device with 2,000 tracks; a full
  rescan of that library under 3s.
- Search results appear within one frame of the last keystroke on the same library.
- The mini player to Now Playing transition runs at 60fps and is interruptible at any
  point.
- Zero network permission in the merged manifest.
- Every one of the seven screens matches its mockup within 2dp in the screenshot suite.
- No crash, no ANR, and no empty state that leaves the user without a next action.

## 10. Constraints

- **Offline first.** The local player works with no connection, forever. The network is used
  for two things only: the update manifest (see `ARCHITECTURE.md`), and, from phase 5, the
  YouTube Music phase the user opts into.
- **No login.** No identity in the app beyond what Android already knows.
- **No streaming.** There is no catalogue and no server; the library is the device.
- **Mockups first.** No implementation until the look is approved; the build then follows
  the mockups rather than re-deciding them.
- **One hand.** The project has no designer, artist or backend: art is the user's own
  files, icons are an open set, and everything ships from one person's machine.
- **GPL-3.0.** Decided at the start, because the YouTube Music phase reuses GPL-3.0 protocol
  work. Anyone who receives a build can get its source; modified versions stay GPL-3.0.
- **Outside Play.** The app is distributed as a signed APK and updates itself. See
  `RELEASING.md` for why a Play listing is not available to it.

## 11. Appearance: palette, font, digits

Three settings under المظهر, each a real feature rather than a preference toggle.

**Palette.** The app has no signature colour: surfaces, dividers, icons and type are neutral,
and colour arrives from the content (the cover on the player, the wallpaper on Home) or from a
palette the user picks. Presets carry provenance and are complete schemes, not one accent each:
Auto (cover-derived), Radix, IBM Carbon, Nord, Catppuccin, and the custom entry. A palette that
fails contrast is refused, not accepted with a warning: 4.5:1 for 12-14sp text, 3:1 for large
display type, 3:1 for control outlines and the seek bar, measured and shown. Status: proposed,
pending the owner's pick. System in `DESIGN.md` section 15.

**Font.** Six families ship, Cairo default, with the chooser beside the palette. Each family
declares its weight ceiling (Readex Pro stops at 700, Almarai has three static cuts) so no
screen falls back to a synthesised bold, plus its own line heights and optical sizes. The
choice persists and applies app-wide.

**Digits.** The number format is its own setting, not a side effect of the language switch.
CLDR defaults ar to `latn` and ar-EG to `arab`; the app keeps Arabic-Indic for both Arabic
locales until the owner decides otherwise, and the setting can move either locale to Western.
It applies to durations, dates, counts and track numbers, never to text the user typed.

**Why it is in v1 and not later.** These are the three things people change first in a music
player, and each one is cheap while the app is one screen deep and expensive after the library
and the player have been built around fixed tokens.
