# Playlist detail

One playlist the user made, its tracks, and the actions that change it.

Render: `../../mockups/screens/10-playlist.png` (warm), `10-playlist-b.png` (cool).
Source: `../../mockups/source/screens/10-playlist.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Top row | 52dp | back chevron, overflow with rename, export m3u, delete |
| Cover | 168dp | a 2×2 mosaic of the first four covers, 6dp radius; a single cover if the playlist has one album |
| Identity | ~78dp | name at 22/700, facts at 12: count, total duration, "آخر تعديل اليوم" |
| Actions | 48dp | filled تشغيل, add-tracks icon button, shuffle icon button |
| Track list | 52dp rows | grip, artwork 36dp, title, artist, duration |
| Fade | 40dp | to `surface` above the mini player |
| Mini player | 56dp | floating |
| Gesture bar | 22dp | no navigation bar |

## Components and M3 roles

- **Cover mosaic.** Four 84dp tiles with no gap, 6dp radius on the outer corners only. With
  fewer than four tracks it repeats covers rather than showing an empty quarter.
- **Grip.** 15dp, `on-surface-variant` at 60%, only in edit mode; the list is not draggable
  until "تعديل" is tapped in the row that replaces the actions.
- **Row.** 52dp with a 36dp thumbnail, because a playlist is a mixed list and the cover is how
  a track is recognised. Title 13.5/600, artist 11, duration 11.5 tabular.
- **Now playing row.** `primary` at 10% as a fill, title in `primary`, equaliser in place of
  the duration.

## States

- **Empty.** Cover is a dashed 168dp square with a plus, the actions collapse to one filled
  "أضف أغاني", and the list area holds one line of guidance.
- **Editing.** Grips appear, rows lift on drag, a delete button appears at the trailing edge of
  each row, and a "تم" action replaces "تعديل".
- **Missing tracks.** A track whose file has gone stays in the list, greyed, with "الملف غير
  موجود" in place of the artist, and is skipped on playback. It is never silently removed.
- **Long names.** Two lines maximum in the header, then ellipsis; the row title is one line.

## RTL and numerals

The grip sits at the trailing edge in both directions. The mosaic fills from the right. The
facts line reads "١٢ أغنية · ٤٦ دقيقة" with Arabic-Indic digits.

## Acceptance

- Reordering persists across restarts and survives a rescan that finds no changes.
- Rename validates against an empty name and against a duplicate name in the same library.
- Export writes an m3u8 whose order matches the list, and reports how many tracks were written.
