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

## The source, read as code

Read at `github.com/kushagrasinghx/BitChord`, main, December 2026. The UI is a Kotlin
Multiplatform module (`sharedUi/`), not an app module: the player, theme and components are
shared code, and the Android host (`ui/player/AndroidPlayerHost.kt`) owns the ExoPlayer instance
and little else. BitChord is GPL-3.0, Nagham is GPL-3.0, so reuse is compatible; what travels is
attribution, and two layers of it, because their own files credit Echo-Music (GPL-3.0) for the
nav bar and glass integration and Kyant0/backdrop (Apache-2.0) for the shaders. Nothing below is
copied code: each item is the idea, the file it lives in, and what we would write ourselves.

### The theme and colour system

`sharedUi/.../ui/theme/Theme.kt` is the finding that matters, because it contradicts the
assumption the screenshots invite: **BitChord has no dynamic colour and no Material You.** It is
a hand-picked Apple Music match, nine roles per scheme, `primary` white on black in dark and
black on white in light, `background` pure, `surface` `#0D0D0F`. Everything that looks like
dynamic theming in the app is derived from the artwork at runtime, not from the wallpaper.

- **Worth adopting:** the split between *theme* (neutral chrome, no hue) and *artwork-derived
  colour* (the page wash). That is our DESIGN 15 decision already, and the code confirms it is
  the right shape: it is what keeps a page readable when the theme and the sleeve disagree.
- **Not worth adopting:** the hardcoded nine-role scheme. Ours is generated, and the `-b`
  renders exist to prove nothing is hardcoded.
- **Arabic and RTL:** none of this changes. Colour has no direction. What does change is that a
  bundled Latin face cannot cover Arabic at all, so their font stack would fall back to the
  system Naskh on an Arabic device.

`sharedUi/.../ui/theme/ArtworkPalette.kt` (422 lines) is the best thing in the codebase.
It derives a whole page palette from the sleeve rather than one tint: a background wash, the
colour the artwork's bottom edge blurs down to, an accent, two text colours and a hairline, all
theme-aware, so the same sleeve yields a near-black tint in dark mode and a pale wash of the same
hue in light. The numbers worth stealing:

| Value | Constant |
| --- | --- |
| Sample size for the seed | 128px, `PALETTE_PX` |
| Swatches considered | 24, `SWATCH_COUNT` |
| Bottom-edge band for the blur colour | 18% of height, `EDGE_BAND` |
| Top band for the status scrim | 10%, `TOP_BAND` |
| Status scrim alpha range | 0.16 to 0.65, from the top band's luminance |
| Tint cross-fade | 260ms, `TINT_FADE_MS` |
| Seed cache | 128 entries, LRU |

Its accent scoring is the part I would take wholesale: saturation weighted by the *square root*
of population, so a sleeve that is four-fifths black sky does not accent in black, and a
monochrome sleeve does not accent in an anti-aliasing fringe. Their comment says both cases used
to produce the same maroon page.

- **Worth adopting:** all of it, as our own implementation. Our current ambience is one `--art`
  colour with two radial gradients; this is the same idea finished, with contrast math instead of
  a guess.
- **Arabic and RTL:** nothing in the palette is directional, but the text colours it derives are
  only safe if our type scale is honoured: Arabic at the same size needs more line height than
  Latin, and a derived `on-surface` that clears 4.5:1 at 14/400 Latin may not at 13/400 Arabic
  with diacritics. Our contrast guard (DESIGN 15) has to measure the Arabic pair, not the Latin.

### Typography

`Theme.kt` bundles SF Pro Display and does something deliberate and unusual: **every weight
draws one cut lighter than it is asked for** (`W400` and `W500` both draw Regular, `W600` draws
Medium, `W700` draws Semibold, `W800` draws Bold), because measured against Apple Music every
weight came out a cut heavy. Letter spacing is set per size, measured off Apple's screens, from
about +0.3 at 12 to just under nothing for semibold titles at 18 to 24. A second scale,
`LegacyTypography`, is kept behind an `AppFont` setting so the original heavier look can be
restored.

