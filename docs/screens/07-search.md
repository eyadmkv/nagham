# Search — البحث

Finding a track by typing part of a name. It is the fastest path to a specific song, so the
field is the screen and results arrive as you type.

Render: `../../mockups/screens/07-search.png` (warm), `07-search-b.png` (cool).
Source: `../../mockups/source/screens/07-search.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Search bar row | 52dp + 12dp | pill field (52dp, 26dp radius) with search glyph, the query, and a clear button; إلغاء outside it at the trailing edge |
| Chips | 32dp | recent searches or result filters: لِخفة, كايروكي, عمرو دياب, تسجيلات |
| Albums section | 178dp | head ألبومات + count ٢, then 104dp album cards |
| Songs section | head + rows | head أغانٍ + "٤ نتائج", then track rows with "album · artist" as the second line |
| Mini player | 56dp | floating |
| Floating pill nav | 84dp reserved | البحث active |

## Components and M3 roles

- **Search field.** 52dp high, 26dp radius (pill), `surface-container-high`, 20dp search
  glyph in `on-surface-variant`, query text 15 in `on-surface`, a 20dp clear (×) button when
  the field has content. Focused state: no border change, the caret is `primary`; the field
  never changes size, so nothing on the screen moves when it gains focus.
- **إلغاء.** Text button 14/600 in `primary`, outside the field, always visible while the
  screen is open.
- **Chips.** Recent searches before typing; once a query is active they become result filters
  (أغانٍ, ألبومات, الفنانون, تسجيلات), with the selected one in `secondary-container`.
- **Section heads.** Label 16/700 at the leading edge, count 12 in `on-surface-variant` at the
  trailing edge.
- **Result row.** Same 60dp track row as Library, with the second line as
  "album · artist" so the user can tell two same-named tracks apart.
- **Album card.** 104dp artwork, title 13/600, artist 11.

## States

1. **Empty query, focused (entry state).** No sections. Recent searches as chips under the
   field, and below them a "الأكثر استماعًا" list of five tracks, so the screen is never
   blank.
2. **Typing (the mockup).** Query "مريم", two albums, four songs, counts shown.
3. **No results.** Field keeps the query; the sections disappear and one centred block
   appears: title "لا توجد نتائج" 16/600, body "جرّب اسم أغنية أو فنان أو ألبوم" 13 in
   `on-surface-variant`. No button: the fix is typing.
4. **Results while the library is empty.** "لا توجد ملفات للبحث فيها" with a text button to
   the Folders screen.
5. **No permission.** The same empty state as Home, with "منح الصلاحية".
6. **Long query.** The field scrolls horizontally inside the pill; إلغاء never moves.
7. **Long result titles.** One line with ellipsis on both lines; the duration keeps its
   column.
8. **Diacritics and variants.** Searching "مريم" matches "مَرْيَم"; searching "احمد" matches
   "أحمد" (alef normalisation) and "إبراهيم"/"ابراهيم". Searching Arabic-Indic digits matches
   Latin digits in tags and vice versa.
9. **Latin query inside RTL.** A query like "Fairuz" stays LTR inside the field, isolated, and
   the caret behaves normally at both ends.
10. **Playing from search.** The tapped row plays, and the mini player appears with it; the
    search screen keeps its query and scroll position when the user comes back.

## Interactions

- Tap the field: opens the keyboard, shows recent searches.
- Type: results update within one frame of the keystroke; a 120ms cross-fade between result
  sets, no re-layout of the field or chips.
- Tap a chip: runs that search (before typing) or filters the current results (after).
- Tap the clear button: empties the query and returns to the entry state; focus stays.
- Tap إلغاء: dismisses the search screen and returns to the previous tab.
- Tap a result: plays it (track) or opens it (album, artist).
- Long-press a result: selection sheet.
- Scroll: the field stays pinned at the top; only results scroll. The bar frosts as results
  pass beneath it.
- Back gesture: same as إلغاء.

## RTL and numerals

- The field's search glyph sits at the **right** (leading) edge; the clear button at the left.
- إلغاء is at the left edge, outside the pill.
- Result counts are Arabic-Indic ("٤ نتائج"); durations Arabic-Indic and tabular at the left.
- Latin queries and Latin result names are bidi-isolated so mixed lines do not reorder.
- The "album · artist" separator is `·` with spaces.

## Motion

- Result set change: 120ms cross-fade, sections animate in together.
- The field and chips never animate their geometry.
- Entering search: the field row fades in 150ms; no slide.
- Keyboard: the list's bottom padding animates with the IME insets so the mini player is
  never hidden behind the keyboard (the mini player hides while the IME is up).

## Strings

See `COPY.md` → Search.

## Acceptance

- Matches `07-search.png` within 2dp.
- Results appear within one frame per keystroke on a 2,000-track library.
- Diacritic and alef/ya normalisation tested with real Arabic fixtures.
- No state leaves the user without a next action.
