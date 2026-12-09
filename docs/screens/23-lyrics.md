# Lyrics

Renders: `../../mockups/screens/46-lyrics.png`. Providers: `../specs/lyrics-providers.md`.

The composition is Apple Music's, because that is what the owner asked for after rejecting two
of ours ("No, i want it like apple music lyrics"). It is matched from real screenshots of the
current iOS app, not from memory: 9to5Mac's iOS 26 captures of the lyrics view, and Apple's own
support pages for the same screen.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent, over the blurred sleeve |
| Header | 68dp | the sleeve at 60dp, title 18/700, artist 14 at 68%, then two 33dp glass buttons on the trailing edge: favourite, overflow |
| Lyric column | fills to the bottom edge | the active line at 34/700, neighbours at 26/600, distant lines at 25/500 and blurred, masked at both edges |
| Scrubber | floating, 34dp above the safe area | a 4dp track with no thumb, elapsed and total at 11.5 |
| Source badge | just above the scrubber, trailing edge | the provider's name at 11.5/500 in 62% white, opening the credits |

There is no transport on this screen. Apple's lyrics view has none either: the words are the
screen, the scrubber is the only control, and playback is one tap away by swiping down to the
player. Our previous version kept five transport buttons at the foot, which is what made the
screen read as a panel with a toolbar rather than as lyrics.

## What was measured from the reference, and what changed here

| Property | Apple (iOS 26) | Nagham |
| --- | --- | --- |
| Leading margin | ~9.5% of the width, with the words aligned to the sleeve's edge | 30dp, same alignment rule |
| Active line | ~30pt bold, white, one line, sitting about a third down the screen | 34dp/700, white, at 35% of the screen |
| Neighbouring lines | ~25pt semibold at roughly half opacity, still fully readable | 26dp/600 at 44% |
| Distant lines | progressively dimmer and blurred, not hidden | 25dp/500 at 15-26% with a 0.7dp blur |
| Active line fill | word by word: sung words white, the rest of the line held back | the same, at 46% for the words not yet sung |
| Line spacing | generous, roughly one line of air between entries | 24dp between entries, 30dp under the active line |
| Background | the sleeve, heavily blurred and darkened, with a scrim for the status bar | the same, 58dp blur at 2.9 saturation under a veil |
| Header | sleeve, title, artist, favourite and overflow on the trailing edge | mirrored for RTL, same sizes |
| Scrubber | a thin track near the foot, times under it, no thumb | the same, plus the source badge Apple has no need for |
| Transport | none on the screen | none |

The one place we deliberately differ: **the words are right-aligned and the whole layout is
mirrored**, because Arabic reads right to left and Apple's left alignment would put the ragged
edge on the wrong side. Everything else is Apple's, including the sizes.

## The active line is the whole point

The column is four tiers, and the gradient between them is what makes one line win:

- **Active**: 34/700 in white, with a soft shadow so it holds over a light sleeve, 30dp of air
  beneath it.
- **Adjacent**: 26/600 at 44%, readable enough to see where the song is going.
- **Distant**: 25/500 at 26% and then 15% with a 0.7dp blur, which reads as depth of field
  rather than as disabled text.

The word-by-word fill is the other half. Sung words are full white, the words still to come sit
at 46%, so a line in progress looks like a line in progress and not like a rendering fault. That
is why the provider layer cares about WORD-level sheets at all.

## The background is the sleeve, and it is dark on purpose

The sleeve is blurred at 58dp, pushed to 2.9 saturation, pulled to 55% brightness, and then
veiled: darker at the top for the status icons, a floor at the foot, and a radial vignette in the
corners. The mid-screen backdrop measures **L 0.049-0.056**, against **L 0.058** sampled from
Apple's own capture, so the room is the same darkness and the words are what carries the screen.

The first version of this screen had the wash at L 0.29-0.46, which is why the owner asked
"wont the background be too bright?" on seeing it. A bright wash forces every text tier up and
flattens the hierarchy: with a dark room the active line can be pure white and still the only
thing that wins.

## Contrast, measured against the local backdrop

Every tier was measured on the render, in relative luminance, against the background pixels
immediately beside it rather than against one average.

