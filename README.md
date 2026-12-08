# نغم · Nagham

A music player for Android that plays the files already on your phone. No account, no
streaming, no network library.

<img src="mockups/screens/04-now-playing.png" width="300" alt="Nagham, Now Playing">

Nagham reads the audio files on the device through MediaStore and treats them as the whole
product: your albums, your artists, your folders, your playlists. It takes its colour from
your wallpaper through Material You, lays out in Arabic right to left by default, and never
asks for an account or a connection. The transport mirrors in RTL, the numerals are
Arabic-Indic, and the type is Cairo.

## The screens

Seven screens, rendered at 1080×2340 from the same source, in two wallpaper palettes.

| | |
| --- | --- |
| <img src="mockups/screens/01-home.png" width="240"><br>**Home** — resume, recently played, most played | <img src="mockups/screens/02-library.png" width="240"><br>**Library** — tracks, albums, artists, folders |
| <img src="mockups/screens/03-album.png" width="240"><br>**Album** — artwork, facts, track list | <img src="mockups/screens/04-now-playing.png" width="240"><br>**Now Playing** — full-bleed art, mirrored transport |
| <img src="mockups/screens/05-queue.png" width="240"><br>**Queue** — frosted sheet, reorder, jump | <img src="mockups/screens/06-folders.png" width="240"><br>**Folders** — what the scan actually found |
| <img src="mockups/screens/07-search.png" width="240"><br>**Search** — as you type, grouped results | <img src="mockups/screens/00-overview.png" width="240"><br>**All seven** — contact sheet |

Every screen also exists in a cool palette (`01-home-b.png` and so on), which is how the
dynamic-colour rule gets checked: anything that does not re-theme is a bug.

## Stack

Kotlin, Jetpack Compose, Material 3 with dynamic colour, Media3 / ExoPlayer, Room for
playlists and history, MediaStore as the source of truth for the library. Min SDK 26. The
manifest asks for one permission beyond reading audio: `INTERNET`, for the update manifest
and, later, for streaming.

## Status

Design phase. The mockups are approved screen by screen and the build has not started; the
build follows the mockups rather than re-deciding them. Progress and phases are in
[ROADMAP.md](docs/ROADMAP.md).

## Languages

Three locales from the first commit: Modern Standard Arabic (`ar`), Egyptian Arabic
(`ar-EG`) and English (`en`). The app follows the system language, and Settings has a
picker. Every string lives in resources, so a fourth language is a translation pass.

## Repo map

| Path | What it is |
| --- | --- |
| [docs/PRD.md](docs/PRD.md) | Product requirements: who it is for, what is in v1 and what is not |
| [docs/DESIGN_BRIEF.md](docs/DESIGN_BRIEF.md) | What Nagham should feel like, and the rules that keep it there |
| [docs/DESIGN.md](docs/DESIGN.md) | The system: colour roles for both schemes, type, shape, spacing, translucency, motion, gestures |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Compose, MVVM, MediaStore scanning, playback, storage, offline behaviour |
| [docs/ROADMAP.md](docs/ROADMAP.md) | The build in four phases |
| [docs/TESTING.md](docs/TESTING.md) | Unit, screenshot and device tests, and the mockup comparison in CI |
| [docs/RELEASING.md](docs/RELEASING.md) | Signing, versioning, Play prep, distribution |
| [docs/COPY.md](docs/COPY.md) | Every string in three locales, with the RTL and LTR rules |
| [docs/screens/](docs/screens/) | One file per screen: layout, components, states, interactions, RTL, motion |
| [eyadmkv.vercel.app/nagham](https://eyadmkv.vercel.app/nagham) | The app page on the portfolio, built from these mockups |
| [mockups/README.md](mockups/README.md) | The index of every image in the repo: renders, comparison sheets, references |
| `mockups/screens/` | The renders at 1080×2340 |
| `mockups/sheets/` | Contact sheets, comparisons and iteration crops, each named for the question it answers |
| `mockups/references/` | Real captures of other apps, each folder with its source and date |
| `mockups/source/` | The generator: HTML partials, `base.css`, palette and render scripts |
| `mockups/art`, `mockups/fonts`, `mockups/icons` | The assets the mockups draw with |

## Rebuilding the mockups

The screens are HTML laid out at 360×780dp and rendered at 3× through headless Chrome, so
the type and spacing sit on the same grid a Compose layout will.

```
cd mockups/source
python3 build.py     # expands the partials into build/*.html
python3 render.py    # renders every screen to mockups/screens/*.png
```

`scheme.py` generates a full M3 dark palette from one wallpaper seed in OKLab, so any
wallpaper can be previewed by changing the seed and re-rendering. `base.css` holds every
design token and component style; the values there are the values in
[docs/DESIGN.md](docs/DESIGN.md).

## Licence

GPL-3.0. See [LICENSE](LICENSE). Nagham is copyleft from the first commit: anyone who gets a
build is entitled to the source of that build, and a modified Nagham stays GPL-3.0. The repo
is the source that satisfies it once a build is published.

Nagham is distributed as a signed APK, not through Play. The streaming phase makes it an
unofficial client of a Google service, which Play's intellectual-property policy does not
allow, and the app updates itself through its own gate. Details in
[RELEASING.md](docs/RELEASING.md).

## Credit

The YouTube Music phase (see [ROADMAP.md](docs/ROADMAP.md)) builds on the protocol work in
[Metrolist](https://github.com/MetrolistGroup/Metrolist), GPL-3.0, by the Metrolist
development team. Nagham is not affiliated with YouTube or Google.

Album artwork in `mockups/art/` is real Egyptian release artwork, used so the mockups show
the app with believable content. It is not part of the app and carries no licence from this
repository.