- **Worth adopting:** the documentation habit, not the numbers. "A `FontWeight` in this app names
  the step it sits at in the scale, not the cut it draws" is the sentence that makes a scale
  maintainable, and it is the same problem we have with six families and one chooser.
- **Not worth adopting:** the letter spacing, for Arabic. `letterSpacing` on joined script inserts
  gaps *inside* a word and breaks the joins; Cairo at 12 with +0.3 tracking is a broken word, not
  a spaced one. Ours applies tracking to the Latin locale only, and the Arabic scale relies on
  size and weight for hierarchy.
- **Arabic and RTL:** SF Pro has no Arabic glyphs, so their stack silently falls back on an
  Arabic device. Ours ships Arabic-first faces and never falls back.

### The translucent surfaces

`sharedUi/.../ui/components/LiquidGlass.kt` is integration glue over two vendored projects, and
its constants are a working budget for glass on Android:

| Value | What it is |
| --- | --- |
| API 31 | the floor, because the pipeline needs `RenderEffect` on a `RenderNode` |
| API 33 | the lens refraction, above that |
| Blur radius 8dp | at `GLASS_RESOLUTION_SCALE` 0.33 |
| Frost mode 16dp at 0.25 | when the lens is dropped for performance |
| Surface tint opacity 0.4 | over the sampled backdrop |
| Hairline 0.5dp, white 10% | the edge, since a themed surface has none of its own |
| Selected indicator | white 14% in dark, white 50% in light, a lift rather than a recess |

Two design details are worth stating because they are easy to get wrong: the selected tab's
indicator is *raised* (a white lift over dark glass), not a dark scrim pressed into it; and glass
content colour is pure black or white chosen from the surface's luminance, because the theme's
grey has nothing dependable to sit against behind arbitrary artwork.

- **Worth adopting:** the resolution scale. They sample and blur at a third of the pixels, on as
  many as six surfaces mid-fold, and argue the blur hides the upscale. Our spec says a 26dp blur
  at full resolution, which is four times the blur and nine times the pixels. The honest
  reconciliation: keep 26dp for the pill because it is one surface at rest, but record 8dp at
  0.33 as the fallback for the reduced-performance path, which is the same trade they made.
- **Not worth adopting:** the lens refraction. It needs API 33, it is the most expensive stage,
  and our pill is a frosted surface rather than a refractive one.
- **Arabic and RTL:** none. The edge highlight is symmetric.

`sharedUi/.../ui/components/BottomFadeScrim.kt` (165 lines) is the scrim, and it is better than
ours in two ways. It is a 16-stop gradient eased with `EaseInCubic` rather than a two-stop linear
ramp, because a straight line through low alphas bands visibly on an 8-bit display; and it is
flat colour rather than a blur, deliberately, because a blur there has to sample the feed on
every frame of the scroll. Heights: 180dp for the bar alone, 254dp with the mini player stacked,
animating over 220ms so the floor grows with the player rather than ahead of it.

The same file holds `FloatingBarsTapGuard`, which we do not have and should: a dead strip across
the foot of the screen, as tall as the floating bars plus 8dp, that consumes touches so a thumb
that misses a tab lands on nothing instead of playing the row passing underneath. It reads the
bar height in layout only, because the bar changes height on every frame of its fold.

### The player

`ui/player/AndroidPlayerHost.kt` owns ExoPlayer and nothing else; `PlayerHost`, `NowPlayingScreen`
(4,767 lines), `PlayerControls` (2,399) and the motion files are shared and platform-free. The
composition worth learning is the wash: `MeshGradient.kt` and `ArtworkMeshBackdrop.kt` build the
background from the artwork palette rather than from a blurred bitmap, which is what lets the
player re-theme in 260ms when the track changes instead of cross-fading two images.

- **Worth adopting:** the host/UI split (a thin platform host behind a shared player surface) and
  the palette-driven wash. Both are structural, and both matter for us because our player is the
  screen the owner will judge hardest.
