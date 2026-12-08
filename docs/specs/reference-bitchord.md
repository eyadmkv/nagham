# BitChord as a reference

`github.com/kushagrasinghx/BitChord`, GPL-3.0, Kotlin on Android with Go and TS for the other
platforms. It is the closest public thing to what Nagham is building, so it is worth reading.
Nothing is copied from it: the point is to adopt its *decisions*, not its code.

## How it uses am-lyrics: natively, not a WebView

The question that decides our approach, answered from its source rather than its README.

- `app/src/main/java/com/music/bitchord/ui/player/AndroidPlayerHost.kt` imports
  `com.music.bitchord.data.lyrics.LyricLine` and `LyricsTranslation`, and exposes
  `lyricsOffsetMs`, `lyricsSourceOrder`, `syncedLyrics`, `lyricsBlur`, plus
  `translateLyrics(...)` and `romanizeLyrics(...)`. All of that is Kotlin.
- There is no WebView in the lyrics path. The only `WebView` the tree shows is
  `data/innertube/potoken/PoTokenWebView.kt`, which is for Play Integrity tokens, not lyrics.
- The README credits `binimum/am-lyrics` for the "Apple-like lyrics animation", i.e. for the
  behaviour, and the implementation is theirs in Compose.

So: **BitChord reimplements the Apple Music word-by-word lyric effect natively and credits the
component as the design reference.** That is exactly the plan in `screens/15-sheet-lyrics.md`,
now backed by a second implementation rather than by our own preference.

### Why not host the component in a WebView

- Weight: a WebView adds a Chromium instance to the process, roughly 30-60 MB of RSS and a
  cold-start cost, for one sheet.
- Theming: the component is styled with CSS custom properties, so every palette, font and RTL
  change has to cross the bridge as a string, and colour roles get two sources of truth.
- Gestures: the sheet's drag-to-dismiss and the page's scroll fight each other; the component
  expects to own scrolling.
- Sync: word-level highlighting at 60fps means a `currentTime` message across the bridge every
  frame, which is where a WebView janks.
- Accessibility: Compose's semantics stop at the WebView boundary, so TalkBack reads the sheet
  as one opaque object.

Recommendation: native, as specced. The component stays a behavioural reference.

## What its UI does that reads as Apple Music

Verified from what is published: the site's hero (a phone mockup of the lyrics screen) and its
TV now-playing image. Its Android screenshots are **not** in the repository and the site has no
phone screens, so anything about the Android layout beyond the following is unverified and is
not asserted here.

- **Lyrics are the player.** The hero is not artwork and a scrubber, it is lines of text filling
  the screen over a heavy wash of the cover's colour, the active line at full brightness and the
  next lines at roughly a third. The artwork survives as a 28dp chip in the corner with title
  and artist beside it.
- **The wash is the artwork, blurred hard.** No card, no frame: the cover becomes the light in
  the room.
- **Chrome is a pill over the content.** Heart and overflow sit in circular translucent buttons
  on the wash, not in a bar.
- **Type is large, tight and heavy.** Display sizes dominate; the lyric size reads as roughly
  34-40sp at 600-700 weight.
- **Settings expose the details**: `lyricsOffsetMs`, `lyricsSourceOrder`, `syncedLyrics`,
  `lyricsBlur`, `hideLyricsPreview`, translation and romanization. Lyrics are a system with
  knobs, not a single toggle.

## Translated into Nagham, with Arabic and RTL

