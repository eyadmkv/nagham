# Lyrics providers

Nagham reads lyrics through a provider layer, not from one service. Ten sources were named for
it, and they are not interchangeable: two are keyed on ISRC, two on a YouTube video id, one
returns syllable-level TTML, one is a public REST API with LRC, one is a scraper of other
services, and two cannot be used honestly at all. One source would tie the feature to one
service's uptime, one service's rate limit and one service's terms.

So: one interface, one adapter per source, an ordered chain, a durable cache, and a badge on the
lyrics screen that names where the words came from. The badge is not decoration. Words that are
wrong for the recording are the failure mode of every lyrics feature, and the user cannot judge
them without knowing which source said them.

## The interface

```kotlin
enum class Sync { WORD, LINE, NONE }

data class Query(                     // everything a provider might match on
    val title: String, val artist: String, val album: String?,
    val durationMs: Long, val isrc: String?, val videoId: String?
)

data class Candidate(                 // one match inside a provider
    val providerId: String, val sourceId: String,
    val title: String, val artist: String, val durationMs: Long?
)

data class Sheet(
    val sync: Sync,
    val lines: List<Line>,            // start, end, words (only for WORD)
    val plain: String?,               // when the source has no timing at all
    val sourceUrl: String,            // the sheet's own page: the badge links here
    val credit: String                // "LRCLIB", "lrc.red", …
)

interface LyricsProvider {
    val id: String
    val displayName: String
    val needsKey: Boolean
    val syncCeiling: Sync             // the best this source can ever give
    suspend fun search(q: Query): List<Candidate>
    suspend fun fetch(c: Candidate): Sheet?
}
```

Every adapter takes the same `Query` and uses the fields it understands: LRCLIB and Megalobiz
want title, artist, album and duration; lrc.red wants the ISRC; Unison and SimpMusic want the
YouTube video id; Better Lyrics wants all four of title, artist, album and duration because its
cache key includes them.

## Order

| # | Source | Runs when | Sync ceiling |
| --- | --- | --- | --- |
| 1 | The file's own tags | always, offline | LINE (embedded LRC) or NONE |
| 2 | A `.lrc` sidecar next to the file | always, offline | LINE |
| 3 | LRCLIB | online, local file or streamed | LINE |
| 4 | lrc.red | online, and the track has an ISRC or a clean title/artist | LINE |
| 5 | Unison | online, YouTube Music source only | WORD |
| 6 | SimpMusic | online, YouTube Music source only | WORD |
| 7 | Megalobiz | online, last resort with a title and artist | LINE |
| 8 | Better Lyrics | online, when the user asks for word-level | WORD |
| 9 | LyricsPlus | only if the user turns on experimental sources | WORD |

Rules:

- Stop at the first sheet that matches the recording: ISRC equal, or duration within 3s, or
  within 6s when the title and artist normalise to the same strings.
- A lower-ranked source that returns WORD does not jump a higher-ranked source that returns
  LINE, unless the user has asked for word-level on that track. Provenance beats prettiness:
  the best-timed sheet is not worth showing if it is the wrong recording.
- Each provider gets 2.5s, the whole chain 6s. A slow provider does not hold the screen.
- A failure is silent in the UI and logged with the provider id and the HTTP status. The user
  sees "no lyrics", not a stack of errors from services they have never heard of.
- Offline, the chain stops after step 2. A cached sheet is always used before the network.

## Matching

- Normalise before comparing: Arabic diacritics and tatweel stripped, `ال` prefix kept (it is
  part of the name), `feat.` / `ft.` / `مع` clauses moved out of the title, Latin and Arabic
  digits folded to the same value, parentheses kept but down-weighted.
- Reject a sheet whose last timestamp runs more than 5s past the track's duration, and one with
  fewer than 4 timed lines: both are the signature of a wrong recording or a stub.
- Duration is the strongest signal a local file has. It is sent whenever it is known.

## Sync levels

| Level | Rendering |
| --- | --- |
| WORD | The active line fills word by word: sung words full white, the rest of the line at 46%. This is what iOS 26 Apple Music does, and it is why the fill is worth having at all. |
| LINE | The whole active line turns white at its timestamp. No intra-line fill. |
| NONE | The words are shown as one block with no active line, the screen does not scroll itself, and the badge reads `غير متزامنة`. Pretending to follow a track with untimed words is worse than saying so. |

