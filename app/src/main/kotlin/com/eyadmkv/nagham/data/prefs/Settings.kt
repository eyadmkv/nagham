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
    val arabicIndicDigits: Boolean = true,
    val font: String = "cairo",
    val dynamicColour: Boolean = true,
    val reduceMotion: Boolean = false,
    val palette: String = "auto",
    val customAccent: Int = 0xFF29A383.toInt(),
    val onlineLyrics: Boolean = false,
)

class Settings(private val context: Context) {
    private val sortKey = stringPreferencesKey("sort_order")
    private val resumeKey = booleanPreferencesKey("resume")
    private val digitsKey = booleanPreferencesKey("arabic_indic_digits")
    private val fontKey = stringPreferencesKey("font")
    private val dynamicKey = booleanPreferencesKey("dynamic_colour")
    private val reduceMotionKey = booleanPreferencesKey("reduce_motion")
    private val paletteKey = stringPreferencesKey("palette")
    private val customAccentKey = intPreferencesKey("custom_accent")
    private val onlineLyricsKey = booleanPreferencesKey("online_lyrics")

    val flow: Flow<Prefs> = context.dataStore.data.map { p ->
        Prefs(
            sortOrder = p[sortKey] ?: "title",
            resume = p[resumeKey] ?: true,
            arabicIndicDigits = p[digitsKey] ?: true,
            font = p[fontKey] ?: "cairo",
            dynamicColour = p[dynamicKey] ?: true,
            reduceMotion = p[reduceMotionKey] ?: false,
            palette = p[paletteKey] ?: "auto",
            customAccent = p[customAccentKey] ?: 0xFF29A383.toInt(),
            onlineLyrics = p[onlineLyricsKey] ?: false,
        )
    }

    suspend fun setSortOrder(value: String) = context.dataStore.edit { it[sortKey] = value }
    suspend fun setResume(value: Boolean) = context.dataStore.edit { it[resumeKey] = value }
    suspend fun setArabicIndicDigits(value: Boolean) = context.dataStore.edit { it[digitsKey] = value }
    suspend fun setFont(value: String) = context.dataStore.edit { it[fontKey] = value }
    suspend fun setDynamicColour(value: Boolean) = context.dataStore.edit { it[dynamicKey] = value }
    suspend fun setReduceMotion(value: Boolean) = context.dataStore.edit { it[reduceMotionKey] = value }
    suspend fun setPalette(value: String) = context.dataStore.edit { it[paletteKey] = value }
    suspend fun setCustomAccent(value: Int) = context.dataStore.edit { it[customAccentKey] = value }
    suspend fun setOnlineLyrics(value: Boolean) = context.dataStore.edit { it[onlineLyricsKey] = value }
}
