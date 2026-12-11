# Screen documentation

One file per screen, written so the screen can be built from the file without opening the
mockup. Where a file and a render disagree, the render is right and the file gets fixed.

| Screen | File | Render |
| --- | --- | --- |
| Home — استمع | [01-home.md](01-home.md) | `../../mockups/screens/01-home.png` |
| Library — المكتبة | [02-library.md](02-library.md) | `../../mockups/screens/02-library.png` |
| Album | [03-album.md](03-album.md) | `../../mockups/screens/03-album.png` |
| Now Playing | [04-now-playing.md](04-now-playing.md) | `../../mockups/screens/04-now-playing.png` |
| Queue — قائمة الانتظار | [05-queue.md](05-queue.md) | `../../mockups/screens/05-queue.png` |
| Folders — المجلدات | [06-folders.md](06-folders.md) | `../../mockups/screens/06-folders.png` |
| Search — البحث | [07-search.md](07-search.md) | `../../mockups/screens/55-search-recents.png`, `56-search-results.png`, `57-search-row-sheet.png` |
| Settings — الإعدادات | [08-settings.md](08-settings.md) | `../../mockups/screens/08-settings.png`, `08-settings-en.png` |
| Artist | [09-artist.md](09-artist.md) | `../../mockups/screens/09-artist.png` |
| Playlist detail | [10-playlist.md](10-playlist.md) | `../../mockups/screens/10-playlist.png` |
| Playlist create (sheet) | [11-playlist-create.md](11-playlist-create.md) | `../../mockups/screens/11-playlist-create.png` |
| Folder contents | [12-folder-contents.md](12-folder-contents.md) | `../../mockups/screens/12-folder-contents.png` |
| First run | [13-first-run.md](13-first-run.md) | `../../mockups/screens/13-first-run.png` |
| Add to playlist (sheet) | [14-sheet-add-to-playlist.md](14-sheet-add-to-playlist.md) | `../../mockups/screens/14-sheet-add-to-playlist.png` |
| Lyrics (sheet) | [15-sheet-lyrics.md](15-sheet-lyrics.md) | `../../mockups/screens/15-sheet-lyrics.png` |
| Lyrics (player panel) | [23-lyrics.md](23-lyrics.md) | `../../mockups/screens/61-lyrics-player-real.png` |
| Sleep timer (sheet) | [16-sheet-timer.md](16-sheet-timer.md) | `../../mockups/screens/16-sheet-timer.png` |
| About — عن التطبيق | [17-about.md](17-about.md) | `../../mockups/screens/33-about.png`, `34-credits.png` |

Each file follows the same shape: layout with measurements, components and their M3 roles,
every state, interactions with thresholds, RTL and numerals, motion, the strings it uses, and
an acceptance list.

The system the files refer to is in [`../DESIGN.md`](../DESIGN.md): colour roles, type scale,
shape, spacing, translucency, and the motion and gesture specs. Screens do not restate it;
they say which parts of it they use.

Renders exist in two palettes: the warm default (`01-home.png`) and the cool wallpaper
scheme (`01-home-b.png`). Every screen has both, which is how the dynamic-colour rule is
checked: anything that does not re-theme is a bug.

A contact sheet of the first seven in the warm scheme is at
`../../mockups/screens/00-overview.png`; it is regenerated when the set grows.

The settled set, in the conventions the conventions pass established, is specified in
`18-search.md` through `26-radio.md`: search, album, artist, playlist, queue, lyrics,
downloads, account, and radio with autoplay. Their renders are `41-search.png`
through `49-radio.png`, and they carry the floating pill navigation, the 12dp grouped lists and
the type scale as DESIGN sections 17 to 19 set them.
