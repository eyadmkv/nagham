# Play Store screenshots

The deck, the editor that renders it, and the exported set. Seven screens, Arabic, Android
phone, 1080×1920.

| Path | What it is |
| --- | --- |
| `app-store-screenshots.json` | the deck: copy, layout, theme, and which screen goes on which slide |
| `public/screenshots/android/phone/ar/` | the app screens the deck places, one file per slide |
| `public/app-icon.png` | the Play icon, copied from `app/src/main/ic_launcher-playstore.png` |
| `export/android-phone/1080x1920/ar/` | the exported set, ready to upload, in order |
| `src/`, `public/frames/` | the editor itself: the `app-store-screenshots` skill's template, copied in from `skills/app-store-screenshots/` |

The editor is a build tool, not part of the app: nothing here is in the Gradle tree, and nothing
here ships in the APK. `node_modules/` and `.next/` are gitignored.

## Where the screens come from

They are `mockups/screens/*.png` — the 1080×2340 renders this repository already treats as the
reference implementation of its screens (`docs/TESTING.md` §2 compares the Compose screens
against them). They are **not device captures**: the machine that produced this deck had no
Android SDK, no emulator and no phone attached, so a capture from a running build was not
possible here. To swap in real captures, capture the same seven screens, drop them over the
files in `public/screenshots/android/phone/ar/` under the same names, and re-export.

| Slide | Screen | Source render |
| --- | --- | --- |
| 01 | Home | `mockups/screens/39-home-editorial.png` |
| 02 | Now Playing | `mockups/screens/04-now-playing.png` |
| 03 | Lyrics | `mockups/screens/46-lyrics.png` |
| 04 | Library | `mockups/screens/31-library-after.png` |
| 05 | Search | `mockups/screens/41-search.png` |
| 06 | Folders | `mockups/screens/06-folders.png` |
| 07 | end card | no screen; the Play icon and the app name |

## The copy

Arabic, Modern Standard with Egyptian phrasing, no exclamation marks, per `docs/COPY.md`.

| # | Kicker | Headline | Gloss |
| --- | --- | --- | --- |
| 01 | نغم · مشغّل موسيقى | موسيقاك / على جهازك | your music, on your device |
| 02 | المشغّل | شاشة مشغّل كاملة / بلون خلفيتك | a full player screen, in your wallpaper's colour |
| 03 | الكلمات | الكلمات بتمشي / مع الأغنية | the lyrics move with the song |
| 04 | المكتبة | أغانيك وألبوماتك / وفنانينك في مكان واحد | your songs, albums and artists in one place |
| 05 | البحث | دوّر بالعربي / من غير تشكيل | search in Arabic, without the diacritics |
| 06 | المجلدات | مجلداتك زي ما هي / على الجهاز | your folders as they are on the device |
| 07 | نغم · Nagham | من غير حساب / ولا رفع ولا سحابة | no account, no upload, no cloud |

Every claim is one the app makes in `README.md`: the library is read from the device through
MediaStore and nothing is uploaded, the player takes its colour from the wallpaper, lyrics come
from LRCLIB and the others, search ignores diacritics, folders are grouped from the file paths.

## Regenerating

```
cd mockups/store
npm install
npx next build
npx next start -p 3111     # then open http://localhost:3111 and press "Export bundle"
```

The export writes `android/android/1080x1920/ar/NN-<layout>.png` inside the zip. The files in
`export/android-phone/1080x1920/ar/` are exactly those, renamed to the screen they show.

One local change to the template: `src/lib/constants.ts` carries a `nagham` theme (charcoal
`#151311`, cream `#E4E2E0`, gold `#F5B975`) taken from `mockups/source/base.css`, so the slides
are set in the app's own palette rather than a stock one. Captions are set in Cairo, imported
through the editor's font importer (`public/fonts/imported/Cairo.ttf`).
