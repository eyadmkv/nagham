# Search — البحث

One field, two sources, five filters, the recent searches, and the results as rows. It is the
tab, so it keeps the mini player and the navigation bar; it is also the whole of searching in
the app, whether the answer comes from YouTube Music or from the phone.

Renders: `../../mockups/screens/55-search-recents.png` (empty field, source switch, recents),
`56-search-results.png` (results and filters), `57-search-row-sheet.png` (a row's overflow).
Sources: `../../mockups/source/screens/55-search-recents.html`, `56-search-results.html`,
`57-search-row-sheet.html`.

The structure and the row metrics are the reference build's (BitChord, GPL-3.0: its
`SearchScreen`, `SearchField`, `PillSegmentedControl`, `SongRow`). The identity is Nagham's:
four tabs, no avatar, the mini player in flow rather than over the list, no top-result card,
Cairo, M3 roles, the 6dp artwork radius, Arabic-Indic numerals.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Field | 52dp + 8dp above | pill, 26dp radius, `surface-container-high`, search glyph at the leading edge, hint or query, clear button |
| Switch | 42dp + 4dp above | `يوتيوب` / `المكتبة` while the field is empty; on YouTube, the five filters once a query is submitted (the library has none) |
| Recents head | 28/700 + Clear | `آخر ما بحثت عنه` and `مسح` |
| Recent rows | 64dp each | 52dp artwork, title, second line, 40dp remove button |
| Section head | 14/600 + 16/6 padding | `أغانٍ`, `ألبومات`, `فنانون`, `قوائم التشغيل` |
| Result rows | 60dp each | 52dp artwork, title 16/600, second line 14, duration, 36dp overflow |
| Mini player | 56dp | in flow, above the navigation bar |
| Navigation bar | 76dp | البحث active |

## The two things that change

**The switch and the filters never share the screen.** While the field is empty the segmented
control asks which source the search goes to. Once a YouTube query is submitted it is the same
control asking how the results are narrowed: `الكل`, `أغانٍ`, `فيديوهات`, `ألبومات`, `فنانون`.
One control, one row of chrome, and the second question only exists when it can be answered.
Two options split the track; five scroll with the trailing edge faded, because five Arabic
words at 12dp do not fit 328dp.

**The library source has no filters.** Filters are YouTube's own search categories sent as
tokens; the library has nothing to send them to. Local results are grouped instead: tracks,
then albums, then artists, each under a section head.

## Components and M3 roles

- **Field.** 52dp, 26dp radius, `surface-container-high`. Search glyph 20dp in
  `on-surface-variant` at the leading edge and it is the submit button: it is what a magnifier
  means on every platform, and once the keyboard's own key is the only way in, a decorative one
  is a lie. Query at 15/500 in `on-surface`, caret in `primary`, hint at 15/500 in
  `on-surface-variant`. Clear button 28dp with an 18dp glyph at the trailing edge.
- **Segmented control.** See DESIGN.md §8. Track 42dp, 21dp radius, `surface-container-high`,
  4dp inset, selected pill `secondary-container` with the label at 600 in
  `on-secondary-container`, unselected 12/500 in `on-surface`.
- **Recents head.** Title 28/700 in `on-surface`, `مسح` at 16/600 in `primary`. Clear is only
  drawn when there is something to clear.
- **Recent row.** 52dp artwork at 6dp, title 16/600, second line 14 in
  `on-surface-variant`, then a 40dp remove button with an 18dp × glyph. Tapping the row runs
  that search again and moves it back to the top.
- **Section head.** 14/600 in `on-surface` at the leading edge, 16dp above, 6dp below.
- **Result row.** 52dp artwork at 6dp, title 16/600 (in `primary` while that track is playing),
  second line 14 in `on-surface-variant`, duration 12 tabular in `on-surface-variant`, 36dp
  overflow with the vertical three dots. Divider from 84dp to 16dp, and never under the last
  row of a section.
- **Row sheet.** See DESIGN.md §8: the row itself, then one 52dp row per action.

## States

1. **Empty field (the first mockup).** Source switch, then `آخر ما بحثت عنه` with up to twenty
   rows and `مسح`. With no history the head is still there and the list is empty: the screen
   says what it is for rather than showing a blank page under a field.
2. **Typing, not submitted.** With YouTube selected the previous results stay on screen;
   nothing is thrown away because a letter was added, and the keyboard's search key submits.
   With Library selected the results follow every keystroke: it is a filter over what is
   already on the phone, so there is nothing to submit and nothing to wait for.
3. **Loading a first page.** The filter row is already there, and a 20dp spinner sits under it
   where the results will be. The list does not jump when they arrive.
4. **Results (the second mockup).** Sections in this order: songs, albums, artists, playlists.
   Songs carry a duration and an overflow; the other three carry neither a duration nor a
   play action, because there is nothing to play from a row that is a page.
