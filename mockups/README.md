# Mockups

The screens, the source that draws them, the assets they need, and every image this project has
produced, compared or worked from. Nothing is kept only in a chat: if a screen was rendered, a
comparison was made, or a reference was captured from another app, it is here with a name and a
line saying what it is.

The owner's instruction, 9 December 2026: "KEEP THE IMAGES IN THE MOCKUPS".

| Path | What it is |
| --- | --- |
| `screens/` | Renders at 1080×2340 (360×780dp at 3×): `NN-name.png` warm, `NN-name-b.png` cool, `NN-name-solid.png` with dynamic colour off, plus `00-overview.png` |
| `sheets/` | Contact sheets, comparisons and iteration crops, each named for the question it answers |
| `references/` | Real captures of other apps, each folder with a `NOTES.md` giving its source and date |
| `source/` | The generator: `screens/*.html` (one partial per screen), `base.css` (every design token and M3 component), `parts.py` (status bar, gesture bar, navigation bar), `build.py`, `render.py`, `scheme.py` |
| `store/` | The Play Store deck: the `app-store-screenshots` editor, its project JSON, the screens it places, and the exported 1080×1920 set under `store/export/`. See `store/README.md` for where the screens came from. |
| `../fastlane/metadata/android/ar/images/` | The same seven store PNGs at the path Play's fastlane tooling reads, byte-identical to `store/export/android-phone/1080x1920/ar/`, plus the 512×512 listing icon. Play reads that path and nothing else, so it is the one image folder outside `mockups/`; the README shows the set from there. |
| `art/` | Album artwork used in the mockups, at 900px |
| `fonts/` | Cairo (variable) and Inter |
| `icons/` | The Lucide SVGs the screens draw from |

## Rebuilding

```
cd mockups/source
python3 build.py     # expands the partials into source/build/*.html
python3 render.py    # renders each to mockups/screens/*.png at 1080x2340
```

Needs Python 3 and a headless Chrome. `build/` is generated and not committed.

## Palette

`scheme.py` builds a full M3 dark scheme from one wallpaper seed in OKLab, at the standard
tone targets. `base.css` holds the warm scheme (seed `#C98A3C`) in `:root` and the cool one
(seed `#3D6FE0`) under `.screen.scheme-b`; `build.py` writes the `-b` variants with that
class. Regenerating with a different seed and re-rendering is how a wallpaper is previewed.

Values in `DESIGN.md` are the values in these files; the mockups are the reference
implementation.

## sheets/

Each sheet exists to answer one question, usually "which of these two is right". They are kept
because the answer is only legible next to the alternative.

### The set of screens, as it grew

| File | What it shows |
| --- | --- |
| `new-a.png` | contact sheet: 41-search, 42-album, 43-artist, 44-playlist, 45-queue |
| `new-b.png` | contact sheet: 46-lyrics, 47-downloads, 48-account, 49-radio |
| `rev1.png` | review pass over the new screens, first sheet |
| `rev2.png` | review pass over the new screens, second sheet |
| `home-devices.png` | the Home layout on three different devices |

### Layout and chrome decisions

| File | What it shows |
| --- | --- |
| `ba-home.png` | Home, before and after |
| `ba-library.png` | Library, before and after |
| `ba-settings.png` | Settings, before and after |
| `np-ba.png` | Now Playing and Home, before and after the redesign pass |
| `np-cmp.png` | our Now Playing beside the YouTube Music (Apr 2026), Spotify (Jan 2026) and Apple Music (iOS 26.4) captures |
| `np-colour.png` | four chrome options for the player: current charcoal and gold, neutral chrome with a cover accent, colour in the wash and progress only, pure monochrome |
| `np-footer.png` | Now Playing footer crop: scrubber, times and transport at 1:1 |
| `home-rest-check.png` | Home at rest, the bottom of the screen: mini player and nav bar |
| `pal-sheet.png` | the palette list in Settings, and the custom colour guard |
| `pal-ui.png` | the palette chooser, نغم اختيار الألوان |
| `about-pair.png` | the About screen and the Credits screen, the pair sent for review |
| `about-final.png` | the About screen in its settled state |
| `acc2.png` | the Account screen with the no-account notice, after monetisation was removed |
| `no-monetisation.png` | Account and Radio after the premium direction was dropped |
| `q45.png` | the queue screen crop: three tracks, the playing one marked |

### The nav bar

| File | What it shows |
| --- | --- |
| `nav-check.png` | the bar checked on Home, collapsed and expanded, and at two translucency levels |
| `nav-states.png` | the bar itself, expanded with all four items |
| `nav-translucency.png` | Settings with transparency on and off |
| `nav-icons.png` | the icon-only bar on three screens, after the labels were removed |
| `legacy-nav.png` | Home and Library in the earlier layout, for comparison |
| `fix-check.png` | Home at rest with the text ending above the stack, and Settings with transparency on and off |
| `fix2.png` | the queue, lyrics and downloads screens after the nav fixes |

### The lyrics screen, iteration by iteration

| File | What it shows |
| --- | --- |
| `lyr1.png` | lyrics screen, first rebuild of 9 December |
| `lyr2.png` | second rebuild, still an interpretation rather than Apple's composition; rejected |
| `lyr3-top.png`, `lyr3-small.png`, `lyr3-bot.png` | detail crops of the third rebuild: header, whole screen, bottom |
| `lyr3-times.png` | the scrubber times of the third rebuild |
| `lyr4-top.png`, `lyr4-small.png`, `lyr4-bot.png` | the same three crops after the wash was darkened to Apple's level |
| `times-check.png` | the scrubber times after the darkening: elapsed right, remaining left, summing to the track length |
| `lyrics-vs-apple.png` | our lyrics screen beside the iOS 26 capture it was matched against |
| `credits-crop.png` | the credits list, where every lyrics provider is named |
| `np-wash-c2.png` … `np-wash-c4.png`, `np-wash-p1.png` … `np-wash-p6.png` | nine Now Playing renders from the run that picked the wash: the C series and the P series |

### The search screen

| File | What it shows |
| --- | --- |
| `search.png` | the three states that were built: the recents with the source switch, the results with the five filters, and a row's overflow sheet |

The structure and the row metrics are the reference build's (BitChord's search screen and its
`SearchField`, `PillSegmentedControl` and `SongRow`); the deliberate differences are listed at
the top of `../docs/screens/07-search.md`.

### Another app, for comparison

| File | What it shows |
| --- | --- |
| `bc-vs-ours.png` | BitChord's player beside ours |

## references/

These are not ours. They are what was measured, and each folder carries a `NOTES.md` with the
source and the date, because a capture without its source cannot be checked later.

| Folder | What is in it |
| --- | --- |
| `apple-music/` | real captures of Apple Music's lyrics view on iOS 26, plus the macOS view and an iOS 16/17 one |
| `bitchord/` | captures of BitChord, the app the design and lyrics work was studied against |
| `browser/` | pages captured from the cloud browser during that study: BitChord's site and the r/AppleMusic thread on the new lyrics |

## The rules these follow

- A render is committed with the change that produced it, not batched later.
- A sheet is named for the comparison it makes, so it can be found without opening it.
- A reference keeps its original filename and carries its source and date. Nothing of ours is
  presented as a reference, and nothing of another app's is presented as ours.
- Screens stay at 3×. The whole point is to judge them at phone resolution.
