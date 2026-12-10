package com.eyadmkv.nagham.data.model

import com.eyadmkv.nagham.ui.S

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val year: Int,
    val path: String,
    val relativePath: String,
    /**
     * The volume this file lives on, on API 29 and later: the phone's own storage, or a card's id.
     * Null below 29, where there is a single external volume.
     */
    val volumeName: String? = null,
    val dateAdded: Long,
    val size: Long,
    val mimeType: String,
    /** 0 for a single-disc release; MediaStore packs it above the track number. */
    val discNumber: Int = 0,
) {
    val artUri: String get() = "content://media/external/audio/albumart/$albumId"
    val folder: String
        get() {
            val rel = relativePath.trimEnd('/')
            if (rel.isEmpty()) return path.substringBeforeLast('/', "").substringAfterLast('/', "")
            return rel.substringAfterLast('/')
        }
}

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val year: Int,
    val trackCount: Int,
    val durationMs: Long,
    val artUri: String,
)

data class Artist(val name: String, val trackCount: Int, val albumCount: Int)

data class Folder(val name: String, val path: String, val trackCount: Int, val size: Long)

data class Library(
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val totalBytes: Long = 0L,
    val scannedAt: Long = 0L,
) {
    val trackCount: Int get() = tracks.size

    companion object {
        val Empty = Library()
    }
}

fun List<Track>.toAlbums(): List<Album> =
    groupBy { it.albumId }
        .map { (id, list) ->
            val first = list.first()
            Album(
                id = id,
                // The tag, or the placeholder drawn in the locale in use now: a name frozen
                // into the model at scan time is a name in whatever locale did the scanning,
                // and it is indistinguishable from a real artist who goes by it.
                title = first.album.ifBlank { S.s051 },
                artist = first.artist.ifBlank { S.s195 },
                year = first.year,
                trackCount = list.size,
                durationMs = list.sumOf { it.durationMs },
                artUri = first.artUri,
            )
        }
        .sortedBy { it.title.lowercase() }

fun List<Track>.toArtists(): List<Artist> =
    groupBy { it.artist }
        .map { (name, list) -> Artist(name.ifBlank { S.s195 }, list.size, list.map { it.albumId }.distinct().size) }
        .sortedBy { it.name.lowercase() }

fun List<Track>.toFolders(): List<Folder> =
    groupBy { it.folder }
        .map { (name, list) -> Folder(name, list.first().relativePath, list.size, list.sumOf { it.size }) }
        .sortedBy { it.name.lowercase() }
