# Folders — المجلدات

The screen that proves the app is local. It shows what the scan actually found on the
device, and it is the only place the user can ask for a rescan.

Render: `../../mockups/screens/06-folders.png` (warm), `06-folders-b.png` (cool).
Source: `../../mockups/source/screens/06-folders.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Medium top app bar | 104dp | title المجلدات 28/700; scan-settings icon and overflow at the trailing edge |
| Breadcrumb | 28dp | "التخزين الداخلي / الموسيقى", current segment in `on-surface`, ancestors in `on-surface-variant`, 12/500, inset 16dp |
| Folder list | 60dp rows | 40dp icon tile, folder name, track count, chevron |
| Rescan row | 60dp | 36dp tile in `secondary-container`, "إعادة مسح المكتبة" 14/600, "آخر مسح ١١:٠٤ مساءً · ٢٫٤ جيجابايت" 11 in `on-surface-variant` |
| Flexible space | fills | |
| Mini player | 56dp | floating |
| Floating pill nav | 84dp reserved | المكتبة active (Folders lives inside the Library destination) |

## Components and M3 roles

- **Breadcrumb.** Text only, no chips: the path is information, not a control surface. The
  last segment is the current folder; earlier segments are tappable and drop their colour to
  `on-surface-variant`.
- **Folder row.** 60dp. The 40dp tile is `surface-container-high` at 12dp radius with a
  22dp `folder-open` glyph in `on-surface-variant`; the **first** row's tile is
  `primary-container` with an `on-primary-container` glyph to mark the folder that holds most
  of the library (a hint, not a state). Name 15/600 (Latin folder names stay LTR and are
  isolated), count 12 in `on-surface-variant`, trailing chevron pointing left.
- **Rescan row.** A filled card: `surface-container-high` at 12dp radius, 10dp vertical
  padding, 36dp `secondary-container` tile at 10dp radius with an `arrow-up-down` glyph. The
  action text is 14/600 `on-surface`; the "last scan" line is 11 `on-surface-variant`.
- **Mini player.** As everywhere else.

## States

1. **Default (the mockup).** Root → الموسيقى, seven folders, last scan 11:04 pm.
2. **Scanning.** The rescan row's tile glyph rotates continuously (900ms linear loop), the
   label becomes "جارٍ المسح…", the second line counts up ("١٢٠ من ٢٤٧"), and a 2dp
   indeterminate `primary` line runs under the row. Folder rows stay tappable.
3. **Scan finished.** The row flashes its result for 3 seconds: "تم المسح · ٢٤٧ أغنية" in
   `primary` at 14/600, then returns to the last-scan line with the new time.
4. **Nothing found.** The list is empty and one line replaces it: "لا توجد مجلدات تحتوي على
   ملفات صوتية." with a text button "إعادة المسح".
5. **No permission.** Empty state from Home with "منح الصلاحية"; the rescan row is hidden
   because there is nothing to scan.
6. **Deep folder.** Breadcrumb grows to "التخزين الداخلي / Music / Albums / 2017" and scrolls
   horizontally if it exceeds the width; the list shows subfolders, then tracks.
7. **Folder with tracks (leaf).** Rows become track rows (48dp art, title, artist, duration)
   under the same breadcrumb; the folder count line moves into the breadcrumb row.
8. **Empty folder.** A folder row is shown with "لا توجد ملفات" in `on-surface-variant` and
   the row is not tappable.
9. **Storage unmounted.** The list collapses to one row "التخزين غير متاح" with a text
   button to the system storage settings; playlists keep their tracks marked unavailable.
10. **Long folder names.** One line with ellipsis; the count never truncates.

## Interactions

- Tap a folder: pushes into it (shared-axis X, 300ms). Back chevron returns; the system back
  gesture does the same.
- Tap a breadcrumb segment: jumps back to that level, no animation beyond the same shared
  axis.
- Tap the rescan row: starts a rescan; a soft haptic fires once.
- Pull down on the list past 72dp: also triggers a rescan, with the row's glyph rotating.
- Tap the scan-settings icon: bottom sheet with the scan filter (include files under 30
  seconds, include hidden folders), both off by default.
- Long-press a folder: sheet with "تشغيل الكل", "إضافة إلى قائمة الانتظار", "إعادة المسح لهذا
  المجلد".

## RTL and numerals

- The breadcrumb reads right to left: root on the right, current folder on the left of the
  `/` separators.
- Chevrons point left (into the folder); the separator is a plain `/`.
- Latin folder names (Download, WhatsApp Audio, Telegram) are LTR-isolated inside the RTL row
  so they keep their letter order and their Latin digits.
- Counts are Arabic-Indic, including the live scan counter.

## Motion

- Push/pop into folders: shared-axis X, 300ms forward, 250ms back.
- Rescan glyph: continuous 900ms rotation only while scanning.
- Result flash: colour change 150ms in, 300ms out after 3 seconds.
- Pull-to-rescan: the row follows the pull with 0.3 resistance and springs back 300ms.

## Strings

See `COPY.md` → Folders.

## Acceptance

- Matches `06-folders.png` within 2dp.
- The counts on this screen equal the counts in Library for the same folders.
- A rescan never deletes a playlist entry; it only changes availability.
- The last-scan time is the device's real clock, in 12-hour Arabic form.