## Caching

Sheets are cached per track, keyed `(providerId, sourceId)`, in the same row that holds the
track's other fetched data, so a played track has its lyrics offline afterwards. A cache hit
never re-queries. The manual offset control is applied to playback time and never written into
stored timestamps; rewriting the source's data would make the cache wrong for every later play.
The cache keeps 300 sheets inside a 5 MB cap: 30 days for a hit, 7 for a miss, least recently
played evicted first.

## Identity and keys

No provider key ships in the APK. Keys come from `local.properties` into `BuildConfig`, and a
provider whose key is missing is skipped rather than failing at request time.

| Source | What it wants |
| --- | --- |
| LRCLIB | `User-Agent: Nagham/<version> (https://github.com/eyadmkv/nagham)`. Anonymous clients are held to ~45 requests/min, identified ones to ~90. No key. |
| lrc.red | `User-Agent` naming the app with a link and a contact address, or `X-Client-ID` with the same value. Rate limited; `api@lrc.red` for more. No key. |
| Megalobiz | A descriptive `User-Agent` with the app name and a contact URL. 30 requests/min and 1,000/day per IP without a key; 300/min and 20,000/day with a free key. |
| Better Lyrics | No key for cached responses; a key for a cache miss (a keyless miss answers `401`). |
| Unison | No key. 600 requests/min per IP. |
| SimpMusic | No key for reads; submissions need HMAC, which we do not do. |

## Attribution

Two of the sources require it and all of them get it.

- **lrc.red**: "Credit lrc.red. Link back to lrc.red wherever its data is shown." The badge on
  the lyrics screen is a link to the sheet's page for exactly this reason.
- **Megalobiz**: "Link back to the lyric's Megalobiz page (the `url` field) where you show it."
  Same badge.
- **Unison** requires attribution under its community licence; **Better Lyrics** asks for a link
  to the project, which the credits screen carries.

The credits screen lists every source with its terms in the licence column, and the lyrics badge
opens it. Nothing here is a logo or a claim of partnership: they are names, links and the terms
they are used under.

## What each source actually is

### LRCLIB — usable, first choice

A free, open lyrics database with a plain REST API: `GET /api/get` (exact match on artist, track,
album and duration), `GET /api/get/{id}`, `GET /api/search`, and a publish endpoint. Records
carry `plainLyrics`, `syncedLyrics` as LRC, and an `instrumental` flag. No API key; client
identification through `User-Agent` is required, and the rate table is published (~45/min
anonymous, ~90/min identified). CORS is open. The server is open source.

Why first: no key, both plain and synced in the same record, duration is a first-class part of
the lookup, and the terms do not restrict who may use it.

Evidence: https://lrclib.net/docs.txt

### lrc.red (formerly BiniLyrics) — usable, needs the link back

A community lyrics API by binimum, keyed on ISRC, returning title, artist, album, year, duration,
a cover URL and a dominant colour per hit. Free "on two conditions": a `User-Agent` naming the
app with a link and an email address (or the same value in `X-Client-ID`), and credit with a link
back to lrc.red wherever its data is shown. Rate limited, `api@lrc.red` for more.

BiniLyrics and lrc.red are the same service, not two: `lyrics.binimum.org/developers` answers
`307` to `https://lrc.red/`, and binimum's own project page reads "lrc.red (formerly BiniLyrics)".
One adapter, one credit, listed once.

Why it matters: ISRC keys are exact, and the cover plus dominant colour means a track's identity
can be shown even when the local file has no artwork.

Evidence: https://lrc.red/api, https://binimum.org/, `curl -I https://lyrics.binimum.org/developers`

### Better Lyrics — usable, the word-level source

`GET https://api.betterlyrics.org/getLyrics?s=&a=&al=&d=` returns TTML with syllable-level timing.
Cached responses need no key; a cache miss without a key answers `401`, so a key is needed for
cold tracks. Their own provider package chains TTML, QQ and Kugou. Attribution is requested as a
link to the project, not required. The API is GPL-3.0.

Why it matters: TTML is the only format here that gives per-word timing, which is what the
word-by-word fill needs. It is also the only source that is a service in front of other
services, which is why it sits low in the chain rather than first.

Evidence: https://docs.betterlyrics.org/, https://docs.betterlyrics.org/braccato/provider,
https://github.com/better-lyrics/api

