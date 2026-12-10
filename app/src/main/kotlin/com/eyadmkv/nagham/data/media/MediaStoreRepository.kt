package com.eyadmkv.nagham.data.media

import com.eyadmkv.nagham.ui.S

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.eyadmkv.nagham.data.model.Library
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.model.toAlbums
import com.eyadmkv.nagham.data.model.toArtists
import com.eyadmkv.nagham.data.model.toFolders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** MediaStore is the source of truth for the library (ARCHITECTURE.md). */
class MediaStoreRepository(private val context: Context) {

    suspend fun scan(): Library = withContext(Dispatchers.IO) {
        val tracks = queryTracks()
        Library(
            tracks = tracks,
            albums = tracks.toAlbums(),
            artists = tracks.toArtists(),
            folders = tracks.toFolders(),
            totalBytes = tracks.sumOf { it.size },
            scannedAt = System.currentTimeMillis(),
        )
    }

    private fun queryTracks(): List<Track> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
        )
        val selection =
            "(${MediaStore.Audio.Media.IS_MUSIC} != 0) OR " +
                "(${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%' AND ${MediaStore.Audio.Media.DURATION} > 30000)"
        val out = ArrayList<Track>()
        // A null cursor is the provider failing, not an empty library: treat it as a failed scan
        // so a caller never validates a selection against a library that was never read. A real
        // cursor with no rows is still a successful, empty scan.
        val cursor = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        ) ?: error("MediaStore returned no cursor for the audio query")
        cursor.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val dataCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val relCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val addedCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            while (c.moveToNext()) {
                out += Track(
                    id = c.getLong(idCol),
                    title = c.getString(titleCol) ?: "",
                    artist = (c.getString(artistCol) ?: "").ifBlank { S.s195 },
                    album = (c.getString(albumCol) ?: "").ifBlank { S.s051 },
                    albumId = c.getLong(albumIdCol),
                    durationMs = c.getLong(durCol),
                    trackNumber = c.getInt(trackCol) % 1000,
                    discNumber = c.getInt(trackCol) / 1000,
                    year = c.getInt(yearCol),
                    path = c.getString(dataCol) ?: "",
                    relativePath = if (relCol >= 0) c.getString(relCol) ?: "" else "",
                    dateAdded = c.getLong(addedCol) * 1000L,
                    size = c.getLong(sizeCol),
                    mimeType = c.getString(mimeCol) ?: "audio/*",
                )
            }
        }
        return out
    }

    fun trackUri(id: Long) = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
}
