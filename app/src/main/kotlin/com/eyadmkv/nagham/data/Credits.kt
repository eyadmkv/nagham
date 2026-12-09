package com.eyadmkv.nagham.data

import com.eyadmkv.nagham.ui.screens.Credit
import com.eyadmkv.nagham.ui.screens.CreditGroup

/**
 * Everything Nagham stands on, with the licence it is used under. The lyrics sources carry their
 * conditions: the four that are wired ask for a link back, and the three that cannot serve a local
 * file are listed with the reason rather than left out (docs/specs/lyrics-providers.md).
 */
object Credits {

    val groups: List<CreditGroup> = listOf(
        CreditGroup(
            title = "المكتبات",
            items = listOf(
                Credit("Jetpack Compose", "واجهة التطبيق", "Apache-2.0", "developer.android.com/jetpack/compose"),
                Credit("Media3 / ExoPlayer", "تشغيل الصوت", "Apache-2.0", "developer.android.com/media/media3"),
                Credit("Coil", "تحميل الصور", "Apache-2.0", "coil-kt.github.io/coil"),
                Credit("Room", "فهرس المكتبة والكلمات المخزّنة", "Apache-2.0", "developer.android.com/jetpack/androidx/releases/room"),
                Credit("DataStore", "حفظ الإعدادات", "Apache-2.0", "developer.android.com/jetpack/androidx/releases/datastore"),
                Credit("Navigation Compose", "التنقل بين الشاشات", "Apache-2.0", "developer.android.com/jetpack/androidx/releases/navigation"),
                Credit("Kotlin Coroutines", "العمل في الخلفية", "Apache-2.0", "github.com/Kotlin/kotlinx.coroutines"),
            ),
        ),
        CreditGroup(
            title = "الخطوط",
            items = listOf(
                Credit("Cairo", "خط الواجهة العربية", "OFL-1.1", "fonts.google.com/specimen/Cairo"),
            ),
        ),
        CreditGroup(
            title = "مصادر الكلمات",
            items = listOf(
                Credit("LRCLIB", "كلمات موقّتة على السطر، بلا مفتاح", "مجاني", "lrclib.net"),
                Credit("lrc.red", "كلمات موقّتة على الكلمة عبر ISRC", "مجاني مع رابط", "lrc.red"),
                Credit("Megalobiz", "ملفات LRC احتياطية", "استخدام شخصي", "megalobiz.com"),
                Credit("Better Lyrics", "كلمات TTML موقّتة على الكلمة", "مجاني مع رابط", "betterlyrics.org"),
                Credit("Unison", "لم يُستخدم: يعمل بمعرّف فيديو يوتيوب فقط، ومكتبتك ملفات محلية", "—", "unison.boidu.dev", dimmed = true),
                Credit("SimpMusic", "لم يُستخدم: يعمل بمعرّف فيديو يوتيوب فقط، ومكتبتك ملفات محلية", "—", "simpmusic.org", dimmed = true),
                Credit("LyricsPlus", "لم يُستخدم: واجهة كشط غير مستقرة، مطفأة خلف المصادر التجريبية", "—", null, dimmed = true),
            ),
        ),
    )

    val count: Int get() = groups.sumOf { it.items.size }
}
