# Album detail

Renders: `../../mockups/screens/42-album.png`.

Rebuilt on 10 December 2026 to the owner's YouTube Music album page (his screenshot, sent on
WhatsApp that morning): the layout is the reference's, the surface and the type are Nagham's.

## Layout

| Region | Content |
| --- | --- |
| Hero | the cover, blurred at 54dp and darkened, fading into `surface` by 340dp |
| Top row (52dp) | back chevron on its own at the leading edge; a 40dp pill at the trailing edge holding search, sort and the album's menu |
| Cover | 224dp, 8dp radius, shadowed, 16dp under the top row |
| Title block | title 26/700 centred, artist 15 under it, then year · tracks · duration · source |
| Actions (52dp) | shuffle circle, the wide Play pill (weight 1), add circle — 12dp apart, 16dp page margins |
| Tracks | 60dp rows in the inset grouped list: the sleeve's number (or the level meter), title, the track's own artist when it differs from the album's, duration, then the row's menu |

## Decisions

- **The hero is the cover, not a colour.** Every album has art, so the wash is free and it is
  the same art the user is looking at rather than an invented gradient.
- **The source sits in the meta line.** "جهازي" or the streaming source is stated with the
  year, because on a two-source app "where is this from" is a question the screen must answer.
- **The cover is 224dp, 40dp under the reference's proportion.** The reference's own 74% of
  the width leaves the first track row cut by the floating chrome on a 780dp screen, which
  reads as a broken list; pulling 40dp out of the cover is the only header block with slack,
  and it buys one whole 60dp row above the mini player at rest. The list still runs on under
  the frosted chrome, as every list in the app does.
- **Every control does something the app already does.** Search filters this album's rows in
  place, sort switches between the album's own order and A→Z, add puts the album or one track
  into a playlist, share sends the credit as text, and the artist line opens the artist. No
  control is drawn for show — there is no "save to library" because a local album is already
  in the library, and no queue actions because the player has no insert-into-queue.
- **The list ends above the chrome.** Rows never sit under the floating mini player and nav bar:
  the mockup's clip box is the card itself, so the last visible row ends on its own rounded corner
  with a 12dp fade into the chrome, and in the app the list carries a bottom content
  inset of the mini player plus the nav bar (152dp) so the last row can always scroll clear.
- **A sort or a filter never renumbers.** A row keeps the sleeve's own number wherever it is
  shown, the same rule the BitChord reference applies to album pages.

## RTL

Numbers stay at the leading edge, titles at the start of their column, and the level meter
keeps the numeral's footprint so rows do not shift when playback starts. The top pill keeps
search at the leading end of its group in both directions.
