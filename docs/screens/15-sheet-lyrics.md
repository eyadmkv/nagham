# Lyrics (sheet)

Lyrics for the playing track, or an honest statement that there are none.

Render: `../../mockups/screens/15-sheet-lyrics.png`, `15-sheet-lyrics-b.png`.
Source: `../../mockups/source/screens/15-sheet-lyrics.html`.

## Layout

| Region | Height | Content |
| --- | --- | --- |
| Player behind | full | the artwork and the top row stay visible above the sheet, dimmed |
| Grabber | 14dp | 32×4 pill |
| Header | 40dp | "الكلمات" at 18/700, close X at the trailing edge |
| Body | flexible | lyric lines at 17/1.55 centred, the active line in `primary` |
| Empty state | centred | quote glyph in `on-surface-variant`, "لا توجد كلمات لهذه الأغنية" at 15/600, one line of why, then the hint |
| Sheet | 560dp | 28dp top radius, blurred container |

## Rules

- Lyrics come from an embedded tag first, then a `.lrc` file beside the audio file. Nothing is
  fetched: v1 is a local player, and a sheet that silently phones home for lyrics would break
  the promise on the first-run screen.
- When a `.lrc` exists, lines highlight on their timestamps and the sheet scrolls to keep the
  active line a third from the top.
- The empty state names the two ways lyrics can appear, so the user is not left guessing.

## States

Synced (highlighted line, auto-scroll), unsynced (plain block, no highlight), empty (as
above), and loading (only while an embedded tag is being read, under 100ms, no spinner).

## RTL

Arabic lyrics are RTL; Latin lyrics inside an Arabic UI stay LTR per line, aligned to the
centre, so a mixed sheet does not zigzag. Timestamps, when shown, are tabular and LTR.
