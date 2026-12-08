# Sources: device files and YouTube Music in one app

Status: design spec, not implemented. Written after Eyad confirmed one app with two sources.
Related: `docs/PRD.md`, `docs/DESIGN.md`, `docs/screens/`.

## 1. The model

A *track item* is one row the app can play. It has an id, a source, and a source-local identity:

| source | identity | audio | offline | lifetime |
| --- | --- | --- | --- | --- |
| `DEVICE` | MediaStore id + file path | local file | always | until the file or the folder goes |
| `YOUTUBE` | video id | stream (DASH/SABR) | only if downloaded | until the video is pulled |

Everything the user sees is built from track items: shelves, lists, queue entries, search results, playlist entries, history rows.

A `YOUTUBE` item that has been downloaded keeps its source but resolves to a local audio file. It is not a second `DEVICE` item: the download is a cache of that video, and removing the download must not remove the history, playlist entries or the like.

**Dedupe rule.** Two items are the same recording only when they are the same source identity. A device file and a YouTube video of the same song are two items and are never silently merged. When a YouTube item has a device twin (same normalised title + artist + duration within 2s), the player may prefer the file: see `preferOwnFiles`.

## 2. Where the source is visible

One rule governs every surface:

> A source mark appears only where items from both sources sit side by side. Where a whole surface belongs to one source, the surface says it once and rows carry no marks.

- **Library**: the source is chosen by the segmented switch at the top. No row marks.
- **Home**: mixed shelves carry a mark per tile; single-source shelves state the source in their title.
- **Search**: results are grouped by source; group headers carry it, rows do not repeat it.
- **Queue**: one list, mixed, so every row carries a mark.
- **Album, artist, playlist, folder**: single-source by construction. No marks.

Three marks, drawn at 15dp, never coloured differently from each other except the download mark, which takes `primary`:

| mark | meaning |
| --- | --- |
| phone | on your device |
| cloud | streams from YouTube Music |
| download | from YouTube Music, playable offline |

A downloaded YouTube item shows the download mark, not the cloud mark. The mark answers "will this play on a plane", not "where did it come from".

## 3. Library

A two-segment switch under the app bar, above the filter chips: `جهازي` / `يوتيوب`. It is a segmented button, not a chip: chips filter inside a source, the switch changes the source.

The chip row changes with the source, because the two sources do not have the same concepts:

| `DEVICE` | `YOUTUBE` |
| --- | --- |
| الأغاني، الألبومات، الفنانون، قوائم التشغيل، المجلدات | الأغاني، الألبومات، الفنانون، قوائم التشغيل، التنزيلات |

`المجلدات` is a filesystem idea and exists only for `DEVICE`. `التنزيلات` is a cache idea and exists only for `YOUTUBE`. Each source remembers its own last chip and scroll position.

Empty states differ: an empty `DEVICE` library points at folder selection and rescan; an empty `YOUTUBE` library with no account points at sign-in.

## 4. Home

One feed, both sources, ordered by what the user is most likely to want now:

1. **Continue** — the last item played, whatever its source, with its source named in the meta line.
2. **شُغِّل مؤخرًا** — mixed, marked per tile.
3. **جاهز بدون إنترنت** — downloads only, shown when at least one download exists.
4. **لك من يوتيوب ميوزيك** — recommendations; requires an account.
5. **قوائم التشغيل** — mixed, user-owned.

Signed out: sections 4 collapse into one card offering sign-in, with one line of what it adds. Nothing else disappears; a user with no account still gets a complete local player.

Offline: section 4 is replaced by the same card in its offline wording, and section 3 moves above section 2.

## 5. Search

One field. Results are grouped, local first because it is instant:

- `من جهازك · ٤` — resolved synchronously from the local index.
- `من يوتيوب ميوزيك · ٢٣` — arrives after the network call, with a single loading row while it is in flight.

The local group must never wait on the remote one. Offline, the YouTube group is replaced by one row saying results need a connection; the field keeps working.

## 6. Queue

One queue. It can hold both sources in any order, and reordering is not restricted by source.

- Every row carries its mark; the now-playing row keeps the equaliser instead.
- The queue persists across restarts, including YouTube items that are not downloaded. On restore, unavailable YouTube items stay in place, greyed, with a "needs a connection" state; they are skipped on playback and are not dropped from the list.
- Playback of a `DEVICE` item never depends on the network. If the connection drops mid-queue, YouTube items fail one by one with a visible state, and the local items keep playing.

## 7. Downloads and offline

- Download exists only on `YOUTUBE` items. It appears in the track overflow sheet, on album headers and in playlists.
- States: not downloaded, queued, downloading (ring with progress), downloaded, failed (tap to retry).
- Settings gains `تنزيل عبر Wi-Fi فقط` (default on) and a downloads screen showing total size, per-item size, and `مسح كل التنزيلات`.
- A download is keyed by video id and holds the audio stream at the chosen quality. It survives library rescans.
- Deleting a download leaves the item in history, playlists and queue; it only loses offline play.

## 8. Local-only surfaces

These stay exactly as they are and are reachable only from `DEVICE`:

- **Folders** and folder contents (a filesystem idea).
- **Rescan library** and the scan card, and the folder picker.
- **m3u import**. m3u export writes `DEVICE` entries only; a mixed playlist exports its local entries and reports how many were skipped, because an m3u line cannot point at a YouTube video.

## 9. Settings

With two sources the flat list grows past the screen, so Settings becomes a top level of three groups plus the account:

- Account card (YouTube Music): identity, connection state.
- **المظهر**: language, font, theme.
- **المصادر**: `جهازي` (folders, rescan, resume) and `يوتيوب ميوزيك` (account, stream quality, downloads, Wi-Fi only, prefer own files) as entries into their own screens.
- **أخرى**: m3u, version.

Library sort moves out of Settings to the Library app bar, where it already has a button.

## 10. Persistence and failure

- `preferOwnFiles` (default on): when a YouTube item has a device twin, play the file and keep the YouTube id for history.
- Source availability is a property of the moment: the app must render a mixed list while one source is unreachable, with per-row state, never a whole-screen error.
- Signing out of YouTube Music removes the account, keeps downloads, keeps history and playlists. YouTube items that were never downloaded become unplayable and show their state.
