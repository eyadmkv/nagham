# Artist

Renders: `../../mockups/screens/43-artist.png`.

## Layout

Circular 108dp portrait, name at 24/700, a counts line, the same four actions as an album,
الألبومات as a horizontal row, الأكثر استماعًا as a grouped list.

## Decisions

- **Circular portrait, square covers.** The circle says "person" without a label and separates
  the artist from the albums below.
- **No biography.** There is no offline source for one, and an invented one would be worse than
  its absence. The counts are facts about the library.
- **Most played is computed locally** from the play counts the app already keeps.

## RTL

Portrait and counts are centred, so mirroring changes nothing; the album row starts at the
right edge.
