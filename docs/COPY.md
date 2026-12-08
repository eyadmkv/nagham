# COPY.md

Every user-facing string in Nagham, and the rules that keep the Arabic correct.

Strings are Modern Standard Arabic with Egyptian phrasing where it reads more naturally.
Track, album and artist names come from the user's files and are never rewritten.

## Rules

1. **Arabic-Indic numerals everywhere.** ٠١٢٣٤٥٦٧٨٩. Tabular in every time, count and
   duration. Never Latin digits in the interface.
2. **Times are `م:ثث`** (minutes:seconds), zero-padded on the seconds: `٤:٠٥`, `١٢:٣٠`.
   Hours appear only past 60 minutes: `١:٠٤:٢٢`.
3. **Elapsed right, remaining left**, and they always sum to the track duration. Remaining
   is shown with a leading minus: `-٣:٢٢`.
4. **Transport mirrors.** In RTL: previous on the right, next on the left, skip glyphs
   mirrored, progress fills from the right. Same in the mini player.
5. **Bidi isolation.** Latin runs inside an Arabic line (`.m3u`, an English artist name, a
   file path) are wrapped in an LTR isolate so the line never reorders. Numbers are never
   wrapped in `dir="ltr"` on their own; a three-part flex row keeps their order.
6. **Ellipsis** is a single `…`, never three dots.
7. **Plurals.** Arabic has dual and plural forms; the app uses counted phrases rather than
   `%d` glued to a noun:
   - ١ أغنية · ٢ أغنية · ٣ أغانٍ · ١١ أغنية
   - ١ ألبوم · ٢ ألبومان · ٣ ألبومات
   - ١ مجلد · ٢ مجلدان · ٦ مجلدات
   - ١ تسجيل · ٣ تسجيلات
   - ١ حلقة · ١٨ حلقة
   - ١ نتيجة · ٤ نتائج
8. **Decimal and thousands separators:** `٫` for the decimal (٢٫٤), `٬` for thousands
   (٢٬٤٠٠).
9. **No exclamation marks, no "عزيزي المستخدم".** The app speaks plainly.
10. **Empty states say what is true and what to do**, in one line each.

## Screens

### Home — استمع
| String | Meaning / note |
| --- | --- |
| نغم | the wordmark, top of Home, in `primary` |
| استمع | "Listen", the page title |
| ٢٤٧ أغنية · ١٨ ألبومًا · ٢٫٤ جيجابايت | library summary under the title |
| تابع من حيث توقفت | "Continue where you stopped", continue card label |
| من | "from", before the album name in the continue card |
| شُغِّل مؤخرًا | "Recently played", shelf head |
| الأكثر استماعًا | "Most listened", shelf head |
| هذا الشهر | "This month", range label on the shelf |
| الكل | "All", shelf action |

### Library — المكتبة
| String | Meaning |
| --- | --- |
| المكتبة | "Library", page title |
| الكل · الأغاني · الألبومات · الفنانون · المجلدات · أُضيف حديثًا | filter chips: all, songs, albums, artists, folders, recently added |
| كل الأغاني | "All songs" list head |
| ٢٤٧ | track count badge in the songs chip |

### Album
| String | Meaning |
| --- | --- |
| تشغيل | "Play", the filled button |
| ٢٠١٧ · ١٠ أغانٍ · ٤٦ دقيقة | year · tracks · duration line |
| ١ ٢ ٣ … | track numbers, Arabic-Indic, tabular |

### Now Playing
| String | Meaning |
| --- | --- |
| يُشغَّل الآن | "Playing now", above the title |
| التالي | "Next", queue shortcut in the footer |
| الكلمات | "Lyrics", footer action |
| -٣:٢٢ | remaining time, left side, minus prefix |
| ٢:٠٤ | elapsed time, right side |

### Queue — قائمة الانتظار
| String | Meaning |
| --- | --- |
| قائمة الانتظار | "Queue", sheet title |
| ٣ من ٩ | position counter: track 3 of 9 |
| تعديل | "Edit", enters reorder/remove mode |
| تم | "Done", exits edit mode |
| يُشغَّل الآن | marker on the playing row |
| إزالة | "Remove", row action in edit mode |

