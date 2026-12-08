# Library — المكتبة

Everything the scan found, cut four ways. Where Home is "play something now", Library is
"find it".

Render: `../../mockups/screens/02-library.png` (warm), `02-library-b.png` (cool).
Source: `../../mockups/source/screens/02-library.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent, light content |
| Medium top app bar | 104dp | title المكتبة (28/700); sort icon button and overflow icon button at the trailing edge |
| Filter chips | 32dp + 8dp | الأغاني (selected), الألبومات, الفنانون, المجلدات, scrollable horizontally |
| Recently-added shelf | 178dp | head أُضيف حديثًا + الكل, then 100dp album cards |
| List head | 28dp | كل الأغاني + count ٢٤٧ |
| Track list | 60dp rows | scrolls under the mini player |
| Mini player | 56dp | floating card |
| Floating pill nav | 84dp reserved | المكتبة active |

## Components and M3 roles

- **Top app bar (medium).** Title collapses to 22 on scroll; the bar frosts once content is
  beneath it. Two 40dp icon buttons: sort (`arrow-up-down`) and overflow.
- **Chips.** 32dp, 8dp radius, 1px `outline-variant`, label 13/500 in `on-surface-variant`.
  Selected chip: `secondary-container` fill, no border, `on-secondary-container` at 600. The
  chip row scrolls horizontally and never wraps; the selected chip is scrolled into view.
- **Album card.** 100dp artwork at 6dp radius, title 13/600, artist 11.
- **Track row.** As Home, plus the playing row: artwork stays, an `eq` equaliser glyph in
  `primary` sits over a 40% `surface` scrim on the artwork, the title becomes `primary`, and
  the trailing time stays `on-surface-variant`.
- **Mini player.** Identical to Home's, at 14dp radius.

## The four modes

The chip selects the mode; the content below the chips is replaced, and the scroll position
resets to the top for each mode (each mode keeps its own saved position per session).

1. **الأغاني (default, in the mockup).** Recently-added shelf, then every track: 48dp art,
   title, artist, duration. Sorted by the chosen order (title, artist, album, recently
   added, duration). Sort is a bottom sheet with radio rows.
2. **الألبومات.** 3-up grid, 100dp art, 12dp gutters, 16dp page margins, alphabetical, with
   a fast-scroll thumb showing Arabic letters.
3. **الفنانون.** 56dp circular artist image (or the initial in a `surface-container-high`
   circle), name 15/600, "١٢ ألبومًا · ١٤٧ أغنية" 12 in `on-surface-variant`, chevron.
4. **المجلدات.** Folder rows: 40dp `surface-container-high` tile at 12dp radius with a folder
   glyph, folder name, "١٢٨ أغنية", chevron pointing left in RTL. Tapping opens the folder's
   track list, which is the same list component as mode 1 with the folder as its head.

## States

1. **Default.** The mockup: songs mode, playing track first with the equaliser, ٢٤٧ total.
2. **Empty library.** No chips, no shelf: the centred empty state from Home, one button
   ("إعادة المسح").
3. **Empty mode.** A mode with no results (e.g. no artists because no tags) shows a centred
   16/600 line "لا يوجد فنانون" plus 13/400 "لا تحتوي ملفاتك على بيانات فنانين." and no
   button: the fix is in the files, not in the app.
4. **No permission.** Empty state with "منح الصلاحية".
5. **Long titles.** Track titles truncate at one line; artist lines truncate; a very long
   artist name in the artist mode wraps to two lines and the row grows to 72dp (the only
   row that grows).
6. **Missing artwork.** Note glyph placeholder, same footprint, no shift.
7. **Playing.** The playing row's equaliser animates (4 bars, 900ms loop, staggered) and the
   title is `primary`; only one row is ever marked.
8. **Scanning.** The count next to كل الأغاني is replaced by "…" and a 2dp indeterminate line
   sits under the list head; existing rows stay usable.

## Interactions

- Tap a chip: swaps the mode with a 120ms cross-fade; the chip's selection animates 150ms.
- Tap a track: plays and opens Now Playing.
- Long-press a track: selection sheet.
- Tap an album card: shared-axis to Album.
- Tap a folder: pushes the folder's track list (shared-axis X, 300ms); back chevron returns.
- Tap the sort icon: bottom sheet with the five orders, current one checked.
- Scroll: the title collapses, the bar frosts, rows pass under the mini player; momentum and
  rubber-banding at both ends.
- Long-press then drag on a track: nothing in v1 (no reordering inside the library itself).

## RTL and numerals

- Chips run right to left; the first chip is the rightmost. The chip row's scroll origin is
  the right edge.
- The grid fills right to left, three per row.
- Chevrons in list rows point left (the direction of "into" in RTL); the back chevron in the
  top bar points right.
- Counts are Arabic-Indic; the track count badge uses tabular figures so it does not jitter
  while scanning.

## Motion

- Mode switch: cross-fade 120ms, no slide.
- Chip select: colour and border 150ms.
- Title collapse and bar frost per `DESIGN.md` 9.5.
- Playing-row equaliser: bars animate only while audio plays.

## Strings

See `COPY.md` → Library.

## Acceptance

- Matches `02-library.png` within 2dp.
- All four modes exist and each has an empty state.
- The playing row is identifiable without colour alone (equaliser + weight), for
  colour-blind users.
- Truncation never pushes the duration out of the row.

## Revision: conventions pass

`../../mockups/screens/31-library-after.png` (after) against `02-library.png` (before).

- The four filter chips become a segmented control: one 9dp container, the selected segment
  raised to `surface-container-highest`. The choice is a mode of the same list, so it reads as
  a switch, not as a filter.
- The title is one line at 34/700 with both actions on the same row.
- The track list becomes an inset grouped list at 12dp radius with 56dp rows and hairlines
  inset to the text edge, so the list ends above the mini player instead of running under it.
- The ٢٤٧ count sits immediately beside كل الأغاني at 13/600 rather than alone at the far edge.
  A number at the opposite end of a head row reads as an orphan, not as a count.
- Artwork radius drops from 6dp to 4-5dp throughout.