| Convention | Nagham version |
| --- | --- |
| Lyrics as the player | Keep. Our lyrics sheet already sits over the player; it becomes the primary surface of Now Playing in phase 3. |
| Cover as the light | Keep, already built (`.amb`, `.np-bleed`). Arabic covers are often pale and calligraphic, so the wash needs a floor: if the cover's mean luminance is above 0.6, the wash drops to 35% and the scrim rises. |
| Large, tight, heavy type | Size and weight: yes. Negative tracking: no. Arabic is joined script and negative tracking breaks the joins; Cairo at display sizes takes +1% to +2% instead. |
| Translucent chrome over content | Yes for the player only. Lists stay opaque: translucent rows over a wash is where legibility dies at 60% brightness. |
| Inset grouped lists | Adopt for Library, Settings and the queue: one rounded 12dp container per group with hairlines inside, 16dp page margins. Less stock-Material, and symmetric in RTL, which full-bleed rows are not. |
| Large title that shrinks | Adopt: 28-32dp at rest, collapsing to 20dp on scroll, with the back chevron and the previous screen's name. Our current medium app bar is static. |
| Minimal tab bar | Icon plus label, no pill indicator behind the active item (the mockups already ship none; the built M3 NavigationBar must drop it too). |
| Air over density | 56-64dp rows, one fewer section per screen, larger section heads. |
| Sheet corners | Keep 28dp, add a 1px top hairline and a lighter scrim so the player behind stays readable. |

Screens that move: **Library** and **Settings** to inset grouped lists; **Home** to a full-bleed
art band behind the app bar instead of a card; **Now Playing** to a lyrics-first layout with the
transport still fixed at the bottom; **Queue** to a grouped sheet. Now Playing's footer and the
full-bleed art stay.

## Its lyrics lesson: a source can be withdrawn

BitChord's v1.10.1 release removed the Musixmatch and PaxSenix lyrics sources after a legal
notice from Musixmatch, as reported. That is the most useful fact about lyrics architecture:
any provider can be withdrawn, and an app that hard-depends on one ships a dead feature the day
a letter arrives. The strategy that survives it is in `screens/15-sheet-lyrics.md`.

## Where real screenshots of it exist, and where they do not

Searched in the order that would have found them if they existed:

| Place | Result |
| --- | --- |
| Repository images | `Banner.png`, `Logo.png`, `app/src/main/ic_launcher-playstore.png` only. No screenshots directory, no `fastlane/`, no store metadata. |
| README | Badges only. No image but the shields. |
| Release notes (v1.10.1 and v1.10) | Text only. No embedded screenshots. |
| `bitchord.kushagrasingh.in` | The hero phone is an HTML/CSS mockup of the lyrics screen, not an image; the only image on the page is `logo-mark.svg`. `bitchord.app` is a text-only page. |
| APKPure listing for `com.music.bitchord` | **Six real captures of the app.** Home ("Listen Now"), Library, Search, and three Settings pages. |
| Reddit launch post | One image, and it is the TV render, not the phone. |

The one screenshot that circulates as "BitChord's phone" in blog posts and on the site is a
marketing render, not a capture. It is the lyrics screen and it matches the website hero.

**Not this project:** the Google Play listing titled "BitChord - Music & Playlists"
(`com.bitchord.offlineplayer`, publisher BUBLLC, "contains ads", 1.0 star, 100K+ downloads) is
a different app under the same name. The real package is `com.music.bitchord` and it ships
through GitHub releases, per `../RELEASING.md`.

## What the real Home does that ours does not

From the APKPure capture of the signed-out Home (`com.music.bitchord` 1.10.1):

1. **A source-status surface is the first thing on Home.** A wide inset card states the account
   state and carries one filled action at its trailing edge; below it, a centred connection
   error with a Retry pill. Home answers "is the source working" before it shows any music.
2. **A drawer, not only tabs.** Hamburger at the leading edge, avatar at the trailing edge, and
   a bottom nav as well. The secondary surfaces live in the drawer.
3. **A floating pill for the bottom nav**, fully rounded, translucent, with the active item's
   glyph and label in the accent colour.
4. **One wide card, not a row of three.** The only card on Home is the one that carries a state
   and an action.
5. **Error and empty states sit in the page at the same type scale** as content, not on a
   separate screen.

Consequence for Nagham: the two-source model needs (1) before it needs anything else. Both
Home devices A and C should gain a source row: the active source's name, its health, and the
one action that fixes it (re-authorise, rescan, go offline), above the first shelf.
