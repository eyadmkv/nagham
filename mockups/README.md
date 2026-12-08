# Mockups

The seven screens, the source that draws them, and the assets they need.

| Path | What it is |
| --- | --- |
| `screens/` | Renders at 1080×2340 (360×780dp at 3×): `NN-name.png` warm, `NN-name-b.png` cool, plus `00-overview.png` |
| `source/` | The generator: `screens/*.html` (one partial per screen), `base.css` (every design token and M3 component), `parts.py` (status bar, gesture bar, navigation bar), `build.py`, `render.py`, `scheme.py` |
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
