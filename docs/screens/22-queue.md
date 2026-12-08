# Queue

Renders: `../../mockups/screens/45-queue.png`.

## Layout

Grab handle, header with مسح, a now-playing block (52dp art, label, title, artist, level meter),
then التالي with its count and duration, then آخر ما شُغِّل.

## Decisions

- **The bar is hidden while the queue is open** (DESIGN 18.4): the queue is a full-height sheet
  and two navigation surfaces at once is one too many.
- **The playing track is a block, not a row.** It anchors everything below it and carries the
  only level meter on the screen.
- **مسح clears what is next, never what is playing.** Clearing the queue must not stop the music.

## RTL

The grab handle is centred. Rows mirror: art leading, length trailing. The level meter keeps its
footprint.
