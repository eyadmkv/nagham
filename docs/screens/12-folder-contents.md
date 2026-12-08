# Folder contents

One folder from the Folders screen: the tracks directly inside it, playable as they are.

Render: `../../mockups/screens/12-folder-contents.png`, `12-folder-contents-b.png`.
Source: `../../mockups/source/screens/12-folder-contents.html`.

## Layout

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Top row | 52dp | overflow, back chevron |
| Breadcrumb | 26dp | "التخزين الداخلي / الموسيقى / Download" at 11.5, `on-surface-variant`, separators at 60% |
| Folder head | 56dp | name at 22/700, then "١٢٨ أغنية · ١٫٢ جيجابايت" at 12 |
| Play-all row | 48dp | filled circular play, then "تشغيل الكل" at 13/600 |
| Track list | 56dp rows | artwork 48dp, title, artist, duration |
| Mini player | 56dp | floating |
| Gesture bar | 22dp | no navigation bar |

## Rules

- The breadcrumb is the path, not a title: each segment is tappable and goes up one level.
- Subfolders are listed above the tracks when the folder has any, as rows with a folder glyph
  and their own count, and they come before the first track.
- تشغيل الكل plays this folder only, not its subfolders. A folder play is a queue like any
  other and shows in the queue sheet.

## States

Empty folder (one line, "لا توجد أغانٍ في هذا المجلد", plus a rescan action), unreadable
folder (permission lost: the row explains and offers the folder picker), and a folder whose
files are all non-audio (same empty state, but the line says what was skipped).

## RTL

The breadcrumb reads right to left, deepest segment last on the left; the leading chevron
points right. Durations use Arabic-Indic digits and stay LTR inside their own run.