- **Arabic and RTL:** the transport mirrors (previous on the right), the progress fills from the
  right, elapsed sits right and remaining left, and the artwork's shadow is symmetric so it needs
  no change.

### Lists and cards

`sharedUi/.../ui/components/Common.kt` holds the shared list and card primitives; the screens
compose them rather than each rolling its own row. Our grouped inset list at 12dp with hairlines
inset to the text edge is the same shape, arrived at independently.

- **Worth adopting:** one row component with the hairline drawn by the row and suppressed on the
  last child, which is exactly what our mockups do and worth keeping as a component rule.
- **Arabic and RTL:** hairlines inset from the *text* edge rather than a fixed side, so they
  mirror without a special case.

### The pill navigation and its collapsed state

`GlassNavBar.kt` (536 lines) sits on `floatingtabbar/FloatingTabBar.kt`, which is Elyes Mansour's
`FloatingTabBar` v1.0.1 (Apache-2.0), vendored and patched: a tab pill with an `inlineAccessory`
slot (collapsed) and an `expandedAccessory` slot (expanded), and a scroll connection that flips
between them. Search is the last tab and, collapsed, becomes its own circle at the end of the row.

Measured values: expanded tab row 62dp, collapsed 48dp; collapsed gutter 28dp from the screen
edge with 14dp between items, lifted 7dp so the two states share a centre line; accessory title
13sp/700 with 0.15 tracking, artist 12sp with 0.35; artwork 30.4dp at 5.7dp radius; expanded play
glyph 29dp; press response a 1.04 scale on a medium-low spring.

- **Worth adopting, and better than ours:** in the collapsed state the now-playing controls live
  *inside the bar's own glass surface*. There is no second fill, so there is one backdrop sample
  instead of two, and it reads as one object rather than a bar with a capsule in it. Our mockup
  draws the capsule as a separate element; the build should not.
- **Not worth adopting:** their threshold. It is a flat 50dp of accumulated scroll, reset on
  direction change, with no velocity term and no re-expansion at the top of a list. Our spec (24dp
  with a velocity floor, 12dp back up, and expansion at the top or after 600ms at rest) is finer
  and covers the cases theirs misses.
- **Arabic and RTL:** their bar is built with `Row` and start/end padding, so it mirrors; what does
  not mirror is the glyph set, which is Material rounded icons that have no RTL variants. Ours
  mirrors chevrons and arrows of travel and never the external-link glyph.

### Animations and their specs

| Animation | Spec | File |
| --- | --- | --- |
| Bar expand/collapse | `AnimatedContent`, centre-aligned so it morphs around the centre | `FloatingTabBar.kt` |
| Selection pill | inflates past the bar, springs to the tab, squashes on acceleration, sheds the glass into a flat fill on landing | `GlassSelectionPill.kt` |
| Accessory press | scale 1.04, `Spring.StiffnessMediumLow` | `GlassNavBar.kt` |
| Palette change | 260ms colour cross-fade, skipped when the colours were ready on the first frame | `ArtworkPalette.kt` |
| Scrim height | 220ms tween, matched to the mini player appearing | `BottomFadeScrim.kt` |
| Play/pause glyph | its own motion object, so the glyph morphs rather than swaps | `PlayerPlayPauseMotion.kt` |

- **Worth adopting:** the principle in the palette comment, that a cross-fade is skipped when
  there is nothing to fade from, so the first frame is already correct instead of animating in
  front of the user; and the play/pause glyph morph, which is the one place a swap is visible.
- **Arabic and RTL:** horizontal springs reverse with the layout; nothing else changes.

### Status bar icons

`SystemBarIcons` exists because `enableEdgeToEdge()` decides icon contrast from the *system* dark
mode, which is the wrong input the moment the app's theme disagrees with it: light theme on a
phone in dark mode left white icons on a white bar. It takes the answer as a parameter so the
player can pass its own stable value.

- **Worth adopting:** the whole idea, including the parameter. We are dark-only today, so it is
  cheap to add now and expensive to retrofit when a light theme lands.
