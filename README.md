# نغم · Nagham

A music player for Android that plays the files already on your phone. No account, no
streaming, no network library. You point it at your storage, it reads what is there, and
it plays.

The whole app is built on Material You: the colour comes from the device wallpaper, so
Nagham takes on the phone's palette instead of forcing its own.

## What it is

- **Local only.** The library is whatever MediaStore reports for audio on the device. The
  app works in airplane mode, forever, with no sign-in screen anywhere.
- **Material You.** Dynamic colour from the wallpaper, tonal surfaces, M3 component shapes
  and motion. The type, the hairlines and the small artwork radius are Nagham's, so it does
  not read as stock Material.
- **Arabic first.** RTL layout, Arabic-Indic numerals, Cairo type. The transport mirrors in
  RTL: previous on the right, next on the left, progress filling from the right.
- **Seven screens.** Home (استمع), Library (المكتبة), Album, Now Playing, Queue, Folders,
  Search.

## Status

Design stage. The seven screens exist as pixel-accurate mockups in `mockups/screens/` and
are waiting on sign-off. Nothing is implemented until the look is approved, and the build
then follows the mockups 1:1 rather than drifting from them.

## Repo map

| Path | What it is |
| --- | --- |
| `DESIGN_BRIEF.md` | What Nagham is meant to feel like, and the rules that keep it there |
| `DESIGN.md` | The M3 system in full: colour roles for both schemes, type, shape, spacing, motion |
| `ARCHITECTURE.md` | Compose, MVVM, MediaStore scanning, playback, storage, offline behaviour |
| `ROADMAP.md` | The build in four phases |
| `TESTING.md` | Unit, screenshot and device tests, and how CI compares builds to the mockups |
| `RELEASING.md` | Signing, versioning, Play prep, APK hosting |
| `COPY.md` | Every Arabic string in the app, plus the RTL rules |
| `mockups/screens/` | The seven renders at 1080×2340, plus the cool-palette variants and a contact sheet |
| `mockups/source/` | The HTML/CSS/partials and the Python that generates the palette and renders the screens |

## Stack

Kotlin, Jetpack Compose, Material 3 (dynamic colour), Media3 / ExoPlayer, Room for
playlists and play history, MediaStore as the source of truth for the library. Min SDK 26,
target the current SDK.

## Mockups

The screens are built as HTML at 360×780dp and rendered at 3× to 1080×2340 through headless
Chrome, so the type and spacing sit on the same grid a Compose layout will.

```
cd mockups/source
python3 build.py     # expands the partials into build/*.html
python3 render.py    # renders every screen to mockups/screens/*.png
```

`scheme.py` generates the full M3 tonal palette from a single wallpaper seed colour in
OKLab, so any wallpaper can be dropped in and the screens re-rendered. The two schemes
committed here are a warm seed (`#C98A3C`, the default) and a cool one (`#3D6FE0`), which
is what the `-b` renders use.

Album art in `mockups/art/` is real Egyptian release artwork, used so the mockups
show the app with believable content. It is not shipped in the app and carries no licence
from this repo.

## Licence

MIT, see `LICENSE`.