### Folders — المجلدات
| String | Meaning |
| --- | --- |
| المجلدات | "Folders", page title |
| التخزين الداخلي | "Internal storage", root row |
| الموسيقى | "Music", a folder name from the device |
| ٦ مجلدات · ١٢٨ أغنية | folder counts |
| إعادة مسح المكتبة | "Rescan the library", the action |
| آخر مسح ١١:٠٤ مساءً · ٢٫٤ جيجابايت | "Last scan 11:04 pm · 2.4 GB" |
| جارٍ المسح… | "Scanning…", in-progress label |
| تم المسح · ٢٤٧ أغنية | "Scan finished · 247 tracks", result label |

### Search — البحث
| String | Meaning |
| --- | --- |
| البحث | "Search", page title and field placeholder |
| إلغاء | "Cancel", next to the field when it has content |
| أغانٍ · ألبومات · الفنانون · تسجيلات | result filter chips |
| ٤ نتائج | "4 results", result count |
| لا توجد نتائج | "No results", empty state title |
| جرّب اسم أغنية أو فنان أو ألبوم | "Try a song, artist or album name", empty state body |

### Settings — الإعدادات (phase 2)
| String | Meaning |
| --- | --- |
| الإعدادات | "Settings" |
| ترتيب المكتبة | "Library order" |
| استئناف من حيث توقفت | "Resume where you stopped", toggle |
| مجلدات المكتبة | "Library folders" |
| تصدير قائمة تشغيل | "Export a playlist" |
| استيراد قائمة تشغيل | "Import a playlist" |
| عن التطبيق | "About" |

The two m3u strings above are unconfirmed: the owner has been asked whether he wants playlist
import/export. They stay here so the answer is a one-line change, and they are not in the
committed mockup.

### About — عن التطبيق (phase 2)
| key | ar | ar-EG | en |
| --- | --- | --- | --- |
| about.title | عن التطبيق | عن التطبيق | About |
| about.tagline | مشغّل موسيقى لملفاتك | مشغّل موسيقى لملفاتك | A player for your own music |
| about.made | صنع في ملوي المنيا | صنع في ملوي المنيا | Made in Mallawi, Minya |
| about.developer | المطوّر | المطوّر | Developer |
| about.developer.name | اياد محمد | اياد محمد | Eyad Mohammed |
| about.app | التطبيق | التطبيق | App |
| about.version | الإصدار | الإصدار | Version |
| about.version.value | ١٫٠٫٠ · بنية ١٢ | ١٫٠٫٠ · بنية ١٢ | 1.0.0 · build 12 |
| about.crash | سجل الانهيار | سجل الكراش | Crash log |
| about.crash.none | لا يوجد | مفيش | None |
| about.crash.share | إرسال سجل الانهيار | ابعت سجل الكراش | Share crash log |
| about.crash.clear | مسح السجل | امسح السجل | Clear log |
| about.crash.subject | سجل انهيار نغم | سجل كراش نغم | Nagham crash log |
| about.licence | الترخيص | الترخيص | Licence |
| about.licence.gpl | رخصة GPL-3.0 | رخصة GPL-3.0 | GPL-3.0 licence |
| about.source | الشيفرة المصدرية | الكود المصدري | Source code |
| about.credits | التراخيص | التراخيص | Licences |
| about.credits.row | شكر وتقدير | شكر وتقدير | Credits |
| about.credits.count | ١٩ | ١٩ | 19 |
| credits.title | شكر وتقدير | شكر وتقدير | Credits |
| credits.lead | نغم مبني على عمل أشخاص آخرين. كل بند هنا مستخدم تحت رخصته، والرخصة مكتوبة بجانبه. | نغم مبني على شغل ناس تانيين. كل بند هنا مستخدم تحت رخصته، والرخصة مكتوبة جنبه. | Nagham is built on other people's work. Each item is used under its licence, written beside it. |
| credits.code | كود | كود | Code |
| credits.lyrics | الكلمات | الكلمات | Lyrics |
| credits.fonts | الخطوط | الخطوط | Fonts |
| credits.metrolist | مرجع عميل يوتيوب ميوزيك | مرجع عميل يوتيوب ميوزيك | Reference for the YouTube Music client |
| credits.bitchord | مرجع في التصميم وكلمات الأغاني | مرجع في التصميم وكلمات الأغاني | Reference for the design and the lyrics |
| credits.amilyrics | مرجع حركة الكلمات | مرجع حركة الكلمات | Reference for the lyrics motion |
| credits.lrcred | lrc.red (كان اسمه BiniLyrics) — مفتاح ISRC وغلاف ولون | lrc.red (كان اسمه BiniLyrics) — مفتاح ISRC وغلاف ولون | lrc.red (formerly BiniLyrics) — ISRC key, cover and colour |
| credits.lrclib | LRCLIB — كلمات متزامنة وبسيطة، بلا مفتاح | LRCLIB — كلمات متزامنة وبسيطة، بلا مفتاح | LRCLIB — synced and plain lyrics, no key |
| credits.unison | Unison — مزامنة من المجتمع عبر معرّف الفيديو | Unison — مزامنة من المجتمع عبر معرّف الفيديو | Unison — community sync, keyed on the video id |
| credits.betterlyrics | Better Lyrics — توقيت لكل مقطع (TTML) | Better Lyrics — توقيت لكل مقطع (TTML) | Better Lyrics — per-syllable timing (TTML) |
| credits.simp | SimpMusic — كلمات عبر معرّف الفيديو | SimpMusic — كلمات عبر معرّف الفيديو | SimpMusic — lyrics keyed on the video id |
| credits.megalobiz | Megalobiz — LRC متزامن | Megalobiz — LRC متزامن | Megalobiz — synced LRC |
| credits.lyricsplus | LyricsPlus — مصدر تجريبي، مطفأ افتراضيًا | LyricsPlus — مصدر تجريبي، مطفأ افتراضيًا | LyricsPlus — experimental source, off by default |
| credits.genius | Genius — روابط الشرح فقط، لا كلمات | Genius — روابط الشرح فقط، لا كلمات | Genius — annotation links only, never lyrics |
| credits.kugou | KuGou — لا واجهة رسمية، لم يُستخدم | KuGou — لا واجهة رسمية، لم يُستخدم | KuGou — no public API, not used |
| credits.terms | شروط الخدمة | شروط الخدمة | Terms of service |
| credits.terms.free | استخدام حر | استخدام حر | Free to use |
| credits.terms.noncommercial | غير تجاري | غير تجاري | Non-commercial |
| credits.terms.metaonly | بيانات وصفية | بيانات وصفية | Metadata only |
| credits.terms.unused | — | — | — |

