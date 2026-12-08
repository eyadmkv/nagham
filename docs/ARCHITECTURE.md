# ARCHITECTURE.md

Nagham is a single-module Android app in Kotlin and Jetpack Compose. It plays audio files
that are already on the device. There is no backend, no account and no sync; the only
network call in the whole app is the update manifest (see *Update gate*).

## Stack

| Concern | Choice |
| --- | --- |
| UI | Jetpack Compose, Material 3, dynamic colour |
| Playback | Media3 (`ExoPlayer`, `MediaSession`, `MediaSessionService`) |
| Library source of truth | `MediaStore.Audio` |
| Local app data | Room (playlists, play counts, last position, scan state) |
| Preferences | DataStore |
| Images | Coil, with artwork loaded from `content://media/external/audio/albumart` and embedded tags |
| Async | Coroutines + Flow, `StateFlow` for UI state |
| DI | Hilt (or manual constructor injection if the graph stays this small) |
| Min / target SDK | 26 / current |

## Module layout

Single Gradle module, packages by feature:

```
com.eyadmkv.nagham
├── data
│   ├── media        MediaStore queries, scan + rescan, permission handling
│   ├── db           Room entities and DAOs (playlists, play history, positions)
│   ├── prefs        DataStore (sort order, last tab, resume behaviour)
│   └── m3u          .m3u / .m3u8 parse and write
├── playback         MediaSessionService, player holder, queue, audio focus
├── ui
│   ├── theme        Color, Type, Shape, Motion
│   ├── components   MiniPlayer, TrackRow, AlbumCard, Chips, EmptyState, …
│   └── screens      home, library, album, player, queue, folders, search, settings
└── NaghamApp.kt     Application, service wiring
```

MVVM where it earns its keep: each screen has a `ViewModel` exposing an immutable
`UiState` plus one-shot events. There is no repository abstraction over MediaStore for its
own sake; `MediaStoreRepository` is a thin, testable wrapper around the queries, and Room
sits beside it for the data MediaStore cannot hold.

## Library: scan and rescan

MediaStore is authoritative for what exists; the app never keeps its own copy of the
library.

1. **First run.** Request `READ_MEDIA_AUDIO` on API 33+, `READ_EXTERNAL_STORAGE` below.
   Explain in one short line why (the library is on the device) and offer the system
   picker. If the user grants access to only some folders, honour the selection.
2. **Scan.** Query `MediaStore.Audio.Media` with
   `IS_MUSIC != 0 OR (MIME_TYPE LIKE 'audio/%' AND DURATION > 30000)` so short voice notes
   and ringtones do not pollute the library, sorted by the user's chosen order. Project
   only the columns used: `_ID`, `TITLE`, `ARTIST`, `ALBUM`, `ALBUM_ID`, `DURATION`,
   `TRACK`, `YEAR`, `DATA`, `RELATIVE_PATH`, `DATE_ADDED`, `SIZE`, `MIME_TYPE`.
3. **Incremental updates.** Register a `ContentObserver` on the audio URI and re-query on
   change, debounced by ~1s. A full rescan is only needed when the user asks for one.
4. **Rescan (manual).** The Folders screen exposes "إعادة مسح المكتبة", which re-queries
   MediaStore, reconciles Room (playlists keep tracks that still exist; missing files are
   marked unavailable, not deleted), and reports the new totals and the scan time.
5. **Counts and sizes.** Tracks, albums, artists, folders and total bytes come from the
   same query; folder grouping is derived from `RELATIVE_PATH` (or `DATA` below API 29).
6. **Permission revoked.** The library goes to the permission empty state; the app does not
   crash and does not keep stale rows.

Nothing is indexed in the background beyond the observer re-query. No `WorkManager` job
walks the filesystem.

## Playback

- `PlaybackService : MediaSessionService` owns a single `ExoPlayer` instance and a
  `MediaSession`. The UI binds through `MediaController`; the service survives
  configuration changes and backgrounding.
- Queue is an explicit ordered list of media IDs. `RepeatMode` and `shuffle` map to
  ExoPlayer's own modes; the queue screen edits the list and re-orders without restarting
  playback of the current item.
