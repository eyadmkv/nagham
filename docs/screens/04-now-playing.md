# Now Playing

The full player. It opens from the mini player as a drag you can reverse, and it is the one
screen where the artwork owns the background.

Render: `../../mockups/screens/04-now-playing.png` (warm), `04-now-playing-b.png` (cool).
Source: `../../mockups/source/screens/04-now-playing.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Backdrop | full screen | the current artwork, blurred 60px, saturation ×1.2, brightness ×0.7, 30% opacity, scaled 1.3, under a vertical scrim (`surface` at 30% → 62% → 92% → opaque at 86% of the height) |
| Status bar | 26dp | light content, directly over the backdrop, no bar |
| Top row | 52dp | collapse chevron (down) at the leading edge, source label centred ("يُشغَّل الآن" in 11/500, 0.06em tracking), queue icon at the trailing edge |
| Artwork | 312dp | centred, 6dp radius, 1dp inset ring at 10% white |
| Title block | ~64dp | track title 24/700 (−0.01em), artist 13 in `on-surface-variant`, album 11 at 80% |
| Seek | 20dp + 6dp | slider, then the times row: elapsed on the right, remaining on the left, 11.5 tabular |
| Transport | 64dp | shuffle, previous, play/pause FAB (64dp), next, repeat |
| Footer | 34dp | lyrics, queue ("التالي"), output device: 11.5/500 with 20dp glyphs, `on-surface-variant`, active one in `on-surface` |
| Gesture bar | 22dp | 104×4dp pill |

## Components and M3 roles

- **Backdrop.** Not a colour role: the artwork itself, blurred, with the scrim. This is the
  one place in the app where a non-token colour appears, and it is derived from content, not
  invented.
- **Top row.** 40dp icon buttons with no container, `on-surface` glyphs at 80%, so they read
  as controls on glass rather than a toolbar.
- **Artwork.** 312dp, 6dp radius, hairline ring. The shared element from Album and the target
  of the mini-player transform.
- **Title block.** Title `on-surface`; artist and album in `on-surface-variant` at two
  weights of emphasis.
- **Slider.** 4dp `outline-variant` track, 4dp `primary` active segment growing from the
  **right**, 4×20dp `primary` handle at 2dp radius. 48dp touch height.
- **Play FAB.** 64dp circle in `primary-container`, `on-primary-container` glyph at 26dp and
  2.2 stroke. The single largest surface on the screen.
- **Secondary transport.** 44dp targets, 20dp glyphs in `on-surface-variant`; shuffle and
  repeat turn `primary` when active.
- **Footer.** Text buttons, 11.5/500; the current output target is `on-surface`.

## States

1. **Playing (the mockup).** FAB shows pause; elapsed ٢:٠٤, remaining ٣:٢٢, sum ٥:٢٦.
2. **Paused.** FAB shows play; everything else identical. The backdrop does not dim.
3. **Scrubbing.** Handle widens to 6dp, the times update live, the artwork does not move.
   Release commits; a drag that ends off the track snaps to the nearest position.
4. **Shuffle on / repeat on.** The glyph turns `primary`; repeat cycles off → all → one, and
   the "one" state adds a small `١` inside the loop.
5. **No queue ahead.** The queue icon dims to 40% and the footer's "التالي" row is disabled.
6. **Missing artwork.** Placeholder square at 312dp, and the backdrop falls back to a flat
   `surface-container-high` with no blur (nothing to blur).
7. **Long titles.** Title truncates to two lines maximum with an ellipsis; artist one line;
   album one line. The block's height is fixed so the transport never moves.
8. **Very long Arabic title with Latin inside.** Bidi-isolated, truncated at the line end
   without reordering.
9. **Paused for a long time / app resumed.** Position restores; the slider starts where the
   file is, not where it was left.
10. **Playback error.** Title block is replaced by "تعذّر تشغيل هذا الملف" in `on-surface`
    with the transport still visible; the next track is offered as a text button.
11. **End of queue.** The FAB becomes play, elapsed shows the full duration and remaining
    shows `-٠:٠٠`, and repeat decides what happens next.

## Interactions

- Drag down anywhere on the screen: collapses back into the mini player, following the
  finger, artwork shrinking toward the 40dp rect; release past 20% height or 700dp/s
  dismisses (see `DESIGN.md` 9.3).
- Tap the chevron: same dismissal, 350ms.
- Swipe the artwork horizontally: next/previous, artwork following the finger with parallax;
  the transport stays put.
- Drag the slider: scrub with live times; the handle widens.
- Tap the artwork: nothing (no artwork zoom in v1).
- Tap the queue icon or "التالي": opens the Queue sheet over this screen, dimming it to 42%.
- Tap lyrics: no lyrics in v1 — the control is present and shows a one-line sheet "لا توجد
  كلمات" with a link to phase 2 rather than being hidden.
- Tap the output icon: system media output picker.
- Long-press the play FAB: nothing (no speed control in v1).

## RTL and numerals

- The whole transport mirrors: shuffle, **previous on the right of the FAB**, next on the
  left, repeat at the left end.
- Skip glyphs are mirrored (`skip-forward` drawn to point left); shuffle and repeat are not
  mirrored (they are not directional).
- The slider fills from the right; the handle travels right to left as the track plays.
- Elapsed sits on the right, remaining on the left, and they always sum to the duration.
  Remaining carries a minus.
- Arabic-Indic, tabular, 11.5.

## Motion

- Entrance: container transform from the mini player (spring 0.85/500, ≈400ms) or shared
  axis from the album artwork (300ms).
- Backdrop fades in 0 → 30% during expansion, and cross-fades 400ms on track change with the
  artwork.
- Title/artist cross-fade 200ms with a 4dp rise on track change.
- Play/pause glyph scale 0.9 → 1.0, 150ms, plus a light haptic.
- Sheet opens over the player with a spring; the player dims to 42%.

## Strings

See `COPY.md` → Now Playing.

## Acceptance

- Matches `04-now-playing.png` within 2dp.
- Elapsed + remaining always equals the track duration, in every state including end of
  queue and after a seek.
- The transport order is correct in RTL and verified by an instrumented test.
- The transition can be interrupted at any point without the artwork jumping.
