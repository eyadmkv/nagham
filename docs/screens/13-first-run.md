# First run

The grant-access screen. It is the first thing anyone sees, so it carries the app's promise
before it asks for anything, and it asks for exactly one thing: permission to read audio files.

Render: `../../mockups/screens/13-first-run.png` (warm), `13-first-run-b.png` (cool).
Source: `../../mockups/source/screens/13-first-run.html`.

## Layout, top to bottom

| Region | Height | Content |
| --- | --- | --- |
| Status bar | 26dp | transparent |
| Brand | ~140dp | the wordmark نغم at 54px in Cairo 700, then the line "موسيقاك، من غير نت." at 14 in `on-surface-variant` |
| Promise list | 3 × 56dp | a filled dot, a bold claim at 14/600, and its qualifier at 11 in `on-surface-variant` |
| Spacer | flexible | pushes the actions to the bottom |
| Primary action | 48dp | filled pill, check glyph, "اسمح بالوصول للموسيقى" |
| Secondary action | 40dp | text button "اختيار مجلدات محددة" |
| Footer note | ~34dp | "يمكنك سحب الصلاحية في أي وقت من إعدادات النظام." at 10.5, `on-surface-variant` |
| Gesture bar | 22dp | no navigation bar: there is nowhere to go yet |

## The three claims

1. نغم يقرأ الملفات الصوتية الموجودة على جهازك. / الأغاني والألبومات والقوائم كما هي.
2. بلا حساب وبلا إنترنت. / لا تسجيل دخول، ولا يُرسَل شيء إلى أي مكان.
3. يحتاج صلاحية قراءة الصوتيات فقط. / ليجد موسيقاك ويشغّلها.

Each claim is a benefit followed by its limit. The third exists so the permission request is
not a surprise: the button that follows asks for it, and the screen has already said what it
is for and what it is not.

## States

- **Before the grant.** This screen. The primary action requests `READ_MEDIA_AUDIO` on
  Android 13+ and the storage permission below that.
- **Granted, library empty.** The same layout with the promise list replaced by one line,
  "لم نجد موسيقى في المجلدات المعتادة", plus a second action to choose folders. Not a new
  screen: the user has already seen this one, and re-using it keeps the first minute coherent.
- **Granted, library found.** A brief scan line replaces the actions ("نقرأ ٢٤٧ أغنية…") and
  the screen leaves for Home on its own.
- **Denied.** The primary action becomes "فتح إعدادات النظام" and the footer explains that
  access is needed for anything to appear.

## Copy rules

The screen is Modern Standard Arabic in the `ar` locale and Egyptian colloquial in `ar-EG`.
Both are written, not machine-converted; the earlier mockup mixed the two dialects on one
screen, which is why the copy was rewritten. Nothing here promises a feature that is not in
v1: no accounts, no streaming, no cloud.

## Planned, not in this render

With two sources (see `../specs/sources.md`) this screen gains one decision: continue with the
device library only, or connect YouTube Music as a second source. The promise list is
unchanged, because the local promise is still the first promise.
