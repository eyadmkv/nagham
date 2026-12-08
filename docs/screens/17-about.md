# About — عن التطبيق

Who made it, what version it is, what it owes other people, and the one file the app writes
about itself. Reached from Settings → عن التطبيق, pushed, with a back chevron and no bottom
navigation.

Renders: `../../mockups/screens/33-about.png` (About), `../../mockups/screens/34-credits.png`
(credits). Sources: `../../mockups/source/screens/33-about.html`, `34-credits.html`.

## About, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Back row | 44dp | back chevron at the trailing edge in RTL (points right), title عن التطبيق 17/600 |
| Identity block | 112dp | wordmark نغم at 34/700 centred; tagline مشغّل موسيقى لملفاتك 12.5 `on-surface-variant`; صنع في ملوي المنيا 11.5 at 85% |
| Section head | 28dp | 12/600 `on-surface-variant` |
| Row | 48dp | label 14.5, value 13.5 `on-surface-variant`, chevron 15 or an external-link glyph 17 |
| Group | — | 12dp radius, 16dp margins, hairlines inset to the text edge |

Four groups, six rows: المطوّر (اياد محمد, external), التطبيق (الإصدار, سجل الانهيار),
الترخيص (رخصة GPL-3.0, الشيفرة المصدرية), التراخيص (شكر وتقدير, value ١١).

## Identity block

- The wordmark is نغم set in the app's own type at 34/700, not an image and not a logo mark.
  There is no invented icon.
- **صنع في ملوي المنيا** is the owner's own wording, the same line he uses on Tessera. It is
  not translated into a city name in English; the English string is "Made in Mallawi, Minya".
- The version is not in the identity block. It is a row, so it can carry the build number
  without crowding the wordmark.

## The rows

- **اياد محمد** opens `https://eyadmkv.vercel.app` in the browser through a Custom Tab. The
  external-link glyph, not a chevron, because it leaves the app.
- **الإصدار** is not tappable. Value is `١٫٠٫٠ · بنية ١٢`, built from `BuildConfig.VERSION_NAME`
  and `VERSION_CODE`; the digits follow the number setting like every other number.
- **سجل الانهيار** states what is there. With no crash: value لا يوجد, not tappable. With a
  crash: value is the crash's local time, and the row opens the viewer.
- **رخصة GPL-3.0** opens the bundled licence text, scrolled to the top, in the app's reading
  type at 14/1.6. The string keeps `GPL-3.0` in an LTR isolate inside the Arabic line.
- **الشيفرة المصدرية** opens `https://github.com/eyadmkv/nagham` in a Custom Tab. GPL-3.0
  section 6 is satisfied by pointing at the exact source of the running build; the release
  notes carry the same link with the tag.
- **شكر وتقدير** pushes the credits screen. The value ١١ is the count of credited items.

## The crash log

The specification lives in `../ARCHITECTURE.md` (the crash path) and `../TESTING.md` (the
tests). What About adds:

1. **Row value.** `لا يوجد` when `cacheDir/share/last-crash.txt` is absent or empty; otherwise
   the crash time in the user's locale format.
2. **Viewer.** A pushed screen, monospace 12/1.5, horizontally scrollable, with the header
   line (version name, version code, manufacturer, model, Android level, timestamp) at the top
   and the trace below. Read-only, no editing.
3. **Share.** One action in the viewer's top bar: `إرسال سجل الانهيار`. It shares the file
   through `${applicationId}.fileprovider` with `text/plain`, subject "Nagham crash log".
   Nothing is uploaded: there is no crash service, and the app makes no network call on this
   path.
4. **Clearing.** The viewer's overflow has `مسح السجل`, which deletes the file after a
   confirmation sheet. This is the only way the file goes away other than the next crash
   overwriting it.

## Credits — شكر وتقدير

| Group | Item | Licence | Link |
| --- | --- | --- | --- |
| كود | Metrolist | GPL-3.0 | `github.com/MetrolistGroup/Metrolist` |
| كود | BitChord | GPL-3.0 | `github.com/kushagrasinghx/BitChord` |
| كود | Lucide | ISC | `lucide.dev` |
| الكلمات | am-lyrics · binimum | MPL-2.0 | `github.com/binimum/am-lyrics` |
| الكلمات | lrc.red | terms of service | `lrc.red` |
| الخطوط | Cairo, Readex Pro, IBM Plex Sans Arabic, Almarai, Alexandria, Noto Kufi Arabic | SIL OFL 1.1 each | `fonts.google.com` |

Each row carries the licence as its value, in Latin, so it is legible in both locales and
matches the licence file. Rows with a link carry the external-link glyph.

- **Metrolist and BitChord are credited as references, not as code in the build.** No file of
  either is copied or translated: Nagham is Kotlin and Compose, both are Kotlin and Compose,
  and what was taken is decisions, which needs no licence. They are named because the owner
  asked for the credit and because a reader deserves to know where the thinking came from.
- **am-lyrics** is the same: MPL-2.0 attaches to its files, and none of its files are here.
- **Lucide** is the icon set the app ships, so its ISC notice is an obligation, and the full
  text is bundled.
- **lrc.red** is a service, not code: its condition is credit and a link back wherever its
  data appears, which this screen and the lyrics sheet both do.
- **innertubex** (GPL-3.0) joins this list with its pinned version the day the streaming phase
  ships, per `../RELEASING.md`. It is not in the list before it is in the build.

## States

1. **Default.** No crash: the render.
2. **Crash present.** سجل الانهيار carries the time and is tappable.
3. **Licence text.** Pushed, monospace-free, 14/1.6, section headings at 16/700, the whole
   GPL-3.0 text bundled as an asset (about 35 KB) so it reads with no network.
4. **English.** The layout mirrors to LTR. The wordmark stays نغم, because that is the app's
   name; the tagline becomes "A player for your own music". Licence names, family names and
   links stay Latin.
5. **Long values.** A long version string truncates with an ellipsis rather than wrapping.

## RTL and numerals

- The back chevron points right and sits at the right edge. The external-link glyph is not
  mirrored: it marks "this opens elsewhere", not a direction of travel, and an up-left arrow
  reads as neither. Chevrons are the only arrows on this screen that mirror.
- Version, build and the credit count are Arabic-Indic under the default setting; the licence
  names (`GPL-3.0`, `MPL-2.0`, `ISC`, `OFL 1.1`) are Latin always, in an LTR isolate.
- Font family names are Latin and stay LTR; each row is a bidi isolate so the row never
  reorders.

## Acceptance

- Matches `33-about.png` and `34-credits.png` within 2dp.
- The source link resolves to `github.com/eyadmkv/nagham` and the release notes carry the same
  URL with the release tag.
- Every credited item has its licence and its link on screen.
- The crash row is accurate after a cold start: no file means لا يوجد.
- The share action produces a readable text file and opens no socket (`TESTING.md`).
- No glyph is a Unicode character: the chevrons and the external arrow are vectors.
