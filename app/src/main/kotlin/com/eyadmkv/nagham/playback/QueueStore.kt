package com.eyadmkv.nagham.playback

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * What the player was doing, written down so a restart can pick it up.
 *
 * One entry per queue occurrence, not per song: the same track can be in the queue twice, and each
 * copy has its own position. [items] is the queue in its own order, so the index and the position
 * mean the same thing after a restore as they did before.
 */
@Serializable
data class QueueItem(
    val mediaId: String,
    val uri: String,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: String? = null,
    /**
     * The release's own id and the artist's, when the item had them. Saved with the queue so the
     * album and artist lines in the player still open something after a restart; a snapshot
     * written before these existed simply loads with both null.
     */
    val albumId: String? = null,
    val artistId: String? = null,
)

@Serializable
data class QueueSnapshot(
    val items: List<QueueItem> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = 0,
    /** The queue order before shuffle was turned on, so un-shuffling can put the album back. */
    val orderBeforeShuffle: List<String> = emptyList(),
) {
    val isEmpty: Boolean get() = items.isEmpty()
}

interface QueuePersistence {
    fun load(): QueueSnapshot?
    /** True when the snapshot reached the disk, so a caller knows whether it is worth remembering. */
    fun save(snapshot: QueueSnapshot): Boolean
    fun clear()
}

/** A JSON file beside the other app state: small, readable when something goes wrong. */
class FileQueueStore(private val file: File) : QueuePersistence {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    /**
     * Named, not looked up by type. `decodeFromString<T>` resolves T reflectively at runtime when
     * the compiler plugin is missing, which is how 1.0.16 shipped a crash on open.
     */
    private val snapshotSerializer = QueueSnapshot.serializer()

    override fun load(): QueueSnapshot? = runCatching {
        if (!file.exists()) null else json.decodeFromString(snapshotSerializer, file.readText())
    }.getOrNull()

    override fun save(snapshot: QueueSnapshot): Boolean = runCatching {
        file.parentFile?.mkdirs()
        // Write beside the real file and rename: a crash mid-write must not leave half a queue.
        val temp = File(file.path + ".tmp")
        temp.writeText(json.encodeToString(snapshotSerializer, snapshot))
        if (!temp.renameTo(file)) {
            file.writeText(temp.readText())
            temp.delete()
        }
        true
    }.getOrDefault(false)

    override fun clear() {
        runCatching {
            if (file.exists()) file.delete()
            // A write that was interrupted leaves its staging file behind. Nothing ever reads it,
            // but it holds the same queue, so a clear has to take it too.
            val staging = File(file.path + ".tmp")
            if (staging.exists()) staging.delete()
            // A delete can fail. An empty snapshot is then the next best thing: load() returns it,
            // and the restore has nothing to put back.
            if (file.exists()) save(QueueSnapshot())
        }
    }
}

/**
 * When a checkpoint is worth a write. Five seconds of movement, or anything that changes the shape
 * of the queue (pause, track change, shuffle, repeat), which is when the position would otherwise be
 * lost for good.
 */
object QueueCheckpoint {
    const val DELTA_MS = 5_000L

    fun due(lastSavedMs: Long, currentMs: Long, force: Boolean = false): Boolean =
        force || lastSavedMs < 0L || kotlin.math.abs(currentMs - lastSavedMs) >= DELTA_MS
}

/**
 * Putting the album back together after shuffle.
 *
 * Returns the items in [savedOrder] when that order still describes exactly these queue entries,
 * and null when the queue has changed underneath (a track was added or removed), because then the
 * saved order no longer means anything and guessing would be worse than leaving it shuffled.
 */
object ShuffleRestore {

    fun restore(savedOrder: List<String>, items: List<QueueItem>): List<QueueItem>? {
        if (savedOrder.isEmpty() || items.isEmpty()) return null
        if (savedOrder.size != items.size) return null
        val byId = items.groupBy { it.mediaId }
        if (savedOrder.toSet() != items.map { it.mediaId }.toSet()) return null
        if (byId.values.any { it.size > 1 } && savedOrder.distinct().size != savedOrder.size) return null
        val restored = savedOrder.mapNotNull { id -> byId[id]?.firstOrNull() }
        return if (restored.size == items.size) restored else null
    }
}
