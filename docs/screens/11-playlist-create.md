# Create playlist (sheet)

A modal sheet over Library that asks for one thing: a name.

Render: `../../mockups/screens/11-playlist-create.png`, `11-playlist-create-b.png`.
Source: `../../mockups/source/screens/11-playlist-create.html`.

## Layout

| Region | Height | Content |
| --- | --- | --- |
| Grabber | 14dp | 32×4 pill, `outline-variant` |
| Header | 34dp | title "قائمة جديدة" at 18/700, close X at the trailing edge |
| Field label | 18dp | "الاسم" at 11/600 in `on-surface-variant` |
| Text field | 56dp | outlined, 4dp radius, the name, the caret at the leading edge |
| Hint | 24dp | "تقدر تغيّر الاسم في أي وقت" at 11 in `on-surface-variant` |
| Actions | 56dp | text button إلغاء, then filled إنشاء at the trailing edge |
| Sheet | 266dp | `surface-container-low` at 86% with a 34dp blur, 28dp top radius |

## Rules

- The field is focused on open and the keyboard is up; the sheet sits above it.
- إنشاء is disabled until the name has a non-space character, then enabled without a second tap
  moving the caret.
- A duplicate name is allowed: playlists are identified by id, not by name.
- Enter commits, Escape closes, the scrim closes without saving.

## States

Empty (button disabled), typing (button enabled), duplicate name (allowed, no warning),
and error, which cannot happen here because there is no I/O until commit.

## RTL

The caret starts at the right, the label sits above the field's right edge, إلغاء is the
leading action and إنشاء the trailing one, which in RTL puts إنشاء on the left.
