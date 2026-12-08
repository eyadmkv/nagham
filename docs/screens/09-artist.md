# Artist

One performer, their releases and their tracks. Reached from the الفنانون chip in Library or
from any track row's artist name.

Render: `../../mockups/screens/09-artist.png` (warm), `09-artist-b.png` (cool).
Source: `../../mockups/source/screens/09-artist.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Top row | 52dp | overflow at the trailing edge, back chevron at the leading edge |
| Portrait | 132dp circle | the artist image, centred, with a 1dp ring at 10% white |
| Identity | ~74dp | name at 22/700 centred, facts at 12 in `on-surface-variant` ("٣ ألبومات · ١٧ أغنية · ٥٩ دقيقة") |
| Actions | 48dp | filled تشغيل pill with the play glyph, shuffle icon button, overflow-free |
| Album shelf | ~186dp | head "الألبومات" with "الكل" at the trailing edge, then 100dp square covers with title and year |
| Track head | 24dp | "أغانٍ" and the count |
| Track list | 52dp rows | artwork-less rows: title, play count as the second line, duration |
| Mini player | 56dp | floating |
| Gesture bar | 22dp | no navigation bar: pushed from Library |

## Components and M3 roles

- **Portrait.** Circle, not a rounded square: an artist is a person, and the shape difference
  is what stops the screen reading like an album. Falls back to the first letter of the name
  in `primary` on `primary-container` when there is no image.
- **Facts line.** Counts are computed, never written: albums, tracks, total duration, with
  Arabic-Indic digits and Arabic plural forms (٣ ألبومات، ١٧ أغنية).
- **Filled تشغيل.** Plays the artist's tracks in their own order, starting at the first. The
  shuffle button next to it is a plain icon button; there is no third action.
- **Album card.** 100dp cover at 6dp radius, title 12.5/600, year 10.5 in
  `on-surface-variant`. The whole card is the target, not the cover alone.
- **Track row.** Title 15/600, second line "٤ مرات" style play count at 12 in
  `on-surface-variant`, duration 12 tabular at the trailing edge, divider inset to 16dp
  because there is no artwork.

## States

- **No image.** Letter avatar, same size, `primary-container` fill.
- **One album.** The album shelf disappears and the tracks start directly under the actions;
  a shelf of one is noise.
- **Empty.** Cannot happen: an artist exists only because a track names them.
- **Unknown artist.** Rows grouped under "فنان غير معروف" with no portrait and no actions
  beyond تشغيل.

## RTL and numerals

The portrait, the facts line and the actions are centred, so RTL changes nothing above the
shelf. The shelf scrolls from the right. Durations and counts use Arabic-Indic digits and stay
LTR inside their own run so a duration never reads backwards.

## Acceptance

- Every count matches the library, including after a rescan.
- The portrait transitions into Now Playing's artwork as a shared element when the played
  track is from the album it was tapped on.
- Tapping a track starts the artist's queue at that track, not at the top.
