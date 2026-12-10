# Lyrics

Renders: `../../mockups/screens/61-lyrics-player-real.png` is the screen that ships.
`../../mockups/screens/46-lyrics.png` is the pre-port design. Providers: `../specs/lyrics-providers.md`.
The empty sheet is [15-sheet-lyrics.md](15-sheet-lyrics.md).

Lyrics are not a screen of their own any more. The rebuild moved the words into the player as a
panel on the same screen as the transport, so the words, the scrubber and the controls are one
surface and there is no separate page to navigate to.

## What ships

`61-lyrics-player-real.png` is not a mockup. It is `PlayerScreenshotTest.playerLyricsPanel()`,
captured by the test workflow and copied here unchanged, so the picture is the screen the build
compiles. Top to bottom:

| Region | What is there |
| --- | --- |
| Header | the sleeve at the trailing edge, the title and artist beside it, the favourite and overflow buttons at the leading edge |
| Lyric column | the current line at full white, the lines after it dimmer and then blurred, right-aligned |
| Toggles | translation and romanization, one at each edge, at mid-screen |
| Scrubber | a label above the track, elapsed and total under it |
| Transport | previous, play/pause and next, then the volume slider, then the row of three at the foot, the third of which is this panel and is the one shown open |

## What the old description said that is no longer true

This page used to describe a standalone screen derived from Apple Music's lyrics view, drawn as
`46-lyrics.png`. That screen still exists in the source (`LyricsScreen`, routed as `lyrics` in
MainActivity) but nothing in the app navigates to the route, so what a person sees is the panel
above. The claims that do not survive:

- **"There is no transport on this screen."** There is. The panel carries previous, play/pause,
  next and the volume slider, and that is the point of the rebuild: the words sit above the
  controls that drive them instead of replacing them.
- **"The scrubber is the only control."** It is one of several, beside the transport and the two
  toggles.
- **"The words run under the scrubber."** The column ends above the scrubber and the transport.
- **The source badge.** The panel does not draw the provider's name where the old screen did, and
  the row of buttons at the foot belongs to the transport, not to the credits.
- **The standalone screen's chrome.** No back arrow and no page-level header, because the panel is
  inside a player that already has both.

## What carried over

- Right to left throughout: the sleeve at the trailing edge, the column right-aligned, and the two
  times at the ends that keep the fill growing toward the total.
- The active line is the brightest thing on the surface, and the lines around it fade with
  distance.
- The sleeve is the backdrop, blurred and dark, so the words are what carries the screen.
- A lyric line is still a seek target (`adjustedLyricsSeekTarget` in `PlayerLyrics.kt`).

## Numbers

The tier sizes and the contrast table this page used to carry were measured on the pre-port
screen, so they describe `46-lyrics.png` and not the panel. They are in the file's history rather
than here. The panel's own figures belong in this section with the render they were taken from,
and until they are taken the gap is listed under Open.

## Open

- The panel's tier sizes and contrast have not been measured. One pass over
  `61-lyrics-player-real.png` closes it.