| Tier | Text | Local background | Ratio | Apple's own capture |
| --- | --- | --- | --- | --- |
| Active | 34/700, white | 0.056 | **9.95:1** | 9.6:1 |
| Adjacent | 26/600 at 55% | 0.050 | **4.6:1** | 3.9:1 |
| Next | 26/600 at 37% | 0.045 | **3.0:1** | 1.7:1 |
| Distant | 25/500 at 22% + 0.7dp blur | 0.039 | **1.9:1** | 1.2-1.5:1 |
| Pending words in the active line | white at 52% | 0.056 | **3.9:1** | — |
| Header title | 18/700 | 0.030 | **13.1:1** | — |
| Source badge | 11.5/500 at 62% | 0.015 | **10.3:1** | — |
| Times | 11.5 at 66% | 0.009 | **5.6:1** | — |

Every tier that carries meaning clears 3:1, which is the AA threshold for text this size. The
one exception is deliberate and named: the blurred distant tier sits at 1.9:1 because it is
depth of field rather than content, and it is still brighter than Apple's own equivalent at
1.2-1.5:1. If a future palette makes the sleeve darker still, these opacities go up rather than
the background going up: the background is the thing that must not move.

## Decisions

- **The sleeve is in the header, not above the words.** At 60dp beside the title it identifies
  the track without taking a third of the screen from the lyrics, and it matches Apple, whose
  lyrics view is entered from the player that was already showing the artwork large.
- **The words run under the scrubber.** The column is masked at the bottom edge rather than
  stopping above the controls, so the last lines fade out instead of ending in a straight cut.
- **The scrubber has no thumb and no transport.** A thumb invites a drag that the lyric scroll
  then has to argue with; Apple's own screen draws a bare track. Dragging still works, and it
  pauses the self-scroll for four seconds before resuming.
- **The badge names the source.** Ten providers feed this screen, two of them require a link
  back where their data is shown, and the user cannot judge wrong words without knowing where
  they came from. It is 11.5/500 at 62% white, quiet enough not to compete with a lyric line.
- **A line is a seek target.** Tapping a line moves playback to that line's timestamp, so the
  words, the scrubber and the audio are one control with three faces.
- **No lyrics is stated, not implied.** A track with no sheet shows one line saying so with the
  badge reading `لا توجد كلمات`, and the row that opens the sources. An empty column teaches
  the user the feature is broken.

## The three states

All three are the same room: the sleeve, the scrim, the header and the scrubber never move, so
opening lyrics on a track that has none is not a different screen, just a quieter one.

| State | What is on screen | Render |
| --- | --- | --- |
| Words | the column, the badge naming the provider, the scrubber | `46-lyrics.png` |
| Loading | a 40dp ring where the column would be, no badge, the scrubber at 0 | `16b-lyrics-loading.png` (harness) |
| No words | one line saying so, the badge reading `لا توجد كلمات` and opening the source list | `16c-lyrics-empty.png` (harness) |

The ring is only for the first fetch of an item: a cache hit or a provider miss lands in the
same second, and a spinner that resolves to nothing teaches the user the feature is broken.
The badge is the only control in the empty state, and it opens `credits`, which lists every
provider the app asks.

## Where it is reached from

The lyrics button in the player opens this screen (`nav.navigate("lyrics")`). The old sheet
([`15-sheet-lyrics.md`](15-sheet-lyrics.md)) is retired and its route is gone: for a while the
button still pointed at the sheet, which is why the screen existed and nobody ever saw it.

A file on the phone is matched by the player's media id, so an untagged file whose title is a
machine id still finds its own row. A stream has no row, so the lookup goes to the provider
chain by title, artist and length, which is what the chain is keyed by anyway.

## RTL

- The header mirrors: sleeve at the right, title and artist to its left, the two glass buttons at
  the left edge.
- The column is right-aligned, and the mask is symmetric so nothing depends on direction.
- The scrubber fills from the right. Elapsed sits at the right end and total at the left, which
  keeps the two numbers summing to the track length as the fill grows.
- The source badge sits at the left (trailing) edge, next to the times rather than under the
  words.
- The word-by-word fill runs in reading order, so in Arabic the first word to light up is the
  rightmost one.
- Latin provider names (`LRCLIB`, `lrc.red`) stay in an LTR isolate inside the badge.
