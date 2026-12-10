package com.eyadmkv.nagham.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nagham")

data class Prefs(
    val sortOrder: String = "title",
    val resume: Boolean = true,
    val locale: String = "ar",
    /** auto follows the language: Arabic-Indic for both Arabic locales, Western for English (COPY.md). */
    val digits: String = "auto",
    val font: String = "cairo",
    val dynamicColour: Boolean = true,
    val reduceMotion: Boolean = false,
    val palette: String = "auto",
    val followArtwork: Boolean = false,
    val customAccent: Int = 0xFF29A383.toInt(),
    val onlineLyrics: Boolean = false,
    /** On by default, as the app has shipped: the switch in Settings turns streaming off. */
    val streaming: Boolean = true,
    /** "high" asks for the best audio the extractor offers; "auto" lets it pick. */
    val audioQuality: String = "high",
    /** Track ids the owner marked, as strings because DataStore has no set of longs. */
    val favourites: Set<String> = emptySet(),
) {
    val arabicIndicDigits: Boolean get() = when (digits) {
        "arab" -> true
        "latn" -> false
        else -> locale != "en"
    }
}

class Settings(private val context: Context) {
    private val sortKey = stringPreferencesKey("sort_order")
    private val resumeKey = booleanPreferencesKey("resume")
    private val legacyDigitsKey = booleanPreferencesKey("arabic_indic_digits")
    private val digitsKey = stringPreferencesKey("digits")
    private val localeKey = stringPreferencesKey("locale")
    private val fontKey = stringPreferencesKey("font")
    private val dynamicKey = booleanPreferencesKey("dynamic_colour")
    private val reduceMotionKey = booleanPreferencesKey("reduce_motion")
    private val paletteKey = stringPreferencesKey("palette")
    private val followArtworkKey = booleanPreferencesKey("follow_artwork")
    private val customAccentKey = intPreferencesKey("custom_accent")
    private val onlineLyricsKey = booleanPreferencesKey("online_lyrics")
    private val streamingKey = booleanPreferencesKey("streaming")
    private val qualityKey = stringPreferencesKey("audio_quality")
    private val favouritesKey = stringPreferencesKey("favourites")

    val flow: Flow<Prefs> = context.dataStore.data.map { p ->
        Prefs(
            sortOrder = p[sortKey] ?: "title",
            resume = p[resumeKey] ?: true,
            locale = p[localeKey] ?: "ar",
            digits = p[digitsKey] ?: p[legacyDigitsKey]?.let { if (it) "arab" else "latn" } ?: "auto",
            font = p[fontKey] ?: "cairo",
            dynamicColour = p[dynamicKey] ?: true,
            reduceMotion = p[reduceMotionKey] ?: false,
            palette = p[paletteKey] ?: "auto",
            followArtwork = p[followArtworkKey] ?: false,
            customAccent = p[customAccentKey] ?: 0xFF29A383.toInt(),
            onlineLyrics = p[onlineLyricsKey] ?: false,
            streaming = p[streamingKey] ?: true,
            audioQuality = p[qualityKey] ?: "high",
            favourites = p[favouritesKey]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
        )
    }

    suspend fun setSortOrder(value: String) = context.dataStore.edit { it[sortKey] = value }
    suspend fun setResume(value: Boolean) = context.dataStore.edit { it[resumeKey] = value }
    suspend fun setDigits(value: String) = context.dataStore.edit { it[digitsKey] = value }
    suspend fun setLocale(value: String) = context.dataStore.edit { it[localeKey] = value }
    suspend fun setFont(value: String) = context.dataStore.edit { it[fontKey] = value }
    suspend fun setDynamicColour(value: Boolean) = context.dataStore.edit { it[dynamicKey] = value }
    suspend fun setReduceMotion(value: Boolean) = context.dataStore.edit { it[reduceMotionKey] = value }
    suspend fun setFollowArtwork(value: Boolean) = context.dataStore.edit { it[followArtworkKey] = value }
    suspend fun setPalette(value: String) = context.dataStore.edit { it[paletteKey] = value }
    suspend fun setCustomAccent(value: Int) = context.dataStore.edit { it[customAccentKey] = value }
    suspend fun setOnlineLyrics(value: Boolean) = context.dataStore.edit { it[onlineLyricsKey] = value }
    suspend fun setStreaming(value: Boolean) = context.dataStore.edit { it[streamingKey] = value }
    suspend fun setAudioQuality(value: String) = context.dataStore.edit { it[qualityKey] = value }

    suspend fun toggleFavourite(id: Long) = context.dataStore.edit { p ->
        val current = p[favouritesKey]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
        val key = id.toString()
        if (!current.add(key)) current.remove(key)
        p[favouritesKey] = current.joinToString(",")
    }
}
