# Home — استمع

The screen the app opens on. It answers one question: what do I play right now?

Render: `../../mockups/screens/01-home.png` (warm), `01-home-b.png` (cool).
Source: `../../mockups/source/screens/01-home.html`.

## What is on it, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | system icons, light content, transparent over `surface` |
| Medium top app bar | 104dp, bottom-aligned | wordmark نغم (13/700, `primary`, 0.08em tracking) above the title استمع (28/700, `on-surface`); one overflow icon button at the trailing edge |
| Library summary | 18dp | 12/400 `on-surface-variant`: `٢٤٧ أغنية · ١٨ ألبومًا · ٢٫٤ جيجابايت`, inset 28dp so it aligns under the title |
| Continue card | 108dp | `surface-container-high`, 12dp radius, 12dp padding, 16dp page margin |
| Shelf 1 | 178dp | head row (شُغِّل مؤخرًا + الكل), then a horizontal strip of 116dp album cards |
| Shelf 2 head | 28dp | الأكثر استماعًا + هذا الشهر |
| Compact list | 2 rows × 60dp | most played tracks with 48dp art, title, artist, duration |
| Flexible space | fills | keeps the mini player above the navigation bar |
| Mini player | 56dp + 8dp margins | floating card, 14dp radius |
| Floating pill nav | 84dp reserved | four destinations, استمع active and labelled; content scrolls under it (DESIGN 18) |

## Components and their M3 roles

- **Top app bar (medium).** No container fill: the bar is transparent over `surface`. On
  scroll it frosts (see `DESIGN.md` 9.5) and the title collapses 28 → 22.
- **Wordmark.** `primary`, 13/700, 0.08em tracking. It is the only place the app name is
  set as a mark; no logo glyph, no container.
- **Continue card.** A filled card: `surface-container-high`, 12dp. Its label is 11/700 in
  `primary` ("تابع من حيث توقفت"), the track name 16/700 `on-surface`, the metadata line 12
  `on-surface-variant` (artist · elapsed `من` duration). The play button is a 48dp circle in
  `primary-container` with an `on-primary-container` glyph, sitting at the trailing edge.
- **Album card.** Artwork 116dp at 6dp radius, title 13/600, artist 11 in
  `on-surface-variant`. No card background, no shadow: the artwork is the object.
- **Track row.** 60dp, 48dp artwork at 6dp radius, title 15/600, artist 12, trailing
  duration 12 tabular in `on-surface-variant`, 1dp `outline-variant` divider inset to start
  past the artwork (76dp) and end at 16dp.
- **Mini player.** `surface-container-high` at 14dp radius with 8dp side margins; 40dp
  artwork at 6dp; title 13/600, artist 11 in `on-surface-variant`; play/pause glyph in
  `primary`, next glyph in `on-surface`; a 2dp `primary` progress line along the top edge of
  the card, its filled part growing from the right.
- **Navigation bar.** `surface-container`, 76dp, active item's 58×30 pill in
  `secondary-container`.

## States

1. **Default (populated library, something paused mid-track).** The mockup. Continue card
   shows the last track with elapsed `٢:٠٤` and duration `٥:٢٦`, play glyph shown because
   playback is paused; if playing, the mini player shows pause and the card's button also
   switches to pause.