Notes. `about.made` is the owner's own wording, the same line he uses on Tessera; it is not
reworded in any locale. Licence names (`GPL-3.0`, `MPL-2.0`, `ISC`, `OFL 1.1`), font family
names, product names (Metrolist, BitChord, am-lyrics, LRCLIB, lrc.red, Unison, Better Lyrics, SimpMusic, Megalobiz, LyricsPlus, Genius, KuGou) and links are never translated
and are always set in an LTR isolate. `about.version.value` is built from the build, not typed.

### Shared / system
| String | Meaning |
| --- | --- |
| بدون صلاحية الوصول للملفات، لا يمكن لنغم قراءة موسيقاك. | permission rationale |
| منح الصلاحية | "Grant access" |
| المكتبة فارغة | "The library is empty" |
| لم يعثر نغم على أي ملفات صوتية على هذا الجهاز. | empty library body |
| إعادة المسح | "Rescan" |
| تعذّر تشغيل هذا الملف | "Couldn't play this file", playback error |
| ٣ مقاطع غير موجودة | "3 tracks not found", m3u import report |

## Digits

The number format is its own setting, not a side effect of the language switch.

CLDR `defaultNumberingSystem`, read from cldr-numbers-full:

| locale | default | native |
| --- | --- | --- |
| ar | latn | arab |
| ar-EG | arab | arab |
| en | latn | latn |

So CLDR's own default gives plain Arabic Western digits and Egyptian Arabic Arabic-Indic,
which is the reverse of what the mockups assume. Until the owner decides, the app keeps
Arabic-Indic for both Arabic locales, and the setting can move either locale to Western.

Strings:

| key | ar | ar-EG | en |
| --- | --- | --- | --- |
| settings.digits | الأرقام | الأرقام | Digits |
| settings.digits.system | حسب اللغة | حسب اللغة | Follow language |
| settings.digits.arab | ١٢٣ عربية | ١٢٣ عربية | Arabic-Indic ١٢٣ |
| settings.digits.latn | 123 غربية | 123 غربية | Western 123 |
| settings.digits.note | يُطبَّق على المدد والتواريخ وأعداد الأغاني | بيظهر في المدد والتواريخ وعدد الأغاني | Applies to durations, dates and counts |

Rules: digits follow the setting everywhere a number is rendered, including durations,
timestamps, counts, track numbers and dates. Text the user typed is never converted.
