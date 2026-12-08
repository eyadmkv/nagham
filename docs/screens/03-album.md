# Album

One release, its facts, and its track list. The screen exists so that an album from the
user's own files can be played in order in one tap.

Render: `../../mockups/screens/03-album.png` (warm), `03-album-b.png` (cool).
Source: `../../mockups/source/screens/03-album.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Top row | 52dp | back chevron (points right in RTL) at the leading edge, overflow at the trailing edge; no title, no bar fill |
| Artwork | 168dp square | centred, 6dp radius, 1dp inset ring at 10% white |
| Album meta | ~86dp | title 22/700 centred, artist 13 in `on-surface-variant`, facts line 12 "٢٠١٧ · ١٠ أغانٍ · ٤٦ دقيقة" |
| Actions | 48dp | filled button تشغيل with play glyph, then shuffle icon button, then "add to playlist" icon button |
| Track list | 52dp rows × 10 | number or equaliser, title, duration |
| Fade | 40dp | gradient from transparent to `surface`, so the list dissolves above the mini player |
| Mini player | 56dp | floating |
| Gesture bar | 22dp | no navigation bar on this screen: it is pushed from Library, so it keeps the full height |

## Components and M3 roles

- **Top row.** Two 40dp icon buttons, `on-surface` for the active back chevron, no
  container. It floats over the surface; there is no app bar here on purpose, so the artwork
  is the top of the page.
- **Artwork.** 168dp at 6dp radius. This is the shared element for the transition to Now
  Playing.
- **Filled button (تشغيل).** 40dp high, pill radius, `primary` fill, `on-primary` label and
  filled play glyph at 18dp. The only filled control on the screen.
- **Icon buttons.** Shuffle and add-to-playlist, 40dp, 22dp glyphs, `on-surface-variant`.
- **Track row.** 52dp, no artwork: track number in a 28dp column (12 tabular,
  `on-surface-variant`), title 15/600, duration 12 tabular at the trailing edge, 1dp divider
  inset to 42dp. The playing track shows the equaliser in place of its number, its title in
  `primary`, and no divider above it.
- **Fade.** A 40dp vertical gradient to `surface` under the last visible row, so the list
  reads as continuing rather than being cut.

## States

1. **Default (in the mockup).** Track 5 playing, marked with the equaliser, list showing all
   ten tracks.
2. **Playing the album.** The button becomes pause; the playing row moves with playback.
3. **Paused.** Button shows play; the playing row keeps its `primary` title and a static
   equaliser (bars at rest, not animating).
4. **Album not started.** No row marked; button reads تشغيل.
5. **Partial album.** Some tracks unavailable (file deleted): the row stays, the title drops
   to `on-surface-variant` at 60%, the duration is replaced by "غير متوفر", and the row is
   not tappable. The album still plays its available tracks; the button label becomes
   "تشغيل المتوفر".
6. **Single track album.** Facts line becomes "٢٠١٧ · أغنية واحدة · ٥:٢٦"; the track list
   still shows the single row with its number.
7. **Missing artwork.** Placeholder at 168dp; the shared element transition still works.
8. **Long titles.** Album title wraps to two lines (headline size is allowed to wrap, unlike
   list titles) and the meta block grows; artist and facts truncate at one line.
9. **Unknown metadata.** Missing year drops the year from the facts line rather than showing
   "٠"; missing artist shows "فنان غير معروف"; missing track numbers fall back to sequence.

## Interactions

- Tap تشغيل: plays from track 1 with the album as the queue.
- Tap a track: plays from that track, queue = album from there.
- Tap shuffle: plays the album shuffled, shuffle state shown in the player.
- Tap add-to-playlist: bottom sheet listing playlists plus "قائمة جديدة".
- Long-press a track: selection sheet (play next, add to queue, add to playlist, go to
  artist, share path — no, no sharing in v1: the last row is "معلومات الملف").
- Scroll: the artwork scrolls away under the top row; the top row frosts once the list is
  beneath it; the title collapses into a small centred title at 22/600 with the album name
  only.
- Swipe back from the leading edge: returns to Library with the shared-axis reverse.
- Tap the artwork: opens Now Playing for the current track of this album (or track 1 if the
  album is not playing) with the shared-element transition.

## RTL and numerals

- Track numbers are Arabic-Indic and tabular, right-aligned in their column at the leading
  (right) edge.
- Durations sit at the trailing (left) edge.
- The facts line uses `·` separators: "٢٠١٧ · ١٠ أغانٍ · ٤٦ دقيقة", with correct Arabic
  plural forms (١٠ أغانٍ, not ١٠ أغنية).
- The back chevron points right; chevrons inside rows would point left.

## Motion

- Shared-element transition to Now Playing (artwork), 300ms forward, 250ms back.
- Collapsing title on scroll, as on Home.
- Fade at the bottom of the list is static; it does not animate with scroll.
- Equaliser bars animate only while playing.

## Strings

See `COPY.md` → Album.

## Acceptance

- Matches `03-album.png` within 2dp.
- Every duration on the screen matches the file's real duration, and the album total equals
  the sum of its tracks.
- The unavailable-track state never removes a row, so a user can see what is missing.