- Audio focus and becoming-noisy are handled by Media3; playback pauses on focus loss and
  on headphone unplug.
- Resume: the last track and position are written to Room on pause, on track change and on
  service destroy, and restored on cold start behind a preference toggle ("استئناف من حيث
  توقفت", default on).
- Media items are built with `content://media/external/audio/media/<id>` URIs, so playback
  works with scoped storage and needs no file paths.
- Artwork is loaded from the album art URI, with an embedded-picture fallback, then the
  placeholder.

## Offline

There is no online mode to fall back from. The app requests no network permission, so
airplane mode changes nothing. Nothing in the app degrades without a connection, and no
screen shows a "check your connection" state.

## No login

No account, no onboarding flow, no cloud. First run is: permission explanation → library.
Everything the app knows lives in Room and DataStore on the device, and Android Auto Backup
covers restoring it after a reinstall.

## Playlists and .m3u

- User playlists live in Room: `playlists`, `playlist_tracks` (ordered), plus `play_history`
  and `track_state` (position, play count, last played).
- **Import**: `ACTION_OPEN_DOCUMENT` for `.m3u`/`.m3u8`, parsed as UTF-8 with a fallback to
  the system charset for legacy files. Relative entries resolve against the playlist file's
  directory; absolute paths are matched against `DATA` where readable; entries are then
  matched by MediaStore id, and unmatched entries are reported ("٣ مقاطع غير موجودة") rather
  than silently dropped.
- **Export**: writes a UTF-8 `.m3u8` with `#EXTM3U`, `#EXTINF:<seconds>,<artist> - <title>`
  per track and the file path, through `ACTION_CREATE_DOCUMENT`, so the file lands wherever
  the user picks (including a folder the desktop can read). Playlists are the way a local
  library travels between apps and devices.
- Both directions run off the main thread with progress in the row that started them.

## State and threading

- MediaStore and Room access on `Dispatchers.IO`; the UI observes `Flow`s mapped to
  `UiState` with `stateIn(viewModelScope, WhileSubscribed(5_000), initial)`.
- The player's position is polled only while a progress UI is visible, at 500ms, and
  computed against `SystemClock.elapsedRealtime()` so it stays smooth without busy work.
- Every screen's state is restorable across process death via `SavedStateHandle` where it
  matters (search query, scroll position, selected library tab).

## Crash blocker

Mirrors what Iqra ships, because the distribution is the same: an APK from the portfolio,
installed by people who have no adb and cannot send a logcat. Three parts: a handler, a
screen in its own process, and a log the user can reach later.

**What catches the failure.** `CrashReporter.install(this)` runs in `Application.onCreate`.
It returns immediately in the `:crash` process, then installs a
`Thread.setDefaultUncaughtExceptionHandler`. On an uncaught exception it writes the trace to
`cacheDir/share/last-crash.txt` with a header of version name and code, manufacturer and
model, Android release and API level, and the timestamp; launches `CrashActivity` at most
once per process (an `AtomicBoolean` guard, so a failure inside the error screen cannot
loop); then kills the process with `exitProcess(10)`. Each step is wrapped in `runCatching`,
so a failure in the handler still falls through to the system's own handling.

**What the user sees.** `CrashActivity` is declared with `android:process=":crash"`, so it
opens even when the main process is dead, and it is built from plain `View`s: no Compose, no
Hilt, no Room, no shared state, because any of those may be the thing that just broke.
`setContentView` is wrapped, and if even that fails the activity finishes quietly rather
than risking a loop. The screen says Nagham stopped, shows the app version, and offers
three actions in the order that actually helps:

1. **Update**, when the update gate finds a newer version. It downloads and installs in
   place, the same path as the update gate below.
2. **Restart**, relaunching the launcher intent with `CLEAR_TASK`.
3. **Send the details**, sharing the saved trace as text through the system chooser.

It carries an explicit state model (checking, update available, up to date, offline) so it
never sits on a spinner, and an offline result is reported as a network fact, never as the
user's fault.

**What gets logged.** One file, `cacheDir/share/last-crash.txt`, overwritten per crash. It is
readable in Settings → About → crash log and shareable through a `FileProvider`
(`${applicationId}.fileprovider`). Nothing is uploaded: there is no crash service, and the
update manifest is the only network call the app makes.

**What state survives.** The crash path touches no user data. The library is MediaStore, so
it is intact by definition; playlists, history and the last position are in Room and
DataStore, written on every pause and track change, so a crash loses at most the position of
the track that was playing. Restart reopens the last tab with the library rescanned.

## Update gate

The app ships as a signed APK from the portfolio, so it has to be able to replace itself
without Play. Same shape as Iqra's, with the install moved to `PackageInstaller`.

**Manifest.** A JSON document at a fixed URL on the portfolio site
(`https://eyadmkv.vercel.app/api/updates/nagham`), fetched over HTTPS from that host only:

```json
{ "versionName": "1.2.0", "versionCode": 12,
  "downloadUrl": "https://eyadmkv.vercel.app/nagham/nagham-1.2.0.apk",
  "sha256": "<64 hex>", "mandatory": false, "minSupported": "1.0.0", "notes": "…" }
```

Validation happens before anything is trusted: `versionName` matches `^\d+\.\d+\.\d+$`,
`downloadUrl` is `https` and its host equals the manifest host, `sha256` is 64 hex
characters. A malformed or partial document is treated as no update, never as an error the
user sees.

**The check.** On launch, once, off the main thread, with a 15s connect and 60s call timeout,
and at most once every six hours (a timestamp in DataStore) unless the user taps "التحقق من
التحديثات" in Settings. It compares `versionCode` first and `versionName` as a fallback, and
acts only when the manifest is newer than the installed build.

**Soft prompt versus hard gate.** With `mandatory: false`, a bottom sheet: what is new,
"تحديث" and "لاحقًا". Dismissing leaves the app fully usable, and the sheet returns after the
next interval, not on every launch. With `mandatory: true`, or when the installed version is
below `minSupported`, the gate blocks: a full-screen, non-dismissable dialog that explains
why, with the update as the only way forward and no route back into the app. Only a breaking
change (a library schema migration, a media-session contract change) justifies setting it.

**Download and install.** Download to `cacheDir/updates/nagham-<version>.apk.part` with a
progress callback, verify the SHA-256 against the manifest, delete the partial file on any
failure, then rename. Install in place through a `PackageInstaller.Session` (write the APK
into the session, commit with a `PendingIntent`): it keeps the app's data, replaces the
package under the same signing key, and reports success or failure back to a receiver. If
`canRequestPackageInstalls()` is false, the flow opens
`ACTION_MANAGE_UNKNOWN_APP_SOURCES` for this package first and resumes when the user comes
back.

**Failure and offline.** A failed check, a 500, a malformed document, a slow network or no
network at all never blocks the app: the check fails silently, the app opens normally, and
the next interval tries again. Only an explicit user-initiated check shows a failure ("تعذّر
التحقق، جرّب بعدين"), and a hard gate always keeps "إعادة المحاولة" available so a bad
connection can never become a dead end.

**No store channel.** Nagham is not on Play (see `RELEASING.md`), so the manifest gate is the
only update path there is, and it has to be reliable: it runs on launch, it retries on the
next interval, and the crash screen offers it as the first action. Play In-App Updates never
enters the picture.

**Permission.** This is the one place the app needs the network: `INTERNET`, used only for
the manifest and the APK. Nothing else opens a socket, and the privacy page says exactly
that.

## YouTube Music (a later phase, not v1)

Requested as a roadmap direction, modelled on Metrolist. Nothing here is built, and this
section exists so the decision is made with the facts in front of us.

**What Metrolist is.** `github.com/MetrolistGroup/Metrolist`, a Kotlin YouTube Music client
for Android, iOS and desktop, roughly 15.8k stars, licensed **GPL-3.0**. It states plainly
that it is not affiliated with, authorised or endorsed by YouTube or Google, and its own
README warns that using it to access YouTube Music may violate YouTube's Terms of Service,
that the user carries the risk, and that there have been no reported account bans but that
this guarantees nothing.

**How it works, read from its source.** It speaks YouTube Music's internal InnerTube API
directly rather than through any public API: `shared/src/commonMain/kotlin/com/metrolist/shared/youtube/`
and `.../api/` hold browse, search, playlist-edit, history and lyrics clients
(`YouTubeBrowseOperations`, `YouTubeSearchOperations`, `YouTubePlaylistEdits`,
`InnerTubeLyricsApi`), with playback extraction behind its own cooldown logic
(`youtube/playback/ExtractionCooldown.kt`). The HTTP layer is Ktor; playback is Media3 /
ExoPlayer, the same player Nagham already uses. Signing in is optional: it can run on
anonymous visitor data or on a signed-in account.

**What that implies for Nagham**, if the phase is taken on:

- **Accounts become real.** A signed-in YouTube Music account means credentials on the
  device, server-side library state (likes, playlists, history) that the local Room database
  does not own, and a second source of truth next to MediaStore.
- **The network stops being an exception.** Today the only socket is the update manifest.
  A streaming phase makes the network a core capability, and the privacy page changes from
  "reads files on your device" to "talks to YouTube on your behalf".
- **The licence is GPL-3.0, and that is decided.** Nagham is GPL-3.0 from the first commit,
  so linking Metrolist's protocol work is consistent with it. The obligation is to the
  recipient of a build: the corresponding source of that build is available, either as a
  public tag or as a source archive beside the APK. Modified Nagham stays GPL-3.0. Code that
  is never distributed may stay private; the repository does not have to be public for the
  licence to be satisfied.
- **Distribution is outside Play regardless.** See `RELEASING.md`: an unofficial YouTube
  client cannot ship on Play, and the app already updates itself through its own gate.

**Boundary if it is built.** Reuse Metrolist's protocol work (its API clients) under GPL-3.0
with the credit it requires, rather than re-deriving the InnerTube calls; keep every screen,
the design system, the queue, the player and the local library as Nagham's own; make
streaming additive (a source next to the local library), never a replacement, so the offline
app keeps working exactly as it does now.

## Testing seams

- `MediaStoreRepository` is an interface with a fake backed by an in-memory track list, so
  screens and view models are testable without a device.
- `PlayerHolder` wraps `ExoPlayer` behind a small interface for the same reason.
- Screenshot tests render real composables with the committed scheme, which is how builds
  get compared to `../mockups/screens/` (see `TESTING.md`).

## innertubex: the extraction dependency

`github.com/MetrolistGroup/innertubex`, GPL-3.0. Read from its README, not from the app.

**Artifact.** Published on JitPack, so it is a dependency rather than vendored source:

```kotlin
// settings.gradle.kts
maven("https://jitpack.io")
// app/build.gradle.kts
implementation("com.github.MetrolistGroup.innertubex:innertubex:v0.13.2")
```

The README's install block also pulls `com.github.MetrolistGroup.quackjs`, which the cipher
deobfuscation needs. Version caveat: the owner quoted v0.11.9 as the latest release while the
README install block shows v0.13.2. Verify the tag on the repository before pinning, and pin
an exact version, never a branch.

**What it covers.** Browse, search, account and playlist operations, player operations; SABR
and UMP audio and video streaming with seekable segmented sources; SABR representation
selection; cipher deobfuscation through a hosted QuackJS runtime; Faraday landmarks; isolated
authenticated sessions; channel discovery; account switching; uploads; strict media URL
validation; injectable logging, config and token providers.

**What it leaves to us.** Media3 wiring and the player itself, the cache and the queue, the
download store, history and playlist storage, and every UI state. It returns streams, not a
player.

**Gate three.** The extraction spike's subject is `InnerTubeExtractor.extract(videoId, hints =
ContentHints(wantVideo = false), audioQuality = AudioQuality.HIGH)`, with the caller owning the
`HttpClient`. If that returns a playable audio stream for a normal track, gate three passes and
the phase proceeds; if it does not, the phase stops and the local player stands alone. That is
the whole subject of the spike, and it is now a defined one.

**Licence.** GPL-3.0, which matches the app. Depending on the published artifact does not make
the app a fork of it, but the corresponding-source obligation travels: whoever receives a build
must be able to get the source of the app and of the libraries it links. RELEASING.md carries
that. Credit it in About and in the README.
