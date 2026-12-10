/*
 * Lifted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: package changed; the fields that belong to BitChord features Nagham does not have (source modules, playlist write-back, downloaded-rendition bookkeeping) are dropped, and every remaining field is filled by SongAdapter from a Nagham Track or a RemoteSong.
 * Nagham modification: `youTubeThumbnailFallback` below is now what the player's cover request
 * falls back to when an upgraded YouTube rendition answers 404 (see PlayerState.kt).
 * Nagham is GPL-3.0 as well, so this file stays under that licence and the corresponding
 * source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.data.player

/** Tier of an item in the playback queue. */
enum class QueueTier {
    /** Explicitly queued by the user ("Play Next", "Add to Queue", or the preserved user queue). */
    USER_QUEUE,

    /** Part of the album, playlist or artist the queue was started from. */
    CONTEXT,

    /** Radio recommendations appended when the context and the user queue run out. */
    AUTOPLAY,
}

/** Identity of one occurrence in a live queue, independent of its position in the timeline. */
data class QueueEntryIdentity(
    val mediaId: String,
    val queueEntryId: String?,
    /** Zero-based occurrence among entries with the same media and queue-entry ids. */
    val occurrence: Int,
)

/**
 * One credited artist.
 *
 * @property browseId The artist's own page, where the source stated one. Null for a credit that
 * names an artist without linking one, which is most of what a local file carries.
 */
data class ArtistRef(
    val name: String,
    val browseId: String? = null,
)

/**
 * A track as the player draws it.
 *
 * This is the player's own view of a track, not Nagham's library model. A
 * [Track][com.eyadmkv.nagham.data.model.Track] from MediaStore and a
 * [RemoteSong][com.eyadmkv.nagham.data.streaming.RemoteSong] from YouTube Music are both turned
 * into one of these by [SongAdapter], so a row, a queue entry and the now-playing screen never
 * have to ask which kind of track they are holding. Where the two sources differ, the field says so.
 */
data class Song(
    /** YouTube's id for a stream, or `local:<MediaStore id>` for a file on the phone. */
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    /** A display duration, `M:SS` or `H:MM:SS`, as the source stated it. */
    val durationText: String? = null,
    val artistId: String? = null,
    /** Every credited artist the source linked, in credit order. Empty for a local file. */
    val artists: List<ArtistRef> = emptyList(),
    val albumId: String? = null,
    /**
     * YouTube's id for this row inside a playlist. Nagham's library does not read it yet, so it is
     * null everywhere and every row is told apart by [videoId] alone.
     */
    val setVideoId: String? = null,
    /** The source's own quality label, which Nagham's stream picker does not report. */
    val sourceQuality: String? = null,
    /** Whether the source called its stream the hi-res tier, which Nagham does not report. */
    val sourceHiRes: Boolean = false,
    /** Names the album, which [albumId] alone cannot. */
    val albumName: String? = null,
    /** A music-video upload rather than a catalogue track. */
    val isVideo: Boolean = false,
    /** Whether this row came from a video; Nagham only knows whether it plays as one. */
    val isVideoOrigin: Boolean = isVideo,
    /** Which queue tier this track belongs to in the playback timeline. */
    val queueTier: QueueTier = QueueTier.CONTEXT,
    /** Queue-entry identity assigned when the track entered the queue; preserved across restores. */
    val queueEntryId: String? = null,
    /** The seed title of an explicitly started radio queue, carried by every item in it. */
    val radioName: String? = null,
    /** A playable uri for a file on the phone. */
    val localUri: String? = null,
    /** The filesystem path behind [localUri], where MediaStore exposes one. */
    val localPath: String? = null,
    /** MediaStore timestamps, used only to sort the device library. */
    val localDateAddedSeconds: Long? = null,
    val localDateModifiedSeconds: Long? = null,
    /** Track number within its album, from the file's own tags. */
    val trackNumber: Int? = null,
    /** Explicit-content state from the source; null when it does not say. */
    val isExplicit: Boolean? = null,
    /**
     * The page, collection or shelf that put this track in the queue.
     *
     * Separate from [albumName]: a song belongs to an album but may have been played from search,
     * history or a playlist, and Now Playing names that origin after skips and after a restore.
     */
    val playbackSource: String? = null,
    /** Where tapping [playbackSource] returns to. */
    val playbackSourceType: PlaybackSourceType? = null,
    /** The page id behind [playbackSource]. */
    val playbackSourceId: String? = null,
) {
    /** True if and only if [queueTier] is [QueueTier.AUTOPLAY]. */
    val fromAutoplay: Boolean get() = queueTier == QueueTier.AUTOPLAY
}

/**
 * Artwork at a given pixel size.
 *
 * YouTube serves every size from one URL through a `w<n>-h<n>` hint, so the size an image is
 * fetched at is the caller's to choose, and worth choosing in both directions: up, because the size
 * YouTube advertises is far short of what a full-screen player draws; down, because a row
 * thumbnail left at the advertised size costs an order of magnitude more bytes than the square it
 * fills. Local artwork is a `content://` uri and is returned unchanged.
 */
fun Song.artworkAt(px: Int): String? = thumbnailUrl.artworkAt(px)

/**
 * Whether a row is the track the player is on, for the now-playing highlight.
 *
 * Title and credit, matched exactly. Every id a row could be matched on instead is scoped to where
 * the row came from: the same recording arrives with a different id from a local file and from
 * YouTube, so an id-only highlight would simply go missing across that boundary.
 */
fun Song.isSameTrackAs(other: Song?): Boolean {
    other ?: return false
    return title == other.title && artist == other.artist
}

