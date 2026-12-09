# Streaming

Nagham plays files on the phone. This branch adds a second source: YouTube Music, through
[InnerTubeX](https://github.com/MetrolistGroup/innertubex) as a published dependency. Nothing is
vendored and no extraction protocol is copied; the library owns the protocol, this app owns the
token, the caches and the player.

Streaming is off unless the owner turns it on (`Settings.streaming`, default false). Local files
always win over a stream: `LocalFirst` answers that question before anything is resolved.

## The layers

```
StreamingRepository            one place that wires the rest; what NaghamApp holds
  ├── WebViewBotGuardMinter    hidden WebView + the four attestation steps
  ├── TokenService             token cache, single flight, cooldown after a failed mint
  ├── InnerTubeTokenProvider   the library's TokenProvider over TokenService
  ├── InnerTubeStreamClient    the only file that imports the library (search, browse, extract)
  └── StreamResolver           single flight, expiry-aware stream cache, per-client failure memory
```

`StreamingDataSourceFactory` (playback) is the other end: a queued item carries
`nagham-stream://video/<id>`, and the signed URL is resolved when the player opens it. A URL that
expires in the queue is re-resolved instead of failing, and the queue never holds a signed URL.

## Why the token service is its own component

Reading and searching need no attestation. Extraction does. So search and browse keep working
while the minter is warming up, broken, or deliberately disabled, and a token failure never looks
like a broken track.

The minter runs YouTube's own BotGuard interpreter in a WebView whose page is a local asset that
loads nothing itself (`app/src/main/assets/po_token.html`). The four steps:

1. the watch page returns the attestation challenge;
2. the interpreter script for that challenge is fetched from `www.google.com` (the library
   validates the URL before it is used);
3. the interpreter runs and produces a snapshot with the web-po signal array;
4. the snapshot is exchanged for an integrity token, and that token becomes a minter.

Tokens are bound two ways: the player request token to the visitor, the streaming token to the
video. Both are minted once per video and cached; `invalidate()` drops them all and is called when
the CDN rejects one.

## The failure taxonomy

`StreamFailure` is the contract between extraction and the UI. The distinction that matters:

| branch | whose problem | what happens next |
| --- | --- | --- |
| `Offline` | the network | retry when it is back; nothing remembered |
| `TokenRequired` / `TokenRejected` | ours | mint again, retry once; never a song state |
| `Restricted` | the track's, in this region | re-checked later, never cached as permanent |
| `Gone` | the track's | remembered 10 minutes in memory, then re-checked |
| `NoPlayableStream` | this player | e.g. a SABR-only response; not a dead track |
| `ClientRejected` | one extraction profile | that profile is skipped for 5 minutes |
| `Exhausted` | the ladder | last reason kept for the report |

"Unavailable" is never written to the database. Every memory above is in-process and time-boxed,
so a track that YouTube briefly refused plays again without the app being reinstalled or the
library rescanned.

## What still has to happen before this compiles

This branch does not touch `gradle/libs.versions.toml` or `build.gradle.kts`: the toolchain move
below is big enough that it needs its own sequenced change, and it collides with UI work in flight.

1. InnerTubeX v0.13.2 is built with Kotlin 2.4.21, AGP 9.5.0 and compileSdk 37, so the app's
   toolchain has to move before the dependency can be added (see the report that came with this
   branch for the exact lines).
2. The JitPack repository has to be declared in `settings.gradle.kts`.
3. A ktor engine (`ktor-client-okhttp`) has to be on the classpath: the library brings
   `ktor-client-core` but no engine.
4. The About screen owes the library a credit line with its pinned version (GPL-3.0, docs/RELEASING.md).
5. Search, browse and the streaming switch need UI entry points. None of that is in this branch.

## Testing on a device

The pure parts (resolver, token cache, local-first match, the shelf parser) are unit tested in
`app/src/test/kotlin/com/eyadmkv/nagham/data/streaming/`. The WebView minter cannot be tested off
device: the first thing to check is that a search plays a track, which exercises all four
attestation steps at once. If search works and playback returns `TokenRequired`, the minter is the
part to look at, not the resolver.
