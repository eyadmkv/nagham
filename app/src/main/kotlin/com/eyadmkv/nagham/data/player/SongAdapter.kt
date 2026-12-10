/*
 * Lifted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: written for Nagham: this is the seam, and it has no BitChord original. It turns a MediaStore Track and a RemoteSong into the player's Song.
 * Nagham modification: the duration text is formatted with Locale.ROOT, so it stays Latin digits on an
 * Arabic device and parses back through `durationMillis`.
 * Nagham is GPL-3.0 as well, so this file stays under that licence and the corresponding
 * source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.data.player

import androidx.media3.common.MediaItem
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.streaming.RemoteSong
import java.util.Locale

/**
 * The seam between Nagham's two kinds of track and the player's own [Song].
 *
 * Nagham has two sources of music and they do not look alike: a [Track] is a row in MediaStore with
 * a numeric id and a `content://` uri, a [RemoteSong] is a YouTube Music row with a video id and a
 * thumbnail. The lifted player only understands [Song], so everything that enters the player passes
 * through here.
 *
 * Two rules hold this together:
 *
 *  - A local track's [Song.videoId] is `local:<MediaStore id>`. It is stable across restarts, which
 *    is what lets a restored queue, the now-playing highlight and the artwork cache agree about a
 *    file after the process has been killed. Nothing else in the app may assume a video id is a
 *    YouTube id.
 *  - A [Song] never decides how it is played. [Song.localUri] is set for a file and null for a
 *    stream, and that is the only distinction the player makes.
 */
object SongAdapter {

    /** Prefix that marks a [Song.videoId] as a file on this phone rather than a YouTube video. */
    const val LOCAL_PREFIX = "local:"

    /**
     * Media-item extra keys for the two ids a row's model carries but a [MediaItem] has no field
     * for. They ride the item through the media session and through the saved queue, so the album
     * and artist lines in the player still know where they lead after a restart.
     */
    const val EXTRA_ALBUM_ID = "nagham.albumId"
    const val EXTRA_ARTIST_ID = "nagham.artistId"

    /** The uri MediaStore serves a track's audio from, when only its id is known. */
    fun localMediaUri(trackId: Long): String = "content://media/external/audio/media/" + trackId

    /** A file on the phone, as the player sees it. */
    fun fromTrack(
        track: Track,
        queueTier: QueueTier = QueueTier.CONTEXT,
        queueEntryId: String? = null,
        playbackSource: String? = null,
        playbackSourceType: PlaybackSourceType? = null,
        playbackSourceId: String? = null,
    ): Song = Song(
        videoId = LOCAL_PREFIX + track.id,
        title = track.title,
        artist = track.artist,
        thumbnailUrl = track.artUri,
        durationText = durationText(track.durationMs),
        albumName = track.album,
        albumId = track.albumId.toString(),
        queueTier = queueTier,
        queueEntryId = queueEntryId,
        localUri = com.eyadmkv.nagham.data.media.MediaStoreRepository.trackUri(track).toString(),
        localPath = track.path.takeIf { it.isNotBlank() },
        localDateAddedSeconds = track.dateAdded.takeIf { it > 0L },
        trackNumber = track.trackNumber.takeIf { it > 0 },
        playbackSource = playbackSource,
        playbackSourceType = playbackSourceType,
        playbackSourceId = playbackSourceId,
    )

    /** A YouTube Music row, as the player sees it. */
    fun fromRemote(
        song: RemoteSong,
        queueTier: QueueTier = QueueTier.CONTEXT,
        queueEntryId: String? = null,
        playbackSource: String? = null,
        playbackSourceType: PlaybackSourceType? = null,
        playbackSourceId: String? = null,
    ): Song = Song(
        videoId = song.videoId,
        title = song.title,
        artist = song.artist,
        thumbnailUrl = song.thumbnailUrl,
        durationText = durationText(song.durationMs),
        albumName = song.album,
        albumId = song.albumId,
        queueTier = queueTier,
        queueEntryId = queueEntryId,
        playbackSource = playbackSource,
        playbackSourceType = playbackSourceType,
        playbackSourceId = playbackSourceId,
    )

    /**
     * A queue entry the media session is holding, as the player sees it.
     *
     * The queue lives in the session, so this is the way back from a [MediaItem] to the row the
     * player draws. A file's item id is its MediaStore id and its uri is a `content://` uri; a
     * stream's item id is the video id and its uri carries Nagham's own scheme. Everything the row
     * shows comes from the item's own metadata, because that is all the session kept.
     */
    fun fromMediaItem(item: MediaItem): Song {
        val uri = item.localConfiguration?.uri
        val local = uri?.scheme == "content"
        val metadata = item.mediaMetadata
        return Song(
            videoId = if (local) LOCAL_PREFIX + item.mediaId else item.mediaId,
            title = metadata.title?.toString().orEmpty(),
            artist = metadata.artist?.toString().orEmpty(),
            thumbnailUrl = metadata.artworkUri?.toString(),
            albumName = metadata.albumTitle?.toString(),
            albumId = metadata.extras?.getString(EXTRA_ALBUM_ID),
            artistId = metadata.extras?.getString(EXTRA_ARTIST_ID),
            localUri = if (local) uri?.toString() else null,
        )
    }

    /** True when [song] is a file on this phone. */
    fun isLocal(song: Song): Boolean = song.videoId.startsWith(LOCAL_PREFIX)

    /** The MediaStore id behind a local [Song], or null for a stream. */
    fun trackId(song: Song): Long? =
        if (!isLocal(song)) null else song.videoId.removePrefix(LOCAL_PREFIX).toLongOrNull()

    /**
     * The id the media session and the restored queue key on: MediaStore's numeric id for a file,
     * which is what [com.eyadmkv.nagham.playback.QueueItem.mediaId] has always held, and the video
     * id for a stream.
     */
    fun mediaId(song: Song): String = trackId(song)?.toString() ?: song.videoId

    /**
     * `M:SS`, or `H:MM:SS` past an hour, in Latin digits.
     *
     * Latin, not Arabic-Indic: this is the row's data, and the digits are the UI's to choose. The
     * Arabic UI converts at the point it draws (see `arabicDigits` in ui/Format.kt), so the same
     * [Song] can be shown in either language without being rebuilt.
     */
    fun durationText(durationMs: Long): String? {
        if (durationMs <= 0L) return null
        val total = durationMs / 1000
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        // Locale.ROOT, because the doc above says Latin digits and the device locale disagrees:
        // with ar-EG as the default, "%d" formats 185000ms as ٣:٠٥, and every caller that parses
        // this string back (durationMillis) then reads it as no duration at all.
        return if (h > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.ROOT, "%d:%02d", m, s)
        }
    }
}