/**
 * Which rows of one list get the now-playing highlight: the row that was played, not every row
 * that shares its name.
 *
 * Identity is tried first, list-wide: when any row is the playing track, only that row lights.
 * Only when none is does the name rule apply, for the cross-source case it exists for (a local file
 * playing over a YouTube album page), and then only the first row it matches.
 */
fun playingRowMatcher(rows: List<Song>, current: Song?): (Song) -> Boolean {
    current ?: return { false }
    if (rows.any { it.videoId == current.videoId }) {
        return { it.videoId == current.videoId }
    }
    val byName = rows.firstOrNull { it.isSameTrackAs(current) } ?: return { false }
    return { it == byName }
}

/**
 * [Song.durationText] in milliseconds, or 0 when the row did not state one.
 *
 * A row's duration is a display string, and anything that has to reason about the length rather
 * than draw it needs it back as a quantity. Zero is the answer for anything that is not a
 * duration, so a caller has one thing to check rather than a nullable and a range.
 */
fun Song.durationMillis(): Long = durationText.durationMillis()

/** As [Song.durationMillis], for a `M:SS` or `H:MM:SS` string on its own. */
fun String?.durationMillis(): Long {
    val parts = this?.trim()?.takeIf { it.isNotEmpty() }?.split(":") ?: return 0L
    val numbers = parts.map { it.trim().toLongOrNull() ?: return 0L }
    val seconds = when (numbers.size) {
        2 -> numbers[0] * 60 + numbers[1]
        3 -> numbers[0] * 3_600 + numbers[1] * 60 + numbers[2]
        else -> return 0L
    }
    return (seconds * 1_000).coerceAtLeast(0L)
}

/** As [Song.artworkAt], for artwork that is not a track's. */
fun String?.artworkAt(px: Int): String? {
    if (this == null) return null
    val sized = this.replace(SIZE_HINT, "w$px-h$px")
    return when {
        isGoogleImageHost(this) -> sized.replace(PARAM_SIZE_HINT, "=s$px")
        isYouTubeThumbnailHost(this) -> upgradeYouTubeThumbnail(sized, px)
        else -> sized
    }
}

private fun hostOf(url: String): String = url.substringAfter("://", "")
    .ifEmpty { url.substringAfter("//", "") }
    .substringBefore('/')
    .substringBefore(':')
    .substringBefore('?')
    .lowercase()

private fun isGoogleImageHost(url: String): Boolean {
    val host = hostOf(url)
    return host == "ggpht.com" || host.endsWith(".ggpht.com") ||
        host == "googleusercontent.com" || host.endsWith(".googleusercontent.com")
}

internal fun isYouTubeThumbnailHost(url: String): Boolean {
    val host = hostOf(url)
    return host == "i.ytimg.com" || host.endsWith(".ytimg.com") ||
        host == "img.youtube.com" || host.endsWith(".youtube.com")
}

/** YouTube's thumbnail renditions, smallest to largest. Every video has `hqdefault`. */
private val YT_THUMB_NAME_REGEX =
    Regex("/(default|mqdefault|hqdefault|sddefault|hq720|maxresdefault)\\.([a-zA-Z0-9]+)")

/** The renditions an old or low-resolution upload does not have: each answers 404 for it. */
private val YT_UPGRADED_RENDITIONS = setOf("sddefault", "hq720", "maxresdefault")

internal fun upgradeYouTubeThumbnail(url: String, px: Int): String {
    val match = YT_THUMB_NAME_REGEX.find(url) ?: return url
    val current = match.groupValues[1]
    val target = when {
        px >= 480 -> "maxresdefault"
        px >= 240 -> "sddefault"
        // A row keeps the small copy it came with, but an upgraded URL comes back down to the one
        // every video has, rather than a list row loading a 1280px cover, or nothing, where the
        // video has no such size.
        current in YT_UPGRADED_RENDITIONS -> "hqdefault"
        else -> return url
    }
    return if (target == current) url else withRendition(url, match, target)
}

/**
 * The copy every YouTube video has, for a thumbnail [artworkAt] asked a larger rendition of; null
 * when [url] is no such thumbnail. Old and low-resolution uploads have no `sddefault` or
 * `maxresdefault`, so whatever loads one needs this to fall back on.
 */
fun youTubeThumbnailFallback(url: String): String? {
    if (!isYouTubeThumbnailHost(url)) return null
    val match = YT_THUMB_NAME_REGEX.find(url) ?: return null
    if (match.groupValues[1] !in YT_UPGRADED_RENDITIONS) return null
    return withRendition(url, match, "hqdefault")
}

/** [url] naming [rendition] instead. The query is dropped: it signs the rendition it came with. */
private fun withRendition(url: String, match: MatchResult, rendition: String): String =
    (url.substring(0, match.range.first) + "/" + rendition + "." + match.groupValues[2] +
        url.substring(match.range.last + 1)).substringBefore('?')

// The negative lookahead is the point: a component like `w12-h34A` is not a size hint, and
// rewriting its `w12-h34` half left a broken path behind. A hint is only a hint when the whole
// component is one.
private val SIZE_HINT = Regex("w\\d+-h\\d+(?![\\w])")
private val PARAM_SIZE_HINT = Regex("=s\\d+")

/** Artwork for a list row, one value for every row so they share a cache entry. */
const val ROW_ART_PX = 160

/** Artwork for a shelf card. */
const val CARD_ART_PX = 480

/** Artwork for a page header, drawn near enough full width. */
const val HEADER_ART_PX = 720

/** Artwork handed to the media session: the lock screen, the notification, Android Auto. */
const val NOTIFICATION_ART_PX = 544

/** Artwork for the full player, the largest rung on the ladder. */
const val PLAYER_ART_PX = 1200

/** Memory-cache namespace shared by the player and any surface drawing the same cover. */
const val PLAYER_ART_MEMORY_CACHE_KEY_EXTRA = "nagham_player_art_px"
