# Add to playlist (sheet)

The sheet that puts the current track into one of the user's playlists, or into a new one.

Render: `../../mockups/screens/14-sheet-add-to-playlist.png`, `14-sheet-add-to-playlist-b.png`.
Source: `../../mockups/source/screens/14-sheet-add-to-playlist.html`.

## Layout

| Region | Height | Content |
| --- | --- | --- |
| Grabber | 14dp | 32×4 pill |
| Track header | 62dp | artwork 40dp, title 14/600, "لِخفة · مريم صالح" at 11.5, close X at the trailing edge |
| Playlist rows | 52dp each | list glyph tile, name, count as the second line, check when the track is already in it |
| New playlist row | 52dp | plus glyph in `primary`, "قائمة جديدة" at 14/600 in `primary` |
| Sheet | 340dp | same translucency as the create sheet |

## Rules

- Tapping a row adds immediately and closes the sheet; there is no confirm step, because the
  check mark in the row is the confirmation and it is already there on reopen.
- A row that already contains the track shows a check and tapping it removes the track, with a
  snackbar "أُزيلت من «اسم القائمة»" and an undo.
- قائمة جديدة opens the create sheet on top, and on save the track is added to the new
  playlist without another tap.

## States

No playlists yet (the list is replaced by one row, "أنشئ قائمتك الأولى"), many playlists (the
list scrolls inside the sheet, the new-playlist row stays pinned at the bottom), and the
already-added state described above.

## RTL

Checks sit at the trailing edge, which is the left in RTL. The sheet scrolls from the right.