2. **Nothing played yet.** No continue card. In its place, a single-line prompt in
   `on-surface-variant` at 14: "ابدأ بأي أغنية وستجدها هنا" ("start with any track and it
   will be here"). Shelves fall back to recently added.
3. **Library empty.** No shelves, no list. Centred empty state: 24dp music-note glyph in
   `on-surface-variant`, title "المكتبة فارغة" 16/600, body "لم يعثر نغم على أي ملفات صوتية
   على هذا الجهاز." 13/400, and one filled button "إعادة المسح". No mini player, no
   continue card.
4. **No permission.** Same empty state with the permission copy and a single filled button
   "منح الصلاحية" that opens the system dialog, plus a text button "المجلدات المسموحة" when
   the OS supports a partial grant.
5. **Long titles.** Track and album titles truncate on one line with `…`. The continue
   card's title truncates before the play button, never under it. A 60-character Arabic
   title is the fixture.
6. **Missing artwork.** A `surface-container-highest` square at the same size and radius
   with a 22dp note glyph at 60% in `on-surface-variant`. Layout does not shift.
7. **Playing.** The continue card's button becomes pause; the mini player's play/pause
   flips; the progress line advances. Nothing else changes colour.
8. **Scanning in progress.** The summary line is replaced by "جارٍ المسح…" with the same
   type; a 2dp indeterminate `primary` line sits under the summary. The rest of the screen
   keeps working.

## Interactions

- Tap the continue card or its button: resumes the last track from its saved position.
- Tap an album card: shared-axis transition to the Album screen.
- Tap a track row: plays it and opens Now Playing after the container transform from the
  mini player. Ripple is bounded to the row.
- Long-press a track row: selection sheet (play next, add to queue, add to playlist, go to
  album, go to artist).
- Drag the shelf horizontally: scrolls with momentum, rubber-banding at the ends.
- Drag the mini player up: expands to Now Playing, interruptible (see `DESIGN.md` 9.3).
- Tap the mini player's artwork or text: opens Now Playing with the transform; tap
  play/pause and next act in place.
- Pull down at the top: rubber-band overscroll only; Home does not refresh anything (there is
  no network).
- Tap نغم: nothing. It is a mark, not a button.

## RTL and numerals

- Layout direction is RTL: the wordmark and title are right-aligned, the overflow button sits
  at the left edge, shelves scroll from right to left, and the continue card's play button is
  on the left.
- The metadata line is a three-part flex row (elapsed, `من`, duration) so the numbers never
  reorder; each time is tabular and Arabic-Indic.
- The mini player's progress line fills from the right.
- The library summary uses `·` separators with Arabic-Indic digits and the Arabic decimal
  separator (٢٫٤).

## Motion

- Title collapse and bar frost on scroll, as in `DESIGN.md` 9.5.
- Shelf cards: no entrance animation on load; the first frame is the content.
- Continue card: fades in 120ms on first composition only.
- Container transform to Now Playing from the mini player; shared-axis to Album.

## Strings

See `COPY.md` → Home. Every string is in `strings.xml`; none is hardcoded.

## Acceptance

- Matches `01-home.png` within 2dp at 360×780dp.
- No colour outside the M3 role list; re-rendering with the cool scheme re-themes every
  element.
- The three states (empty, no permission, nothing played) each offer exactly one next action.
- Long Arabic, long Latin and mixed titles truncate without moving anything else.

## Revision: conventions pass

`../../mockups/screens/30-home-after.png` (after) against `01-home.png` (before).

- The continue row loses its card, its inset ring and the glow on the play button: artwork,
  two lines of text and a neutral 46dp circular play on the bare surface.
- The wordmark leaves the app bar. One title, استمع, at 34/700, leading-aligned.
- The shelf is 3 cards at 96dp with 12dp gutters, no clipped fourth card.
- الأكثر استماعًا becomes an inset grouped list, 56dp rows, hairlines inset to the text edge.

## Three devices, rated

Renders: `../../mockups/screens/30-home-after.png` (A), `35-home-cover.png` (B),
`36-home-list.png` (C).

| Device | What it is | Rating | Why |
| --- | --- | --- | --- |
| A · three blocks | continue row, album shelf, grouped list | 7 | Safe and complete, but three equal-weight blocks with nothing to look at first, and the neutral play control reads disabled beside an amber one. |
| B · one hero | one 320dp cover for the current album, continue row under it, nothing else | 7.5 | The strongest single image, and the only one that makes the current album the subject. It only works when the cover is good: Arabic sleeves are often pale and calligraphic, and a pale cover plus the void below it is the weakest state. |
| C · list first | continue row, then a grouped list of recent tracks at 68dp rows, no shelf | 8.5 | Fewest decisions before audio starts, the largest type, and the only structure that survives a bad cover. Album browsing moves one tap away into Library, which already has the shelf. |

Recommendation: C. It is the only one whose worst case is still a good screen.

## The chosen shape, and the editorial card

Device C wins, with one editorial card on top and the recents list under it, no album shelf.
Renders: `../../mockups/screens/39-home-editorial.png` (nav expanded),
`40-home-collapsed.png` (scrolled).

Top to bottom: title استمع at 34/700 with the library count under it, the editorial card, then
شُغِّل مؤخرًا as a grouped list at 68dp rows with a play glyph per row, then the floating pill
navigation. The continue row is gone: the recents list carries the resume, and its first row
is the thing that was playing.

### The editorial card

One card, 200dp tall, 16dp page margins, 14dp radius. Artwork fills it; a gradient runs from
10% black at the top to 88% at the bottom; the label sits in a small dark chip at the top
leading corner; the title is 23/700 white, the subtitle 12.5 at 76% white; a 44dp translucent
play control sits at the bottom trailing corner. Type sits over the artwork, and the gradient
is what makes it legal.

**What it is when there is no recommendation engine.** The most recently added album in the
local library, with its own artwork, its own name, its artist and its track count. Label
أُضيف حديثًا. It needs no engine, no network and no inference: it is a fact about the files.
When the library has no album art, the card is not drawn at all; a card built on a placeholder
is worse than no card.

**What it becomes once YouTube Music is connected.** The first rule that matches, checked once
per session, in this order:

1. A new release from an artist in the local library, within 30 days: label جديد من, the
   artist's name in the subtitle.
2. A mix built from the last 30 days of plays: label مصنوع لك.
3. Otherwise the recently-added album, as above.

Never an invented recommendation. If none of the three matches, the card falls back to (3),
and if the library is empty the card is absent and the screen starts at the list.

## Revision: at rest

- The recents list carries bottom padding equal to the floating stack, 152dp, so the last row
  ends above the mini player and the pill instead of being cut mid-row. The 124dp scrim fades
  the rows that pass under the stack; the padding is what stops a row from being sliced.
- The editorial card is 150dp tall, so the four-row recents list and the stack fit one 780dp
  screen with no half row at the bottom.