5. **Loading more.** The next page is asked for when the list reaches its end, with a 56dp
   spinner row. The spinner row exists only while a continuation token does.
6. **Nothing found.** Field keeps the query, the sections disappear, and one centred block
   appears: a 24dp search glyph, then `لا توجد نتائج` at 16/600 and
   `جرّب اسم أغنية أو فنان أو ألبوم` at 13 in `on-surface-variant`. No button: the fix is typing.
7. **A search that failed.** The reason, in the same place, from the streaming layer's own
   failure text: offline, needs a fresh token, unavailable. A failed search never looks like
   "no results", which is what makes an app look broken when it is only offline.
8. **A row that will not open.** The row resolves before it plays. If it cannot, that row's
   second line becomes the reason in the `error` role and the row stays where it was. The
   failure belongs to the row that was tapped, not to a toast.
9. **Playing from search.** The tapped row plays and the mini player appears with it; the query
   and the scroll position survive the trip to the player and back.
10. **Streaming switched off in Settings.** No source switch at all: the library is the only
    source, so there is nothing to ask. Filters stay hidden for the same reason.
11. **A row's overflow (the third mockup).** A sheet with the row at the top and the actions
    under it: keep the song offline (or remove the download), share, and open the album when
    the row belongs to one.
12. **Long titles.** One line with ellipsis on both lines. The duration and the overflow keep
    their columns, so the list reads as a grid of two columns rather than a ragged edge.

## Interactions

- Tap the field: keyboard opens, the hint gives way to the caret.
- Type: the field updates. With YouTube selected nothing else moves until the search is
  submitted; with Library selected the results narrow on every keystroke.
- Tap the search glyph or the keyboard's search key: runs the query in the current source.
- Tap the clear button: empties the field, drops the results, and returns to the source switch
  and the recents.
- Tap a source (the switch is on screen only while the field is empty): switches side and
  clears the results.
- Tap a filter: asks for that category with its own token, replacing the current page.
- Tap a recent row: runs that search again and moves it to the top of the history.
- Tap a recent row's ×: removes that one entry, no confirmation. `مسح` removes all of them.
- Tap a result row: a song or a library track plays; a library album opens the album screen; a
  library artist, and a YouTube album, artist or playlist, search their name again until a
  browse screen exists for those pages.
- Tap a row's overflow: opens the row sheet.
- Scroll: the field and the switch stay pinned; only the list scrolls.
- Back gesture: the platform's own; from the row sheet it closes the sheet.

## RTL and numerals

- The field's glyph sits at the right (leading) edge; the clear button at the left.
- The segmented control reads right to left: `يوتيوب` first, `المكتبة` second. The filter row
  likewise starts with `الكل`, and its fade sits at the left edge, where the overflow is.
- Rows: artwork right, text after it, duration and overflow at the left.
- Durations are Arabic-Indic and tabular; Latin queries and Latin names are bidi-isolated so a
  mixed line cannot reorder.

## Motion

- The field and the segmented control never animate their geometry.
- Selection in the segmented control: colour over 150ms, no slide.
- Results replace each other without a cross-fade: a page of results is not a new screen, and
  fading it makes a fast search feel slower than it is.
- The row sheet uses the app's sheet spring (DESIGN.md §9.2); reduce motion snaps.

## Strings

`t_search_hint`, `t_search_submit`, `t_search_source_yt`, `t_search_source_lib`, `t_search_all`,
`t_search_videos`, `t_search_artists`, `t_search_recents`, `t_search_clear`,
`t_search_remove`, `t_search_playlists`, `t_search_remove_download`, plus `s048` (أغانٍ),
`s052` (ألبومات), `s211` (لا توجد نتائج), `s166` (جرّب اسم أغنية أو فنان أو ألبوم),
`t_download_song`, `t_share`, `t_go_album`. See `../COPY.md`.

## Acceptance

- Matches `55-search-recents.png`, `56-search-results.png` and `57-search-row-sheet.png`
  within 2dp.
- The switch and the filter row never appear together.
- A failed search never shows the "no results" block, and a row that will not open says so on
  itself.
- The library source answers with no network at all.
- Every action in the row sheet does what it says; nothing is listed that the app cannot do.
- Arabic and English both lay out from the same file: every edge is a start or an end, never a
  left or a right.

## The real screen

`58-search-real.png` is not a mockup: it is `ScreenshotTest.search()`, captured by the test
workflow on this branch and copied here unchanged, so the picture is the screen the build
actually compiles. It shows the library source answering a query in the field, with the
source switch and the filter row absent by design (they never share the screen with results).

`59-search-youtube.png` and `60-search-source-switch.png` are the same harness, on the YouTube
source: the first is a search page with the five filters over it (the page is faked inside the
test, since the vendored client cannot be built in the test JVM), the second is the source switch
while the field is empty. Both are copied out of the test workflow's artifact unchanged.
