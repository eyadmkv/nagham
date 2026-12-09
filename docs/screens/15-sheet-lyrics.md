# Lyrics (sheet)

**Retired.** The lyrics button in the player no longer opens a sheet: it opens the full-bleed
screen in [`23-lyrics.md`](23-lyrics.md), which is what the owner asked for ("i want it like
apple music lyrics"). This file is kept for its provider strategy, which still governs where the
words come from; `15-sheet-lyrics.png` is the mockup of the sheet that was replaced.

Lyrics for the playing track, word-synced when the source has timings, and an honest statement
when there are none.

Render: `../../mockups/screens/15-sheet-lyrics.png`, `15-sheet-lyrics-b.png` (the retired sheet).
Source: `../../mockups/source/screens/15-sheet-lyrics.html`.

Reference implementation: `github.com/binimum/am-lyrics`, a Web Component that renders Apple
Music's word-by-word lyrics (MPL-2.0). It cannot run inside a Compose app, so what follows is
the native equivalent of its behaviour, not a port of its code.

## Layout

| Region | Height | Content |
| --- | --- | --- |
| Player behind | full | artwork and top row stay visible, dimmed |
| Grabber | 14dp | 32x4 pill |
| Header | 40dp | "الكلمات" at 18/700, close X at the trailing edge |
| Body | flexible | lines at 17/1.55, the active line in `primary`, the active word brighter than its line |
| Credit | 24dp | "الكلمات من lrc.red" at 10.5, a link, at the bottom of the sheet |
| Empty state | centred | quote glyph, "لا توجد كلمات لهذه الأغنية", one line of why, then what was tried |
| Sheet | 560dp | 28dp top radius, blurred container |

## The model

```kotlin
data class LyricWord(val startMs: Long, val endMs: Long, val text: String)
data class LyricLine(val startMs: Long, val endMs: Long, val text: String, val words: List<LyricWord>)
data class Lyrics(val lines: List<LyricLine>, val offsetMs: Long, val provider: String, val synced: Boolean)
```

- `synced` is true when every line has timings; `words` is empty on line-synced sources, which
  is the common case and must still highlight by line.
- `offsetMs` is a per-track correction the user can nudge by 0.5s steps; it is stored per track.
- A line without words highlights as a whole line. A line with words highlights each word from
  its `startMs` to its `endMs`, with the gap between words left on the previous word so the
  highlight never flickers off.

## Where the lyrics come from

In order, stopping at the first hit:

1. An embedded lyrics tag on the audio file.
2. A `.lrc` or `.ttml` file beside the audio file, matched by filename.
3. The network provider, only when the user has left lyrics fetching on and the device is
   online.

The network provider is **lrc.red** (`https://lrc.red`), the same source Metrolist uses. Its
documented terms are two conditions: identify the client with a `User-Agent` naming the app,
a link and a contact address; and credit lrc.red with a link back wherever its data is shown.
Requests are rate limited. We satisfy both: a `User-Agent` of `Nagham/1.0
(https://github.com/eyadmkv/nagham; <contact>)`, and the credit line in the sheet.

The provider returns TTML: `tt/body/div/p` for lines with `begin`/`end`, nested `span` for
words with their own `begin`/`end`. Parsing is a straight read of those attributes into the
model above, with the document's own offset applied.

## Provider strategy, after a provider was withdrawn

BitChord's v1.10.1 release removed its Musixmatch and PaxSenix lyrics sources after a legal
notice from Musixmatch. Any provider can be withdrawn, so the app must not depend on one:

1. **Local first, always.** Embedded tag, then sidecar `.lrc`/`.ttml`. No network, no provider.
2. **Providers are a list.** Ordered, user-reorderable in Settings, each individually
   switchable, with lrc.red first among the network ones.
3. **Remote kill switch.** Each provider has a flag the app reads at startup, so a withdrawal
   is a config change, not a release.
4. **Attribution wherever data is shown**, plus a credits list of every provider in About.
5. **No lyric text in the APK**, ever.
6. **Nothing depends on a provider.** Library, player and queue work with all of them off.

A provider whose terms we cannot meet does not ship. lrc.red's two conditions (identify the
client, credit and link back) we can meet; anything needing a licence we do not hold stays out.

## Fetch and cache

- Fetched when the sheet opens, never prefetched for a library. One request per track, keyed by
  title + artist + duration, or by ISRC when the file has one.
- Cached in Room by track id + provider + a version column. Hits live 30 days, no-results live
  7 days so a missing lyric is not re-asked on every open. Cache is capped at 5 MB, LRU, and
  there is a "مسح كاش الكلمات" action in Settings.
- A request is cancelled when the sheet closes; a second open joins the request in flight.
- The network call is skipped entirely for a downloaded track when the device is offline, and
  for any track when the user has turned lyrics fetching off.

## Offline and no-result

- **Offline, cached:** lyrics render from cache with no indication that anything is missing.
- **Offline, not cached:** the sheet shows the local paths that were tried and one line,
  "لا توجد كلمات محفوظة، وفetching متوقف بدون اتصال", with the fetching toggle one tap away.
- **Online, no result:** "لا توجد كلمات لهذه الأغنية" plus what was tried (embedded tag, file,
  provider). Never a spinner that never resolves; the request has a 6s timeout and one retry.

## Interaction

- Tapping a line seeks to that line's `startMs`. The sheet stays open and the highlight jumps.
- The list auto-scrolls to keep the active line a third from the top, animated over 300ms with
  no bounce; a manual scroll pauses auto-scroll for 4s.
- Long-press selects the line for copying.

## RTL

Arabic lyrics are RTL; Latin lyrics inside an Arabic UI are LTR per line. Each line is its own
bidi paragraph, isolated with `FIRST STRONG ISOLATE` around the line text, so a line beginning
with a Latin word in an Arabic song does not flip the line. Word-level spans are separate text
runs inside that paragraph, in logical order: highlighting must never reorder them. Trailing
punctuation stays with the line, and a line is centred in both directions.

## States

Synced with words, synced by line only, unsynced (plain block, no highlight, no auto-scroll),
loading (only for the first fetch, a 40dp ring, never a full-screen spinner), empty as above,
and error (one line plus "إعادة المحاولة").

## Acceptance

- A word-synced track highlights the correct word at 60fps with the screen at 60Hz and no
  layout shift.
- The credit line is present whenever provider data is shown, and absent when lyrics came from
  the file.
- Turning lyrics fetching off removes all network calls for lyrics, verified by a proxy.
