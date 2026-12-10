package com.eyadmkv.nagham.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.historyStore by preferencesDataStore(name = "nagham_search")

/**
 * Something the owner searched for and then opened: a track, an album, an artist.
 *
 * The reference implementation (BitChord, GPL-3.0, `SearchHistoryEntity`) keeps the
 * entity rather than the words, which is the whole point of the row: real artwork, and a
 * second line that is the thing's own subtitle rather than a copy of the query.
 *
 * [subtitle] is carried, not derived. For a YouTube row it is YouTube's own second line,
 * which is where a listener count comes from if YouTube sends one; for a library row it is
 * built from what the library knows (the artist, or the album and artist). Nothing in this
 * app computes or estimates an audience figure.
 */
@Serializable
data class SearchEntry(
    /** videoId for a track, browse id for a page. */
    val id: String,
    /** One of [SearchEntryKind]; stored as text so an older build never fails to decode. */
    val kind: String,
    /** "youtube" or "library": which side of the search this came from. */
    val source: String,
    val title: String,
    val subtitle: String = "",
    val artwork: String? = null,
    /** The library album this track belongs to, so a tap can open it; 0 when unknown. */
    val albumId: Long = 0L,
    val timestamp: Long = 0L,
)

object SearchEntryKind {
    const val TRACK = "track"
    const val ALBUM = "album"
    const val ARTIST = "artist"
    const val PLAYLIST = "playlist"
}

object SearchSource {
    const val YOUTUBE = "youtube"
    const val LIBRARY = "library"
}

/**
 * What has been opened from search lately, newest first, on this device only.
 *
 * Kept apart from [Settings] on its own DataStore file: history changes on every tap and
 * settings change on every deliberate choice, and writing one should not rewrite the other.
 * Capped at [MAX] because the list is scanned by eye, not searched.
 */
class SearchHistory(private val context: Context) {

    private val key = stringPreferencesKey("recent")
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(SearchEntry.serializer())
    // One writer at a time, in the order the taps happened: two jobs on the shared IO pool can
    // reach DataStore in either order, and a remove followed by a record would then be undone.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    private val _recent = MutableStateFlow<List<SearchEntry>>(emptyList())

    /** Most recent first. Empty until the store has been read once. */
    val recent: StateFlow<List<SearchEntry>> = _recent.asStateFlow()

    init {
        scope.launch {
            // A read that fails - a full disk, a file that will not decode - leaves the list as
            // it was. History is a convenience; it must never reach the crash handler.
            context.historyStore.data
                .catch { emit(emptyPreferences()) }
                .collect { prefs -> _recent.value = decode(prefs[key]) }
        }
    }

    private fun decode(text: String?): List<SearchEntry> =
        if (text.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString(serializer, text) }.getOrDefault(emptyList())

    /**
     * Records [entry] at the top, or moves it back there if it is already known. Matching is
     * by id and source, so the same track found on both sides of the search keeps both rows.
     */
    fun record(entry: SearchEntry) {
        val stamped = entry.copy(timestamp = System.currentTimeMillis())
        save { stored ->
            (listOf(stamped) + stored.filterNot {
                it.id == stamped.id && it.source == stamped.source
            }).take(MAX)
        }
    }

    fun remove(id: String, source: String) = save { stored ->
        stored.filterNot { it.id == id && it.source == source }
    }

    fun clear() = save { emptyList() }

    /**
     * Applies [transform] to the list that is on disk, not to the copy in memory.
     *
     * The store is read in the background, so a tap can land before the first read has finished.
     * Transforming the cache at that moment would write a list built from nothing and drop what
     * was already saved. The cache follows the stored list instead, and a write that fails - a
     * full disk - leaves the screen as it is rather than throwing on a background thread.
     */
    private fun save(transform: (List<SearchEntry>) -> List<SearchEntry>) {
        _recent.value = transform(_recent.value)
        scope.launch {
            runCatching {
                context.historyStore.edit { prefs ->
                    val next = transform(decode(prefs[key]))
                    prefs[key] = json.encodeToString(serializer, next)
                    _recent.value = next
                }
            }
        }
    }

    private companion object {
        /** Deep enough to be useful, shallow enough that the list stays scannable. */
        const val MAX = 20
    }
}
