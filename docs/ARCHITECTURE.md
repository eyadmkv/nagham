# ARCHITECTURE.md

Nagham is a single-module Android app in Kotlin and Jetpack Compose. It plays audio files
that are already on the device. There is no backend, no account, no sync and no network
permission.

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

## Testing seams

- `MediaStoreRepository` is an interface with a fake backed by an in-memory track list, so
  screens and view models are testable without a device.
- `PlayerHolder` wraps `ExoPlayer` behind a small interface for the same reason.
- Screenshot tests render real composables with the committed scheme, which is how builds
  get compared to `../mockups/screens/` (see `TESTING.md`).
