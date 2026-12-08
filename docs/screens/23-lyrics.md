# Lyrics

Renders: `../../mockups/screens/46-lyrics.png`.

## Layout

Blurred art behind a scrim, a source badge (الكلمات من الوسوم), the track line, the lyric column
centred on the active line, then progress, times and transport.

## Decisions

- **The active line is the only thing at full strength:** 22/700 in `primary`, the lines around
  it at 45% and 28%, so the eye lands without a highlight box.
- **The source is stated.** "من الوسوم" means the words came from the file's own tags. A screen
  that silently shows nothing when a file has no lyrics teaches the user the feature is broken.
- **Lyrics is a view of the player, not a screen beside it:** the foot carries the same transport.

## RTL

Lines are start-aligned right and the column stays centred vertically. Latin transliterations
inside Arabic lines are bidi-isolated. Elapsed sits right, remaining left, summing to the
track length.
