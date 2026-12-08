# Queue — قائمة الانتظار

What plays next, in order, editable. It opens as a bottom sheet over Now Playing, never as a
pushed screen, because the player stays the context.

Render: `../../mockups/screens/05-queue.png` (warm), `05-queue-b.png` (cool).
Source: `../../mockups/source/screens/05-queue.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Behind | full screen | Now Playing, dimmed: artwork 312dp, the same blurred backdrop, covered by a 42% `#0C0B09` scrim |
| Sheet | 496dp (60% detent) | frosted `surface-container-low` at 86%, 28dp top corners, 34dp blur |
| Grab handle | 10dp + 4dp | 32×4dp pill in `outline-variant`, centred |
| Header | 40dp | title قائمة الانتظار 18/700 at the leading edge, counter ٣ من ٩ 12/500 in `on-surface-variant`, action تعديل 13/600 in `primary` at the trailing edge |
| Rows | 52dp each | drag handle, 36dp artwork, title, artist, duration |
| Gesture bar | 22dp | over the sheet's own surface |

## Components and M3 roles

- **Sheet.** `surface-container-low` at 86% with a 34dp blur and 28dp top corners. It is the
  only frosted surface besides the mini player, so the dimmed player reads through it and the
  sheet feels layered rather than pasted.
- **Grab handle.** 32×4dp, `outline-variant`, 10dp from the top. Tapping it cycles between the
  two detents.
- **Header.** Title `on-surface`; counter `on-surface-variant`; تعديل in `primary` because it
  is the sheet's only action.
- **Row.** 52dp, 36dp artwork at 6dp radius, title 13.5/600, artist 11 in
  `on-surface-variant`, duration 11.5 tabular at the trailing edge, drag handle (15dp
  `grip-vertical`, 60% opacity) at the leading edge. 1dp divider inset 58dp.
- **Playing row.** 10% `primary` tint across the full row width, title in `primary`, artist
  line replaced by "يُشغَّل الآن" in `on-surface-variant`, and the drag handle replaced by a
  small equaliser in `primary`.

## States

1. **Default (the mockup).** Track 3 of 9 playing, the rest in order, edit affordance
   available.
2. **Edit mode.** Tapping تعديل turns it into تم, every row lifts its handle to full opacity,
   rows get a 2dp gap so the drag reads, and a trailing remove (×) appears per row. Reorder
   and removal are the only changes in this mode.
3. **Dragging a row.** The row scales 1.02, gains a tonal lift (`surface-container-highest`),
   the others shift with a spring, and a soft haptic fires on pickup and again on drop.
4. **Only the current track.** The sheet shrinks to the 60% detent with one row and a line
   under it: "لا شيء بعد هذه الأغنية" 12 in `on-surface-variant`, plus a text button
   "أضف من المكتبة" that dismisses the sheet and opens Library.
5. **Queue shuffled.** Rows show the shuffled order, and a small shuffle glyph sits beside the
   counter; the order shown is what will play.
6. **Long titles.** One line each, ellipsis; artist truncates before the duration.
7. **Missing artwork.** Placeholder at 36dp.
8. **Track unavailable mid-queue.** Row dims to 60%, duration replaced by "غير متوفر", tap is
   a no-op, and it is skipped at playback time without an error.
9. **End of queue.** The last row is the current one; the "nothing after" line appears under
   it.

## Interactions

- Drag the sheet down: dismisses back to Now Playing, interruptible, with rubber-banding
  beyond the detents (see `DESIGN.md` 9.3).
- Tap a row: jumps to that track and the sheet stays open (iOS-like: you can keep choosing).
- Long-press then drag a row: reorders (available without entering edit mode, and edit mode
  makes the affordance visible).
- Tap تعديل: enters edit mode; tap تم: leaves it.
- Swipe a row horizontally in edit mode: removes it, with an undo snackbar for 5 seconds.
- Tap the grab handle: toggles between 60% and full height.
- Tap outside the sheet (on the dimmed player): dismisses.
- Back gesture / back button: dismisses the sheet first, then leaves the player.

## RTL and numerals

- The drag handle sits at the leading edge, i.e. the **right** in RTL.
- The counter reads "٣ من ٩" with Arabic-Indic digits and tabular figures.
- Durations sit at the trailing (left) edge; titles and artists are right-aligned.
- Sheet corners are rounded at the top only; there is no asymmetry to mirror.

## Motion

- Open: spring 0.85/500 (≈300ms) from the bottom, scrim 0 → 42% over 200ms.
- Close: same spring, faster (250ms), scrim fades out over 150ms.
- Reorder: pickup 120ms, siblings 200ms spring, drop 200ms.
- Removal: row collapses 200ms with the list closing the gap; the snackbar slides up 200ms.
- Reduce motion: the sheet cross-fades in 120ms with no spring and no scrim animation.

## Strings

See `COPY.md` → Queue.

## Acceptance

- Matches `05-queue.png` within 2dp, including the 42% dim and the frosted sheet.
- The counter always agrees with the playing track's index in the queue.
- Reordering changes playback order immediately, without restarting the current track.
- Every destructive action (remove) is undoable.
