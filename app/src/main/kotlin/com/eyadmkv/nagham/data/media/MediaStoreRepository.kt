package com.eyadmkv.nagham.data.media

import com.eyadmkv.nagham.ui.S

import android.content.ContentUris
import android.net.Uri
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
        // RELATIVE_PATH arrived in API 29. Asking for it on Android 8 or 9 makes the whole query
        // fail, and the failure was swallowed into an empty library: the app looked like it had
        // found no music on the phone. The column is asked for only where it exists, and read
        // below with getColumnIndex so a missing one is a -1 rather than an exception.
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.DATA)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                // A track on a card lives on its own volume, and its uri names that volume.
                add(MediaStore.MediaColumns.VOLUME_NAME)
            }
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
        }.toTypedArray()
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
            val relCol = c.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            val volumeCol = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                c.getColumnIndex(MediaStore.MediaColumns.VOLUME_NAME)
            } else {
                -1
            }
            val addedCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            while (c.moveToNext()) {
                out += Track(
                    id = c.getLong(idCol),
                    title = c.getString(titleCol) ?: "",
                    artist = c.getString(artistCol) ?: "",
                    album = c.getString(albumCol) ?: "",
                    albumId = c.getLong(albumIdCol),
                    durationMs = c.getLong(durCol),
                    trackNumber = c.getInt(trackCol) % 1000,
                    discNumber = c.getInt(trackCol) / 1000,
                    year = c.getInt(yearCol),
                    path = c.getString(dataCol) ?: "",
                    relativePath = if (relCol >= 0) c.getString(relCol) ?: "" else "",
                    volumeName = if (volumeCol >= 0) c.getString(volumeCol) else null,
                    dateAdded = c.getLong(addedCol) * 1000L,
                    size = c.getLong(sizeCol),
                    mimeType = c.getString(mimeCol) ?: "audio/*",
                )
            }
        }
        return out
    }

    /**
     * Where a track's audio is served from, and where the player asks for it. A companion because
     * nothing here needs the context: it is arithmetic on an id and a volume name.
     */
    companion object {
        fun trackUri(id: Long) = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

        /**
         * A track's own uri. On API 30 and later the scan knows the volume the file is on, so a
         * song on a card gets a uri that names the card instead of the primary volume, where the
         * file is not. The volume-aware overload is API 30, not 29: on 29 the provider has no
         * such method, so the guard has to be R rather than Q or the call throws on that one
         * release.
         */
        fun trackUri(track: Track): Uri {
            val volume = track.volumeName
            return if (volume != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                ContentUris.withAppendedId(MediaStore.Audio.Media.getContentUri(volume, track.id), track.id)
            } else {
                trackUri(track.id)
            }
        }
    }
}
