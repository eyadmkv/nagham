# Album detail

Renders: `../../mockups/screens/42-album.png`.

## Layout

| Region | Content |
| --- | --- |
| Hero | the cover, blurred at 54dp and darkened, fading into `surface` by 340dp |
| Cover | 164dp, 6dp radius, shadowed |
| Title block | title 25/700, artist line, then year · tracks · duration · source |
| Actions | filled تشغيل, then shuffle, add to playlist, download |
| Tracks | numbered 58dp rows, the playing row in `primary` with a level meter for its number |

## Decisions

- **The hero is the cover, not a colour.** Every album has art, so the wash is free and it is
  the same art the user is looking at rather than an invented gradient.
- **The source sits in the meta line.** "جهازي" or the streaming source is stated with the
  year, because on a two-source app "where is this from" is a question the screen must answer.
- **Download is a transport action here**, because this is where the intent forms.

## RTL

Numbers stay at the leading edge, titles at the start of their column, and the level meter
keeps the numeral's footprint so rows do not shift when playback starts.
