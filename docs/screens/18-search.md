# Search

Renders: `../../mockups/screens/41-search.png`.

## Layout

| Region | Content |
| --- | --- |
| Search field | 52dp tall, radius 26, `surface-container-high`, query at 14.5/600 |
| Cancel | إلغاء, `primary`, 13/600, at the trailing edge |
| Filter chips | the query's likely refinements, one selected |
| ألبومات | horizontal row of 104dp covers |
| أغانٍ | grouped list, 58dp rows, art, title, album · artist, length |

## Decisions

- **Search is a destination, not a mode.** It keeps the pill navigation and the mini player,
  because a query is one tap from playing something and leaving the player behind would make
  the screen a dead end.
- **Results are grouped, never one flat list.** A query for a name returns albums before
  tracks, each group with its count, so "do I have this" is answered first.
- **Chips come from the library, not from history**, so they work on a device that has never
  searched before.

## RTL

The glyph sits at the leading edge, the clear button at the trailing edge, إلغاء at the far
trailing edge. Latin queries are bidi-isolated so a mixed query cannot reorder the list.
