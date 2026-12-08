# Apple Music, captured

Real captures of Apple Music's own lyrics view. They are here because the lyrics screen was
matched to Apple's composition on the owner's instruction ("No, i want it like apple music
lyrics"), and matching from memory is how you end up with a lookalike instead.

| File | What it is | Source |
| --- | --- | --- |
| `ref-ios26-lyrics.jpg` | iOS 26 lyrics view, two panels: the screen itself, and the same screen zoomed with the pronunciation and translation menu open | 9to5Mac, *One of Apple Music's best features is improving at the perfect time*, 4 September 2025: https://9to5mac.com/2025/09/04/one-of-apple-musics-best-features-is-improving-at-the-perfect-time/ (image: https://9to5mac.com/wp-content/uploads/sites/6/2025/09/apple-music-lyrics-ios-26.jpg) |
| `ref-ios26-translate.jpg` | the same article: the translation and pronunciation menu over the words, at 1:1 | same |
| `ref-igeek-1.jpeg` | three iPhone screens; the third is the full-screen lyrics view on iOS 16/17, which is where the small header, the blurred sleeve and the dimmed neighbours are clearest | an iGeeksBlog guide to full-screen lyrics in Apple Music, October 2023. The article URL was not recorded when the capture was taken; it is a secondary source and everything measured here was confirmed against the 9to5Mac capture above. |
| `ref-igeek-2.jpg` | the same article: the Mac lyrics view, artwork left and words right, used to check the type scale independently of the phone | same |

## What was measured from them

- The sleeve is not an object on the screen; it is the room. Blurred, saturated, darkened, with a
  scrim at the top for the status bar. The only picture is a ~60dp thumbnail in the header.
- The words are inset to the sleeve's own edge, about 9.5% of the width on each side, and left
  aligned rather than centred.
- The active line is ~30pt bold white at about a third of the screen, filling word by word: sung
  words white, the rest of the line held back.
- The neighbours are ~25pt semibold at about half opacity and stay readable; the further ones go
  dimmer and slightly out of focus.
- The backdrop measures relative luminance **0.058** where the words sit. Every contrast figure in
  `docs/screens/23-lyrics.md` was measured against Apple's own numbers first.
- There is no transport on the screen: a bare scrubber with the times under it, and the words
  running beneath both.

Nothing here is reused as an asset in the app. These are measurements, and the composition in
`docs/screens/23-lyrics.md` is written as ours, mirrored for Arabic and RTL.
