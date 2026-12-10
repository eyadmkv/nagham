# DESIGN.md — the Nagham system

The design system for Nagham. Everything in `../mockups/screens/` is built from the values on
this page, and the Compose build must use these same values. If a screen and this document
disagree, the screen is right and this document gets fixed.

Contents
1. How colour works
2. Colour roles, both schemes
3. Colour usage rules
4. Type
5. Shape
6. Spacing and layout
7. Depth: tonal surfaces, hairlines, scrims
8. Components
9. Motion
10. Iconography
11. Artwork treatment
12. Fixed vs dynamic
13. Implementation mapping

---

## 1. How colour works

Nagham uses **Material You dynamic colour**: the palette is generated from the user's
wallpaper. On Android 12 and later, `dynamicDarkColorScheme(context)` supplies it. The app
consumes only M3 role names (`primary`, `surfaceContainerHigh`, …), never literal colours,
so a new wallpaper re-themes every screen with no code change.

Below Android 12, the app falls back to the committed scheme built from seed `#C98A3C`
(scheme A), generated the same way. The two committed schemes exist so the mockups can show
the range:

| | Scheme A (default) | Scheme B (alternate) |
| --- | --- | --- |
| Seed (wallpaper source colour) | `#C98A3C` warm ochre | `#3D6FE0` cool blue |
| Renders | `NN-*.png` | `NN-*-b.png` |
| Character | warm, sand and amber, paper-like surfaces | cool, steel and blue, night-sky surfaces |

Generation, as implemented in `../mockups/source/scheme.py`: the seed is converted to OKLab,
hue and chroma are kept, and a tonal palette is produced at the M3 tone targets
(0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 95, 99, 100). Roles are assigned by the standard
Material 3 dark mapping (primary = P80, on-primary = P20, primary-container = P30,
on-primary-container = P90, and so on), with neutral tones for surfaces and neutral-variant
tones for outlines. Dark theme is the only theme designed so far.

## 2. Colour roles, both schemes

Values are the exact tokens in `../mockups/source/base.css` (`:root` for scheme A, the
`.screen.scheme-b` override for scheme B) and the exact values the renders use.

### Scheme A — warm (default, seed `#C98A3C`)

| Role | Value |
| --- | --- |
| primary | `#F5B975` |
| on-primary | `#462900` |
| primary-container | `#643D01` |
| on-primary-container | `#FFDCB7` |
| secondary | `#DEC1A1` |
| on-secondary | `#422B0E` |
| secondary-container | `#5A4125` |
| on-secondary-container | `#FBDDBC` |
| tertiary | `#B5D294` |
| on-tertiary | `#233800` |
| tertiary-container | `#385014` |
| on-tertiary-container | `#D0EFAF` |
| surface | `#151311` |
| surface-dim | `#151311` |
| surface-bright | `#3B3936` |
| surface-container-lowest | `#100E0C` |
| surface-container-low | `#1D1B19` |
| surface-container | `#211F1D` |
| surface-container-high | `#2C2927` |
| surface-container-highest | `#373431` |
| on-surface | `#E4E2E0` |
| on-surface-variant | `#CDC5BD` |
| outline | `#978F88` |
| outline-variant | `#4C463F` |

### Scheme B — cool (alternate, seed `#3D6FE0`)

| Role | Value |
| --- | --- |
| primary | `#AAC7FF` |
| on-primary | `#04247A` |
| primary-container | `#1A3E96` |
| on-primary-container | `#D5E3FE` |
| secondary | `#ACC7FB` |
| on-secondary | `#1B2E58` |
| secondary-container | `#304572` |
| on-secondary-container | `#D5E3FF` |
| tertiary | `#E4B3E8` |
| on-tertiary | `#461D4A` |
| tertiary-container | `#5E3462` |
| on-tertiary-container | `#FBD3FF` |
| surface | `#121316` |
| surface-dim | `#121316` |
| surface-bright | `#38393C` |
| surface-container-lowest | `#0D0E10` |
| surface-container-low | `#1A1C1E` |
| surface-container | `#1E2022` |
| surface-container-high | `#282A2D` |
| surface-container-highest | `#333538` |
| on-surface | `#E1E2E5` |
| on-surface-variant | `#C2C7D0` |
| outline | `#8C919A` |
| outline-variant | `#43474F` |

Only these roles are used. No colour is invented anywhere in the app: everything else is
`on-surface`, `on-surface-variant`, or one of the surface containers.

## 3. Colour usage rules

The discipline that keeps Nagham from looking like a stock Material demo: **primary means
state, and almost nothing else.**

