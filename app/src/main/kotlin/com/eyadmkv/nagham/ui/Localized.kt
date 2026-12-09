package com.eyadmkv.nagham.ui

import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.eyadmkv.nagham.NaghamApp
import java.util.Locale

/** The three locales COPY.md specifies. `ar` is the default and the fallback. */
object Locales {
    const val AR = "ar"
    const val AR_EG = "ar-EG"
    const val EN = "en"
    val all = listOf(AR, AR_EG, EN)
    fun native(tag: String): String = when (tag) {
        AR_EG -> "العربية (مصر)"
        EN -> "English"
        else -> "العربية (فصحى)"
    }
}

/**
 * The current UI locale. It is Compose state, so any composable that reads a string through [S]
 * recomposes when the picker changes it. Strings live in res/values (ar), values-ar-rEG and
 * values-en; the resources for the chosen locale come from a configuration context, so the choice
 * is the app's own and does not follow the device language.
 */
object Localized {
    var locale by mutableStateOf(Locales.AR)

    private val cache = HashMap<String, Resources>()

    val isEnglish: Boolean get() = locale == Locales.EN
    val isRtl: Boolean get() = !isEnglish

    fun resources(): Resources = cache.getOrPut(locale) {
        val app = NaghamApp.instance
        val config = Configuration(app.resources.configuration)
        config.setLocale(Locale.forLanguageTag(locale))
        app.createConfigurationContext(config).resources
    }

    // A plain unit test has no Application, so a missing instance reads as an empty label
    // rather than crashing a pure-logic test that happens to touch a palette name.
    fun str(id: Int): String = runCatching { resources().getString(id) }.getOrElse { "" }

    fun fmt(id: Int, vararg args: Any): String = runCatching { resources().getString(id, *args) }.getOrElse { "" }

    fun plural(id: Int, quantity: Int, vararg args: Any): String =
        runCatching { resources().getQuantityString(id, quantity, *args) }.getOrElse { "" }
}
