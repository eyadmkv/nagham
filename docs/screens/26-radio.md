# Radio and autoplay

Renders: `../../mockups/screens/49-radio.png`.

## Layout

A hero card built from a seed track, a station list (three stations, each with its reach), the
autoplay switches, then a note.

## Decisions

- **A station is a fact about the library, not a promise about taste.** Each row states how many
  tracks and artists it draws from, because that is what makes it playable offline.
- **The second switch is visibly disabled**, with the reason in its subtitle: mixing YouTube
  Music needs an account and a connection. A switch that fails silently is worse than one that
  says why.
- **The note says it plainly:** the radio plays nothing the user does not own and calls no
  service.

## RTL

The hero's text is start-aligned right and its action sits at the leading edge. The switches
mirror: the thumb moves left when on, and the meaning does not reverse.