| Role | Where it is allowed |
| --- | --- |
| primary | the playing track's title, the filled part of a slider, the play/pause glyph in the mini player, an active toggle (shuffle/repeat on), the "Edit" action, the position of the playhead |
| primary-container | the 64dp play FAB on Now Playing and the 48dp play button on the continue card |
| on-primary-container | the glyph inside those two buttons |
| secondary-container | the navigation-bar indicator pill, the selected chip, the rescan icon tile in Folders |
| on-secondary-container | icon and label inside those |
| surface-container-high | cards (continue card, album cards' backdrop if any, scan row, mini player, search field) |
| surface-container-low | the queue bottom sheet |
| on-surface | primary text, icons at rest, the play/pause glyph in the transport |
| on-surface-variant | secondary text, metadata, inactive icons, durations, dividers' text neighbours |
| outline-variant | 1dp dividers, slider track, sheet grab handle, chip borders |
| outline | only when a divider needs to survive on top of artwork |

Explicitly **not** allowed: a coloured app bar, a coloured card, coloured body text,
gradient buttons, coloured icons in the nav bar when inactive, or more than one accent on a
screen at a time.

Tints used as overlays:

- Playing row in the queue: `primary` at 10% (`rgba(245,185,117,.10)` in scheme A; in the
  build use `primary.copy(alpha = 0.10f)` so it follows the wallpaper).
- Blurred artwork backdrop: artwork blurred 60px, saturation ×1.2, brightness ×0.7, at 30%
  opacity on Now Playing and 35% behind the queue sheet, then covered by a vertical scrim
  from the surface colour at 30% → 62% → 92% → opaque surface at the bottom.
- Sheet backdrop: the screen behind the queue sheet is dimmed with `#0C0B09` at 42%.

## 4. Type

**Cairo**, variable, weights 400 / 500 / 600 / 700. Cairo is used for every string,
Latin included; Inter is present in the mockup assets only for the small tabular times
where Cairo's figures looked loose, and the build should use Cairo with tabular figures
(`FontFeatureSetting "tnum"`) instead of a second family.

| Token | Size | Line height | Weight | Tracking | Used for |
| --- | --- | --- | --- | --- | --- |
| display | 36 | 1.22 | 700 | −0.01em | the wordmark and the largest library numbers |
| headline-l | 28 | 1.29 | 700 | −0.005em | medium top app bar title |
| headline-s | 24 | 1.33 | 700 | 0 | Now Playing track title |
| title-l | 22 | 1.27 | 600 | 0 | small top app bar title, section heads |
| title-m | 16 | 1.5 | 600 | 0 | list primary text in dialogs, card titles |
| title-s | 14 | 1.43 | 600 | 0 | dense list titles |
| body-l | 16 | 1.5 | 400 | 0 | long-form text (about, lyrics) |
| body-m | 14 | 1.43 | 400 | 0 | default body |
| body-s | 12 | 1.33 | 400 | 0 | metadata lines, durations |
| label-l | 14 | 1.43 | 500 | 0 | buttons, chips |
| label-m | 12 | 1.33 | 500 | 0 | navigation labels, timestamps |
| label-s | 11 | 1.45 | 500 | 0 | the smallest metadata, "يُشغَّل الآن" |

Screen-specific sizes that deviate from the scale, and why:

- List item titles: 15/600 (between title-s and title-m) because 14 is too light against
  48dp artwork and 16 wraps in a 360dp column.
- Now Playing artist: 13, album line: 11 at 80% opacity, so the hierarchy under a 24pt
  title stays legible without competing.
- Queue rows: title 13.5/600, artist 11, duration 11.5.
- Seek times: 11.5, tabular, `on-surface-variant`.

Rules:

- Numerals are **Arabic-Indic** everywhere (٠١٢٣٤٥٦٧٨٩), tabular in every time, count and
  duration so digits do not jitter as the clock runs.
- Never set `letter-spacing` on Arabic body text; the negative tracking on display and
  headline sizes is at most −1% and exists to tighten the large lines only.
- Text is never smaller than 11sp. Text never sits on artwork without a scrim.
- Truncation: single line with an ellipsis for titles, artists and album names. Never
  shrink type to fit; never wrap a list title to two lines.

## 5. Shape

| Element | Radius |
| --- | --- |
| artwork (all sizes: 36, 40, 48, 84, 100–116, 168, 312dp) | **6dp** |
| cards, tonal containers, icon tiles, scan row | 12dp |
| chips | 8dp |
| icon buttons (40dp) | 20dp (circle) |
| filled / tonal buttons (40dp high) | 20dp (pill) |
| search field (52dp high) | 26dp (pill) |
| mini player (56dp high) | 14dp |
| navigation indicator pill (58×30) | 15dp |
| play FAB (64dp) | 32dp (circle) |
| queue bottom sheet | 28dp top corners only |
| slider track, handle | 2dp |

The artwork radius is the signature: **6dp**, smaller than M3's default 12dp, so covers read
as printed sleeves. Do not let a Material default of 12dp land on artwork.

## 6. Spacing and layout

- Frame: 360×780dp (rendered 1080×2340 at 3×).
- Vertical chrome: status bar 26dp, gesture bar 22dp (104×4dp pill at 55% white), navigation
  bar 76dp, mini player 56dp with 8dp side margins and 8dp below.
- Page margin: **16dp**. Content edge to content edge.
- Section rhythm: 24dp between sections; 12–14dp between a section head and its content.
- List items: 60dp high, 48dp artwork, 12dp gap to text, divider inset to start at 76dp
  from the leading edge (past the artwork) and 16dp from the trailing edge.
- Album track rows: 52dp high, no artwork, divider inset 42dp.
- Queue rows: 52dp, 36dp artwork, 10dp gap, drag handle on the leading edge, divider inset
  58dp.
- Album grid: 3 across on Library and Search (100–104dp art, 12dp gutter), 2.6 visible on
  Home's shelf (116dp art) to signal horizontal scrolling.
- Touch targets are at least 48dp even where the icon is 22dp (icon buttons are 40dp with
  an expanded hit area).

## 7. Depth

No drop shadows anywhere. Depth comes from three things only:

1. **Tonal ladder.** `surface` → `surface-container-low` → `container` → `high` →
   `highest`. Cards sit one step above the surface they are on; sheets sit below it.
2. **Hairlines.** 1dp `outline-variant` dividers between rows, and a 1dp inset ring of
   `#E6E2D8` at 10% opacity around large artwork (≥168dp) so a dark cover does not bleed
   into a dark surface.
3. **Scrims.** Blurred artwork + vertical scrim for the player and queue; a 42% dim behind
   the queue sheet.
4. **Translucency.** Chrome that floats over content is frosted, so the content keeps
   moving underneath it instead of being cut off by an opaque bar (see 9.5).

### Translucent chrome

Two surfaces in the app are frosted rather than opaque, and two become frosted while
content is scrolled beneath them:

| Surface | Fill | Blur | Hairline |
| --- | --- | --- | --- |
| Queue bottom sheet | `surface-container-low` at 86% | 34dp, saturation ×1.7 | none (its top radius separates it) |
| Mini player (when floating over a scrolled list) | `surface-container-high` at 76% | 26dp, saturation ×1.7 | 1dp `outline-variant` at 55% |
| Top app bar (Home, Library) once content is beneath it | `surface` at 82% | 20dp | 1dp `outline-variant`, fading in with scroll |
| Now Playing top row | none: glyphs sit directly on the blurred artwork backdrop, no container | — | — |

Frost is never used on cards, list rows, chips or buttons. On Android the implementation is
`Modifier.blur()` on a backdrop layer (or `RenderEffect` on API 31+), with a flat
`surface` fill at 92% on older versions where blur is unavailable. This build is that case: it
draws no blur, so the chrome is filled solid rather than at the translucent values above. With reduce-transparency
or reduce-motion on, frosted surfaces become opaque.

## 8. Components

**Navigation bar** — 76dp, `surface-container` background, four items: استمع (headphones),
المكتبة, البحث, الإعدادات. Icon 22dp over an 11dp label, 3dp gap. The active item gets a
58×30dp `secondary-container` pill behind a 22dp icon and `on-surface` label colour;
inactive items are `on-surface-variant`.

**Top app bar** — small (64dp) with a 22/600 title and up to three 40dp icon buttons;
medium (112dp, bottom-aligned, 12dp bottom padding) with a 28/700 title, used on Home and
Library where the title is the page's identity.

**Icon button** — 40dp circle, 22dp glyph, `on-surface-variant`; `on-surface` when it is the
active state of a toggle.

**Chip** — 32dp high, 8dp radius, 1px `outline-variant` border, 13/500 label,
`on-surface-variant`. Selected: `secondary-container` fill, no border, `on-secondary-container`
label at 600, optional 16dp leading glyph.

**List item** — 60dp, 48dp artwork at 6dp radius, title 15/600, subtitle 12 in
`on-surface-variant`, trailing duration 12 tabular in `on-surface-variant`, hairline divider.

**Album card** — square artwork at 6dp radius, then title 14/600 and artist 12 in
`on-surface-variant`, 8dp below the art, 2dp between the two lines. No card background; the
art is the card.

**Continue card (Home)** — 84dp artwork, `surface-container-high` at 12dp radius, title
14/600 ("تابع من حيث توقفت" label above the card), track name + "من {album}" + remaining
time, and a 48dp `primary-container` circular play button at the trailing edge. Padding
12dp, gap 12dp.

**Mini player** — 56dp high, 8dp margins, 14dp radius, `surface-container-high`. 40dp
artwork at 6dp, title 13/600 and artist 11, then a 40dp play/pause icon button in `primary`
and a 40dp next button in `on-surface`. A 2dp `primary` progress line runs along the bottom
edge of the container, inset to the radius.

**Play FAB (Now Playing)** — 64dp circle, `primary-container`, 26dp glyph at 2.2 stroke.
The only large filled surface on the screen.

**Slider** — 4dp track in `outline-variant`, 4dp active segment in `primary` growing from
the **start edge (the right, in RTL)**, and a 4×20dp `primary` handle with 2dp radius. The
touch target is 48dp high.

**Bottom sheet (Queue)** — 496dp tall, `surface-container-low`, 28dp top corners, 32×4dp
grab handle in `outline-variant` at 10dp from the top. Header row: title 18/700, counter
12/500 in `on-surface-variant`, "تعديل" action 13/600 in `primary`.

**Search field** — 52dp high, 26dp radius, `surface-container-high`, 20dp search glyph at
the leading edge (it is also the submit button, since it is the affordance everywhere else),
text 15/500, placeholder in `on-surface-variant`, and a 28dp clear button at the trailing edge
when the field has content. No "إلغاء" beside it: the clear button empties the field, which is
the only thing إلغاء did, and one control beats two that do the same job.

**Segmented control** — 42dp track, 21dp radius, `surface-container-high`, 4dp inset. The
selected segment is a full-height pill in `secondary-container` with its label at 600 in
`on-secondary-container`; unselected labels are 12/500 in `on-surface`. Two options split the
track evenly; more than two take the width their labels need and scroll, with the trailing
28dp faded out so the cut lands between words rather than through one. Selection changes
colour over 150ms; nothing slides.

**Search row** — 60dp, 52dp artwork at 6dp radius, title 16/600, second line 14 in
`on-surface-variant`, trailing duration 12 tabular, then a 36dp overflow button whose glyph
sits 8dp from the screen edge. Divider starts at 84dp (gutter 16 + art 52 + gap 14) and stops
at 16dp. The row is the app's shared row: every list is meant to end up on it.

**Row sheet** — the overflow of a list row: grab handle, the row itself (52dp artwork, title
16/600, second line 14), then one 52dp row per action at 14.5 in `on-surface`. Only actions
the app can carry out are ever listed.

**Empty state** — centred, 24dp glyph in `on-surface-variant`, a title at 16/600, one line
of body at 13 in `on-surface-variant`, and at most one filled button. Never an illustration.

## 9. Motion, gestures and feel

Nagham moves like a current iOS app, expressed in Material terms: springs instead of linear
easing, transitions the finger can grab and reverse, chrome that lets content pass
underneath, and haptics at the moments that confirm an action. The mockups are stills, so
this section is the spec the build is held to in motion (phase 3 in `ROADMAP.md`).

### 9.1 Principles

- **Interruptible.** Any transition the finger starts can be reversed from any point, and
  the current velocity is carried into the spring that finishes it. No transition locks the
  UI out until it completes.
- **Springs, not durations.** Defaults: `dampingRatio 0.85`, `stiffness 500` for sheets,
  expansion and the player; `dampingRatio 0.9`, `stiffness 400` for settling lists and
  scroll. Durations below are the equivalent at default settings, quoted for spec and QA.
- **Overshoot only where a physical object would.** The sheet, the artwork, and a list's
  rubber band may overshoot. Type, colour and dividers never bounce.
- **Direction means something.** Forward navigation grows out of the element that was
  touched; dismissal shrinks back into it.
- **Reduce motion.** With the system setting on, every transform becomes a 120ms cross-fade,
  springs become linear, the rubber band clamps, and parallax stops.

### 9.2 Transitions

| Transition | Spec |
| --- | --- |
| Mini player → Now Playing | container transform, spring damping 0.85 / stiffness 500 (≈400ms); artwork grows 40dp → 312dp with its 6dp radius held constant; title and artist cross-fade in the last 40% of the expansion; the blurred backdrop fades in from 0 to 30% over the same interval |
| Now Playing → mini player | the same transform reversed, 350ms, artwork shrinking into the mini player's slot; if dismissed by drag, the position is carried, not restarted |
| Album → Now Playing | shared-axis X, 300ms forward / 250ms back; artwork is the shared element |
| Tab switch (bottom nav) | fade-through 200ms, 30ms stagger; no slide |
| Queue sheet open / close | spring, damping 0.85 / stiffness 500 (≈300ms); scrim fades to 42% over 200ms |
| Track change | artwork and backdrop cross-fade 400ms; title/artist cross-fade 200ms with a 4dp rise |
| Play / pause | glyph scale 0.9 → 1.0 over 150ms; the button itself does not cross-fade |
| Slider drag | handle widens 4dp → 6dp while held, track stays 4dp; the fill follows the finger with no lag |
| Chip select | container colour and border animate 150ms; no size change |
| List item press | M3 bounded ripple; the row does not scale |
| Scan in progress | indeterminate 2dp `primary` line under the scan row; no spinner dialogs |
| Search results | results cross-fade 120ms when the query changes; the field never re-lays-out |

### 9.3 Gestures

| Gesture | Where | Spec |
| --- | --- | --- |
| Drag up on the mini player | any screen with the mini player | the player expands with the finger 1:1 from the drag distance; releasing past 25% of the screen height or with 600dp/s of upward velocity completes it, otherwise it springs back; grabbing it mid-expansion hands the transition back to the finger |
| Drag down on Now Playing | player | the sheet follows the finger; the artwork scales down toward the mini player's 40dp rect as it travels; releasing past 20% of the height or 700dp/s downward dismisses; the scrim behind lightens proportionally |
| Swipe the artwork | player | horizontal swipe to change track, the artwork following the finger with a 0.4 parallax on the neighbouring cover; commits at 25% of the width or 500dp/s; cancelled if vertical movement dominates; the transport does not move |
| Drag the sheet | queue | one detent at 60% height and one at full; rubber-band resistance 0.35 beyond either; releasing past 40% of travel or 800dp/s settles to the nearer detent |
| Long-press then drag | queue rows (edit mode), playlist rows | row lifts (elevation by tone, 2dp scale, soft haptic), others shift with a spring, drop settles in 200ms |
| Pull down at the top of a list | all lists | iOS-style rubber band, resistance 0.3, spring back 300ms damping 0.9; no Android stretch or glow |
| Pull down on the scan row | Folders | triggers a rescan at 72dp of travel, with the row's icon rotating 180° and a soft haptic |
| Swipe a row | library track rows | reveals nothing in v1: no swipe actions until they are designed |

### 9.4 Haptics

| Moment | Feedback |
| --- | --- |
| Play / pause | light impact |
| Chip select, filter change | selection tick |
| Sheet crossing a detent | soft impact |
| Drag-reorder pickup and drop | rigid impact, once each |
| Rescan start | soft impact |
| Track change by swipe | light impact at commit, none while dragging |
| Scroll, hover, typing | none |

Haptics respect the system setting; nothing is fired on a repeating timer.

### 9.5 Edge-to-edge and translucent chrome

- The app draws edge to edge. On Now Playing and Queue the blurred artwork runs under the
  status bar and behind the gesture bar; status-bar icons are light, over the scrim, never
  on their own bar.
- The navigation bar sits on `surface-container`, opaque, so the content edge is crisp; the
  gesture pill floats above it.
- The mini player and the queue sheet are frosted (specs in section 7) so content reads
  through them.
- The top app bars on Home and Library start fully transparent over the surface and pick up
  frost plus a hairline as content scrolls beneath them; the title collapses from 28 to 22
  over the first 64dp of scroll and the wordmark and metadata fade out by 40dp.
- Nothing is inset for the notch beyond the safe-area padding on the text columns.

### 9.6 Borrowed from iOS, and what stayed Material

Borrowed, because it makes a music player feel current:

- Full-bleed artwork-derived background on the player, gradient from a lighter top to a
  darker bottom, so the controls and scrubber read against it
  ([YouTube Music's iOS Now Playing redesign](https://9to5google.com/2024/05/17/youtube-music-now-playing-gradient-iphone/)).
- Swipe on the artwork to change track, with no chrome moving
  ([YouTube Music for iOS, v7.04](https://www.phonearena.com/news/youtube-music-for-ios-finally-lets-you-swipe-for-next-or-previous-song_id159214)).
- Secondary actions as floating text rather than boxed containers (the same redesign dropped
  the containers around Up Next, Lyrics and Related).
- A mini player that morphs into the full player when tapped or pulled up, as an interruptible
  container transform ([SwiftUI Blocks: Expanding Mini Player](https://swiftuiblocks.dev/catalog/media/expanding-mini-player/)).
- Translucency used only for the functional layer over content, never for decoration, and
  sparingly, with custom backgrounds removed so the system effect is not fighting them
  ([Apple: Adopting Liquid Glass](https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass)).
- Spring-driven, interruptible sheets with rubber-banding, and momentum that carries through
  a release.
- Large collapsing titles and a tight type rhythm, so the top of a page reads as one block
  rather than a bar plus a heading.

Stayed Material, because it is Nagham's and because the phone is Android:

- M3 colour roles and dynamic colour from the wallpaper, not a gradient derived from art.
- M3 navigation bar, chips, FAB, and the tonal surface ladder.
- M3 ripple and the M3 state layers on interactive surfaces.
- The 6dp artwork radius, hairlines and flat tonal surfaces.
- Arabic RTL as the native layout, with the transport mirrored, which no iOS music app does.

Rejected: glass on cards and list rows, and icon-only toolbars with no labels in the
navigation bar.

Revisited: the iOS-style segmented control. It was rejected here on the grounds that chips do
the same job in Material, and that holds where the choices are free-form — artist chips, filter
tags. It does not hold where the choices are one axis with one answer and the answer is
persistent: which source a search goes to, and which of the five result filters is on. There
chips would read as removable tags and would take a second row of chrome. The control is in
§8 with the reference build's metrics, and it is the only place a segmented control appears.

## 10. Iconography

- Source: Lucide, 1.8dp stroke, round caps and joins, 24dp grid, rendered at 22dp in app
  bars and nav, 20dp in secondary controls, 28dp for the skip glyphs, 26dp inside the play
  FAB, 18dp in buttons.
- Play and pause are the only **filled** glyphs (they read better as solid shapes at
  small sizes); everything else is stroked.
- RTL: directional icons mirror (`arrow-left`/`arrow-right`, skip-previous/skip-next,
  chevrons). Non-directional icons (shuffle, repeat, heart, cast, queue) never mirror.
- Icons are drawn to the optical centre of their touch target, not the geometric centre of
  the bounding box.

## 11. Artwork treatment

- Square, `ContentScale.Crop`, 6dp radius, no border at small sizes.
- At 168dp and above, add the 1dp inset ring at 10% white so the edge is visible on a dark
  cover.
- Now Playing and Queue use the same artwork as a full-bleed blurred backdrop: blur 60px,
  saturation 1.2, brightness 0.7, 30–35% opacity, scaled 1.3 to hide blur edges, then the
  vertical scrim. The backdrop is always the *current* track's art.
- Missing artwork: a `surface-container-highest` square at the same size and radius with a
  22dp music-note glyph centred in `on-surface-variant` at 60%. Same footprint, no layout
  shift.

## 12. Fixed vs dynamic

| Fixed | Dynamic |
| --- | --- |
| type scale, Cairo, Arabic-Indic numerals | every colour role |
| shape scale, the 6dp artwork radius | surface ladder values |
| spacing, page margins, row heights | divider tone |
| icon set and stroke | FAB and play-button colour |
| layout of all seven screens | the 10% tint on the playing row |
| motion specs | the blurred backdrop's cast |

## 13. Implementation mapping

- `MaterialTheme.colorScheme` = `dynamicDarkColorScheme(context)` on Android 12+, else the
  scheme built from seed `#C98A3C` (the values in section 2, scheme A).
- `MaterialTheme.typography`: one `FontFamily` (Cairo), sizes and line heights from
  section 4, with `letterSpacing` set per token and `fontFeatureSettings = "tnum"` on every
  time and count style.
- `MaterialTheme.shapes`: `extraSmall = 6.dp` (artwork), `small = 8.dp` (chips),
  `medium = 12.dp` (cards), `large = 14.dp` (mini player), `extraLarge = 28.dp` (sheet).
- Dividers: `HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)` with
  `Modifier.padding(start = 76.dp, end = 16.dp)` on list rows.
- The mockup CSS is the reference implementation; `../mockups/source/base.css` holds every
  token and component style, and re-rendering it is how a design change is validated.

---

## 14. Research

Sources consulted for the motion and material sections, read on 9 December 2026:

- Apple, *Adopting Liquid Glass* — https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass :
  translucency as a distinct functional layer for controls and navigation, adapting to
  overlap and focus, reducing custom backgrounds in bars and sheets, using it sparingly, and
  honouring reduce-transparency and reduce-motion settings.
- 9to5Google, *YouTube Music rolls out Now Playing gradient redesign on iPhone* (17 May 2024)
  — https://9to5google.com/2024/05/17/youtube-music-now-playing-gradient-iphone/ : a gradient
  background derived from the album art, lighter at the top and darker below so controls and
  the scrubber stand out; Up Next, Lyrics and Related no longer in a container; swipe up for
  the queue with no pull-tab indicator.
- PhoneArena, *YouTube Music for iOS finally lets you swipe for next or previous song*
  (10 June 2024) — https://www.phonearena.com/news/youtube-music-for-ios-finally-lets-you-swipe-for-next-or-previous-song_id159214 :
  version 7.04 added a swipe on the album artwork to change track.
- 9to5Google, *YouTube Music Now Playing redesign reorganizes controls* (20 Nov 2024) —
  https://9to5google.com/2024/11/20/youtube-music-now-playing-controls/ : controls moved
  directly under the title and artist and made larger, and the timeline drawn as a rectangle
  whose playhead appears on interaction. Not adopted: Nagham keeps the transport below the
  seek bar, which reads better in RTL and keeps the FAB in thumb reach.
- SwiftUI Blocks, *Expanding Mini Player* — https://swiftuiblocks.dev/catalog/media/expanding-mini-player/ :
  a mini player that morphs into a full player when tapped or pulled up.
- Apple Human Interface Guidelines, *Materials*, *Motion* and *Sheets* —
  https://developer.apple.com/design/human-interface-guidelines/materials ,
  https://developer.apple.com/design/human-interface-guidelines/motion ,
  https://developer.apple.com/design/human-interface-guidelines/sheets . These pages render
  client-side and returned no readable text to the fetch, so nothing here is quoted from
  them; the sheet and motion behaviour above is specified from the platform's observed
  behaviour and the Liquid Glass guide.

## 15. Palette system

Status: proposed, not decided. Section 1 still describes the two seeded schemes the mockups
were drawn with. This section replaces them once the direction is chosen.

### 15.1 What the research says

**Material You / HCT** (m3.material.io/blog/science-of-color-design). One source colour yields
five tonal palettes; a palette fixes hue and chroma and varies only tone; a role table then
picks a tone per role. Contrast is expressed as a tone difference rather than a ratio: 50
between a small element and its background, 40 for large ones. The model guarantees contrast
against a *fixed* surface tone. On a player the surface is the artwork and changes per track,
so the guarantee does not carry: the app must re-derive a scrim over the cover rather than
trust the scheme's surface tone.

**WCAG 2.2.** 4.5:1 for text below large scale, 3:1 for large text (18pt, or 14pt bold) and
3:1 for non-text UI components (1.4.11). Computed values are not rounded, so 4.49:1 fails.
(w3.org/WAI/WCAG22/Understanding/contrast-minimum.html, .../non-text-contrast.html)

**Telegram.** A theme is `base_theme` plus a single `accent_color` integer plus optional
`outbox_accent_color`, message colours and wallpaper; the client derives everything else, and
themes are shareable by slug and deep link. One colour in, a whole theme out, and the theme is
a portable object. (core.telegram.org/api/themes)

Not yet grounded: how Apple Music, Spotify and YouTube Music expose theming. Do not state it
until the pages are read.

### 15.2 Presets, with provenance

Text contrast is measured as primary text on the palette's surface.

| preset | source | text contrast |
| --- | --- | --- |
| Auto (neutral chrome, accent from the cover) | ours | 15.7:1 |
| Radix, grayDark + jadeDark | radix-ui.com/colors, @radix-ui/colors 3.0.0 | 16.3:1 |
| IBM Carbon, gray100 + blue50 | @carbon/colors | 16.5:1 |
| Nord, nord0-3 + nord8 | nordtheme.com | 10.8:1 |
| Catppuccin Mocha | catppuccin.com palette.json | 11.3:1 |
| Solarized Dark | ethanschoonover.com/solarized | 5.6:1 |

Judged: Radix 8.7, Auto 8.6, Carbon 8.1, Catppuccin 7.9, Nord 7.4, Solarized 5.9.
Radix first because its 12 steps define hover, border, low text and solid rather than leaving
them to be invented. Solarized is not shipped as a preset: 5.6:1 body text and 4.7:1 secondary
is below the floor for 11sp Arabic.

### 15.3 Chrome is neutral

No hue in surfaces, dividers, icons or type. The app has no signature colour of its own; a
palette supplies the accent, the cover supplies the wash on the player, the wallpaper supplies
the wash on Home. A palette that tints the chrome is a palette, not a theme.

### 15.4 Accent derivation from one colour

The user picks one colour. From it:

1. Hue is taken as given. Chroma is clamped to 0.30-0.58; anything above reads as a toy at
   large sizes, anything below stops being a colour.
2. Tone: the accent sits at 78-86 for dark schemes, so white or near-white text on it clears
   4.5:1. The container sits 40 tones below the accent, and its content 30 tones above it.
3. The surface stays neutral. Only the accent and its container carry chroma.
4. Contrast gate: the resulting palette must clear 4.5:1 for 12-14sp text, 3:1 for large
   display type, and 3:1 for control outlines and the seek bar. A palette that fails is
   refused with the measured numbers shown, not accepted with a warning.

### 15.5 Covers the accent has to survive

- **Monochrome cover** (grey or black art): the wash is neutral, so the accent is the only
  colour on screen. It must carry at least 4.5:1 against the surface on its own, and the
  player's play control switches from accent fill to a neutral fill with an accent glyph.
- **Pale cover** (this mockup's beige): the wash washes out. The scrim over the cover is
  raised until the title clears 4.5:1, and the accent is taken from the cover's *most
  saturated* cluster, not its dominant one, or it comes out beige.
- **Saturated cover** (a red or blue record sleeve): the wash competes with the accent. The
  wash drops to 40% and the accent is desaturated toward the cover's hue so the two do not
  vibrate against each other.

### 15.6 Where it lives

Settings → المظهر → لوحة الألوان, beside the font chooser: a list of presets with provenance
and a three-swatch preview each, plus a custom entry that opens a hue rail, the derived roles,
a live preview on the real player card, and the four contrast readouts. Screens 20 and 21.

## 16. Icons

Non-negotiable, and the first thing to check in review: **no Unicode glyphs, no emoji and no
text standing in for an icon, anywhere in the app.** No `✓`, no `×`, no `→`, no `•••`, no `♪`,
no emoji in a label, a toast, a snackbar, a button, a chip, an empty state or a dialog. If the
interface needs a mark, it is a vector.

### Source

[Lucide](https://lucide.dev) (ISC licence): a 24×24 grid, 2px nominal stroke, round caps and
joins, no fills. It is chosen because the geometry is honest at small sizes, the licence adds
nothing to the release obligations, and it has a glyph for everything a player needs without
borrowing a second set. Anything the app needs that Lucide does not have is drawn on the same
grid and the same weight, and added to `mockups/icons/`.

The wordmark is not an icon. نغم is set in the app's own type, at the app's own weight; there
is no invented logo mark.

### Sizes and stroke

Stroke is not scaled linearly with the box. A 2px stroke at 16dp fills the counters of an
Arabic-adjacent glyph and clogs; a 1.5px stroke at 30dp disappears on a dim screen.

| Use | Box | Stroke | Notes |
| --- | --- | --- | --- |
| Inline with 11-12sp text | 14dp | 1.5 | never beside a label without 6dp gap |
| List trailing, chips, section actions | 16-18dp | 1.6 | |
| Icon buttons, navigation | 22dp | 1.8 | inside a 40dp target |
| Transport secondary | 20dp | 1.7 | |
| Transport skip | 28-30dp | 1.7 | larger box, slightly lighter stroke |
| Primary play/pause | 26-27dp | 2.3, filled | the only filled glyph in the app |

**Optical alignment.** An icon beside text is aligned to the text's cap height, not to its
line box: with Cairo at 14sp that means the icon sits 1dp above the vertical centre of the line.
In a row, icons align to the row's centre, except the trailing duration, which is a text
baseline and never moves.

### RTL

Mirroring is about meaning, not direction of the artwork.

- **Mirror:** chevrons (all), back and forward arrows, sort arrows, skip-back and skip-forward,
  list indents, breadcrumb separators, any arrow that means "continue" or "go".
- **Never mirror:** play, pause, shuffle, repeat, heart, clock, download, cloud, device,
  search, settings, volume, microphone, cast, ellipsis, grip, plus, check, close, disc, music
  note. These have no direction, and mirroring them looks broken.

Transport order is mirrored in layout (previous on the right, next on the left in RTL) while
the glyphs themselves are mirrored as above, so a skip-forward arrow points the same way the
music moves.

### Rules that go with it

- No icon-only control without a content description; a decorative icon carries none and is
  marked as such.
- One meaning per glyph across the app: `list-music` is the queue everywhere, `text-quote` is
  lyrics everywhere, and neither is reused for something else.
- A glyph never replaces a word where the word is clearer: the settings rows are text with an
  icon, not an icon alone.

## 17. Platform conventions

The rules below come from studying how Apple Music composes a screen, not from copying its
layouts. They are what makes our screens stop reading as stock Material 3 while staying
Material You underneath. Each one is a rule for the build.

### Type

- **One title per screen, leading-aligned, 32-34dp at rest**, collapsing to 20dp on scroll.
  No eyebrow or wordmark above a screen title; the app name lives in the launcher and in
  Settings.
- Section heads: 17/700 for a shelf, 12/600 `on-surface-variant` for a settings group label.
- Tracking is never negative. Arabic is joined script; at display sizes Cairo takes +1% to
  +2% instead of the negative tracking the same design uses in Latin.

### Surface

- **No card for content.** Rows and shelves sit directly on `surface`. Artwork is the only
  filled element in a content area. No outline rings, no drop shadows, no glow on any control.
- **Inset grouped lists** for anything list-shaped: 12dp radius, 16dp page margins, 46-56dp
  rows, 1px `outline-variant` hairlines inset to the text edge (never full-bleed), and the
  group's label outside and above it.
- **Segmented control** replaces chips where the choice is a mode of the same list (Library's
  four cuts). Chips stay for filters that narrow a result.
- Translucency belongs to the player only, where chrome sits over artwork. Lists are opaque.

### Radii and spacing

| Element | Radius |
| --- | --- |
| Album and track artwork | 4-5dp |
| Grouped list container | 12dp |
| Segmented control | 9dp |
| Sheets | 28dp |
| Buttons and switches | full |

Page margins 16dp for lists, 20dp for shelves and titles. Section rhythm 22dp above a head,
12dp below it.

### Controls

- A control's fill is neutral (`surface-container-highest`) unless it is the screen's primary
  action, in which case it is `primary` with no glow and no halo.
- The tab bar is icon plus label: active `on-surface` at full opacity, inactive
  `on-surface-variant`, with no pill indicator.
- Switches mirror in RTL (knob moves to the leading edge when on); they are not left-to-right.

### What this changes in the build

Library and Settings move to inset grouped lists, Library's chips become a segmented control,
Home's continue row loses its card and its glow, and every screen's title becomes one large
leading-aligned line. Renders: `mockups/screens/30-home-after.png`,
`31-library-after.png`, `32-settings-after.png`, next to their `01-`, `02-` and `08-`
counterparts.

## 18. The floating pill navigation

Renders: `../mockups/screens/39-home-editorial.png` (expanded),
`40-home-collapsed.png` (collapsed, scrolled). It replaces the edge-to-edge bar on every
screen that has one.

### 18.1 Geometry

| Property | Value |
| --- | --- |
| Inset from the screen edges | 12dp each side |
| Height | 56dp, radius 28dp (fully rounded) |
| Bottom | 14dp above the gesture inset |
| Fill | `surface-container-high` at 70% over a 26dp blur, saturation 1.6 |
| Edge | 1dp inner hairline, `on-surface` at 10% |
| Shadow | 0 14 32 -18, black at 75% |
| Space reserved in layout | 84dp, so a screen never jumps when the bar changes |

Four destinations, equal width, **icons only**. Inactive: a 24dp glyph in `on-surface-variant`.
Active: the same glyph in `primary` on a 46x32dp indicator capsule at 17% `primary`, centred on
the glyph.

The labels are gone by the owner's call, so the indicator is doing the work the label used to do:
colour alone is not enough at this size, and a shape says "you are here" without a word. Each
destination keeps its name as an accessible name (`aria-label` in the mockups, `contentDescription`
in the app), and the active one is marked as current, so TalkBack still announces "استمع، محدّد"
even though nothing is written on the bar. The indicator is the only colour in the chrome.

Above the bar, a 124dp gradient from transparent to `surface` sits behind it, so content
passing under the pill fades instead of colliding with it.

The 84dp is what a screen reserves for the bar. A scrolling list also gets bottom padding
equal to the whole floating stack, the mini capsule, the gap and the bar, 152dp at the
default density, so its last row always ends above the stack instead of being sliced by it.
The 124dp scrim is what fades the rows that pass under; it never stands in for the padding.

### 18.2 The two states

**Expanded, at rest.** Four icons, the active one on its indicator capsule, the mini player
floating above the bar as its own capsule.

**Collapsed, on scroll.** The bar becomes three elements: the active destination's glyph, the
player capsule, and البحث's glyph. Height 60dp, the capsule 46dp tall at radius 23 with 36dp
artwork at 6dp, the title at 12.5/600 on one line, the artist at 10.5 in
`on-surface-variant`, and a 36dp play control in `primary` at the capsule's trailing edge.

In the collapsed state the mini player is **not** shown: the capsule is the player. That is
what makes it read as one floating element rather than a stack.

**Why the collapsed bar carries the active destination, not Home.** Recorded here so it does
not get "fixed" later: the collapsed bar shows where you are and where you can search, not
where you start. Standing on Settings it reads الإعدادات and البحث. A bar that says Home
while you stand on Settings strands you, and the glyph you would tap to get back is the one
you are already on. A screen that is not one of the four destinations, an album, an artist, a
playlist or a folder, keeps the destination that led to it, so a playlist opened from
المكتبة shows المكتبة.

### 18.3 Thresholds

| Change | Trigger |
| --- | --- |
| Collapse | cumulative downward scroll of 24dp with velocity above 0.25dp/ms, or any single fling above 0.6dp/ms |
| Expand | cumulative upward scroll of 12dp, or the list reaching its top, or 600ms at rest at the bottom |
| Never | when the content is shorter than the viewport, or when nothing is playing |

Animation: 240ms spring (damping 0.86, stiffness 320) for the geometry. With no labels to
cross-fade, the indicator is the only thing that changes appearance: it scales from 0.9 to 1 and
fades in over 140ms, starting 40ms after the geometry begins, so the bar moves first and the
indicator follows.

### 18.4 Edge cases

- **Long title.** One line, ellipsis at the trailing edge; the artist truncates the same way.
  The capsule never grows taller and the play control never moves.
- **Nothing playing.** No capsule, so no collapsed state: the bar stays expanded. A collapsed
  bar with a hole where the player should be is worse than a bar that does not collapse.
- **Queue open.** The bar hides entirely while the queue sheet is up. The sheet is full-height
  with its own close; two navigation surfaces at once is one too many.
- **RTL.** Destination at the right, capsule in the middle, البحث at the left. Inside the
  capsule the artwork sits at the leading (right) edge and the play control at the trailing
  (left) edge.
- **Short screen (under 600dp of height).** Pill 52dp tall, inset 8dp, bottom 10dp, capsule
  42dp, label 12. The collapse threshold rises to 32dp so a short list does not flicker.
- **TalkBack.** The capsule is a single node: "مزيكا وخوف، لِخفة، إيقاف مؤقت". The two glyphs
  keep their own labels. Every destination carries its name as an accessible name and the active
  one is marked current, which is what replaces the visible labels: an icon-only bar without them
  is an unlabelled bar.

## 19. Translucency

Renders: `../mockups/screens/nav-translucency.png` (one scrolled screen on and off, side by
side), with `40-home-collapsed.png` (on) and `40-home-collapsed-solid.png` (off) as the full
frames. Settings cannot show this: its list is shorter than the screen, so nothing passes
under the bar and the two states look identical. A translucency comparison has to be rendered
over content that actually scrolls under the surface, or it proves nothing.

### 19.1 The setting

Settings → المظهر → **الشفافية**, a switch, on by default. **Not in this build:** the shipped
Settings screen has no such row and the chrome is solid, because there is no backdrop blur yet for
the switch to control (see `ui/components/Frost.kt`). The row ships with the blur.

| Surface | On | Off |
| --- | --- | --- |
| Pill navigation | `surface-container-high` at 70% + 26dp blur | `surface-container-high` solid, 1dp `outline-variant` |
| Mini player | `surface-container-high` at 78% + 22dp blur | solid, same edge |
| Sheets | `surface-container-high` at 82% + 30dp blur | solid |
| Scrim behind the pill | gradient to `surface` | removed: an opaque bar needs no scrim |

### 19.2 What stays translucent when it is off

Three things, because none of them is a surface:

1. **The artwork wash and its scrim in Now Playing.** That is the cover's own colour and the
   legibility device over it. Making it opaque would delete the screen.
2. **The status-bar scrim** when content scrolls beneath it, for the same reason.
3. **The editorial card's gradient over its artwork**, which is what makes white type legible
   on a pale cover.

Everything that is chrome, or that sits between the user and a surface, goes solid.

### 19.3 The system settings

- **Reduce motion is real on Android** ("Remove animations", the animator duration scale at 0)
  and is honoured regardless of any app setting: it stops the equaliser, the waveform, the
  sheet springs and the nav morph, which becomes a cut. Compose respects it for its own
  animations; our Canvas animations check `ValueAnimator.areAnimatorsEnabled()`.
- **Reduce transparency does not exist on Android at any API level.** iOS has it; AOSP does
  not, and there is no public API to read. So the app's own switch is the only control, and
  saying otherwise would be inventing a system setting. What Android does expose is honoured
  instead: from API 34, when the system reports above-standard contrast, surfaces are forced
  solid and every floating element gains a 1dp `outline` regardless of the toggle.
- Text over a translucent surface must clear 4.5:1 against the brightest blurred backdrop, not
  against the average. The 70% fill and the saturation are chosen for that, and a screenshot
  test at the palest cover in the set checks it.

## Launcher icon (temporary)

The icon in `app/src/main/res` is temporary: the نغم wordmark in orange on the app's own
near-black ground, artwork at `assets/icon/icon-source.jpg`. It is a real adaptive icon, not one
bitmap scaled up.

- `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml` compose three layers: the
  background (the ground with its swirls, wordmark painted out), the foreground (the wordmark
  alone on transparency) and a monochrome layer (the same silhouette in white, for Android 13
  themed icons).
- Every layer is rendered at five densities from a 108dp canvas, so each launcher scales from its
  own asset rather than upscaling one bitmap.
- The wordmark takes 56dp of that 108dp canvas, inside the 66dp safe zone, so no launcher mask
  clips it. Checked against the safe-zone circle before committing.
- Legacy square and round icons at 48/72/96/144/192, plus a 512px Play Store icon.

Rebuild after replacing the artwork: `python3 scripts/build_icon.py`. It writes the layers, the
two XMLs, the background colour in `values/ic_launcher_background.xml`, and a preview at
`/tmp/icon-preview.png`. When the real icon lands, replace `assets/icon/icon-source.jpg` and run
the script; nothing else changes.
