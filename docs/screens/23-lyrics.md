# Lyrics

Renders: `../../mockups/screens/46-lyrics.png`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent, over the wash |
| Header | 52dp | close chevron at the leading edge, the source badge centred, overflow at the trailing edge |
| Track line | 48dp | the sleeve at 38dp, title 14/700, artist 11, and a level meter at the trailing edge |
| Lyric column | fills the rest | 9 to 11 lines, the active one at 23/700 in `primary`, masked to dissolve at both edges |
| Scrubber | 44dp | 4dp track with a 12dp handle, elapsed right and remaining left |
| Transport | 60dp | shuffle, previous, 52dp play, next, repeat |

## The composition, and why it is this one

Apple Music, Spotify and YouTube Music all do the same three things, and the first version of
this screen did none of them: the words fill the screen, one line is unambiguously the line, and
the background belongs to the track. What each does differently is the hierarchy around the
active line, and the useful detail is that **none of them leaves the surrounding lines at a
uniform low opacity.** Apple keeps the neighbouring lines readable and pushes the ones further
out of focus, which is the depth-of-field trick: you can read where you are and where you are
going, and the eye still lands on one line.

So the column is three tiers, not two:

| Tier | Type | Treatment |
| --- | --- | --- |
| Active | 23/700, `primary` | full opacity, a soft glow of the accent behind it, 20dp of air below |
| Adjacent | 17/600, `on-surface` | 58% opacity, fully legible |
| Distant | 16/500 | 30% opacity and a 0.5px blur, which reads as depth rather than as disabled text |

The sleeve itself is the background, at 42% under a 72dp blur, over two radial glows derived
from it: the warm tone at the top, the sleeve's deeper tone at the foot. That is the same rule as
the player wash, so the lyrics screen and the player belong to the same track rather than to a
flat surface with text on it. A vertical veil darkens the top for the status icons and settles
into `surface` at the bottom so the transport has a floor.

## The scrubber is the lyric clock

The progress bar sits directly under the words it moves, not at the foot of the screen, and it
is the only control between the lyrics and the transport. Two consequences, both deliberate:

- **A line is a seek target.** Tapping a line moves playback to that line's timestamp. The
  scrubber, the active line and the audio are one control with three faces.
- **The column scrolls itself, and a drag pauses the follow** for four seconds before it
  resumes, so reading ahead is possible without fighting the track.

## Decisions

- **The sleeve shrinks into the header** as it does when the player opens, at 38dp beside the
  title, rather than sitting large above the words. It keeps the identity of the track without
  taking a third of the screen from the lyrics.
- **The source is stated.** "الكلمات من الوسوم" means the words came from the file's own tags.
  A screen that silently shows nothing when a file has no lyrics teaches the user the feature is
  broken; when a file has none, the column is replaced by one line saying so and the row that
  points at the lyrics service.
- **The edges dissolve rather than clip.** A mask fades the first and last 13% of the column, so
  a half line never appears cut, which is the same rule the list follows under the pill nav.
- **Word-level highlighting is drawn, not animated in this render.** Each word is a span whose
  opacity rises as it is sung; the still shows the whole line lit because it is the active line.

## RTL

Lines are centred, so the layout needs no mirroring at all; the active line grows symmetrically.
Elapsed sits at the right and remaining at the left and the two always sum to the track length.
The scrubber fills from the right. Latin transliterations inside an Arabic line are bidi-isolated
so a mixed line cannot reorder. The transport mirrors: previous on the right, next on the left.