### Unison — usable, with a licence condition we happen to meet

A public database of community-synced lyrics, keyed on YouTube `videoId`, no key, no sign-in,
600 requests/min per IP. The Unison Community License allows individuals, non-profits, schools
and open-source projects "even one with a paid tier, as long as the app's full source code is
public under an OSI-approved license and Unison lyrics are free to every user of the app";
companies and other businesses cannot use it, from 13 November 2026. Attribution is required.

Nagham is GPL-3.0 with public source and no paid tier, so it qualifies today. This is the one
entry in the chain whose permission depends on how the project is run, and it is written down
here so a future change of licence or a paid build is a deliberate decision rather than an
accident.

Evidence: https://unison.betterlyrics.org/docs

### SimpMusic — usable, video-id only

SimpMusic's own lyrics database, `GET https://api-lyrics.simpmusic.org/v1/{videoId}`, keyless for
reads, returning word-level, line-level or unsynced text depending on the record; translations
are part of the same response; submissions and votes need HMAC, which we do not implement. The
app is GPL-3.0.

Why it is not higher: it is keyed on a YouTube video id, so it can only serve the YouTube Music
source, never a local file.

Evidence: https://www.simpmusic.org/docs/dev/lyrics-pipeline,
https://github.com/Nadim147c/waybar-lyric (endpoint shape)

### Megalobiz — usable, personal and non-commercial

A public API (`https://api.megalobiz.com/api/public/v1`) with `GET /search` and `GET /lrc/{id}`,
JSON or ready-to-use `.lrc`. No account needed; 30 requests/min and 1,000/day per IP, or 300/min
and 20,000/day with a free key; `429` carries `Retry-After`; rate-limit headers on every response.
Fair use: link back to the lyric's page, do not mirror or bulk-download the catalogue, send a
descriptive `User-Agent`, and "the API is for personal and non-commercial use".

Nagham is free and non-commercial, so it fits; if that ever changes, this provider is the first
thing to remove.

Evidence: https://megalobiz.com/developers

### LyricsPlus — shipped disabled, experimental

The YouLy+ backend: a Go scraper (Apache-2.0) that aggregates Apple Music, Spotify, QQ Music,
Deezer and its own submissions into platform-specific timelines, hosted at
`lyricsplus.prjktla.my.id`. The code licence covers the code. The lyrics are not ours to
redistribute and the timelines come from services we have no agreement with.

So the adapter exists and is off by default, behind a switch labelled مصادر تجريبية, and the
docs say why. Turning it on is the user's decision about their own risk, not a default we bury.

Evidence: https://github.com/ibratabian17/LyricsPlus

### Genius — metadata only, never lyrics

The official API is OAuth2, needs a client id and secret, and serves songs, artists, search and
annotations. It does not serve the lyrics text. The terms forbid "any data mining, robots,
scraping or similar data gathering or extraction methods", and commercial use needs a licence
from `api-sales@genius.com`.

What we do with it: a link and a "about this song" row when a sheet carries a Genius annotation
id. Nothing else. Scraping it would be both against their terms and the exact thing that gets a
music app's domain blocked.

Evidence: https://docs.genius.com/, https://genius.com/static/terms

### KuGou — not shipped

KuGou exposes no public lyrics API. Clients use `krcs.kugou.com/search` and
`lyrics.kugou.com/download` and decode the KRC payload with a fixed XOR key, which gives
word-level timing — the format is good, and that is the whole problem: there is no published
interface, no terms permitting third-party use, and the catalogue is licensed for the Chinese
market. Implementing it would mean depending on an endpoint that can change or be blocked
without notice and shipping a decoder for a format we were never given.

It is named in the credits as not used, with that reason, rather than quietly dropped.

Evidence: https://github.com/anlar/prismriver-lyrics (`plugins/kugou.py`)

## Consequences for the screen

- The badge sits above the scrubber at the trailing edge, at 11.5/500 in 62% white: the source's
  name, and a chevron that opens the credits. When the sheet is untimed it also says
  `غير متزامنة`.
- The column keeps Apple's composition: right-aligned, one active line at 34/700, the neighbours
  receding. The provider layer changes what is inside the words, not how they are set.
- A track with no lyrics at all shows one line saying so, the badge reading `لا توجد كلمات`, and
  the row that opens the lyrics sources. The screen never shows an empty column.
