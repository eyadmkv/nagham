package com.eyadmkv.nagham.download

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * The download queue and the rules that keep it honest.
 *
 * Adapted from Metrolist's `DownloadQueuePersistence.kt` and the queue half of
 * `SongDownloadManager.kt` (Metrolist Project (C) 2026, GPL-3.0), modified for Nagham: their
 * manager is 868 lines and owns the service, the notifications and the tag writing, and this keeps
 * only the rules, because those are the part that is easy to get wrong.
 *
 * The rules, each one a bug that was already paid for somewhere:
 *
 * 1. The queue is written to disk **before** an edit is accepted, so a process death cannot lose a
 *    download the person asked for.
 * 2. It is restored **before** the queue starts draining, so nothing starts twice.
 * 3. A task that was running when the process died goes back to queued rather than sitting in a
 *    state nothing will ever finish.
 * 4. A resource gets [maxAttempts] attempts and then it is failed, not retried forever.
 * 5. Only validated, complete audio is published: a partial or unreadable file is a failure, never
 *    a download that plays silence at the end.
 * 6. Temporary files never appear in the list the person sees.
 * 7. A completed file survives a later metadata write failing: the audio is the expensive part.
 */
@Serializable
enum class DownloadState { Queued, Running, Done, Failed }

@Serializable
data class DownloadTask(
    val id: String,
    val title: String,
    val artist: String,
    /** Where the finished file goes. The temporary file is this path plus [TEMP_SUFFIX]. */
    val targetPath: String,
    val state: DownloadState = DownloadState.Queued,
    val attempts: Int = 0,
    val bytes: Long = 0L,
    val totalBytes: Long = 0L,
    val error: String? = null,
    /**
     * Where the finished file lives in the media collection, once it has been published there.
     * Null on a task that has not finished, and on one that finished but could not be added to
     * the library - the audio is still on the device in that case, under [targetPath].
     */
    val publishedUri: String? = null,
) {
    /** The temporary file this task writes into before it is validated and renamed. */
    val tempPath: String get() = targetPath + TEMP_SUFFIX

    companion object {
        const val TEMP_SUFFIX: String = ".part"
    }
}

/** Where the queue lives between runs. One implementation writes a file, tests use memory. */
interface DownloadStore {
    fun load(): List<DownloadTask>
    fun save(tasks: List<DownloadTask>)
}

/** A JSON file: small, readable when something goes wrong, and no schema to migrate yet. */
class FileDownloadStore(private val file: java.io.File) : DownloadStore {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    /**
     * Named, not looked up by type. This is the exact call that crashed 1.0.16 on open: the
     * serializer plugin was missing, `encodeToString(tasks)` fell back to a reflective lookup of
     * `List<DownloadTask>`, and kotlinx threw "Serializer for class 'wg0' is not found" while the
     * first composition was restoring the queue.
     */
    private val taskListSerializer = ListSerializer(DownloadTask.serializer())

    override fun load(): List<DownloadTask> = runCatching {
        if (!file.exists()) emptyList() else json.decodeFromString(taskListSerializer, file.readText())
    }.getOrDefault(emptyList())

    override fun save(tasks: List<DownloadTask>) {
        // A disk that refuses the write is a lost queue, not a reason to take the app down.
        runCatching {
            file.parentFile?.mkdirs()
            // Write beside the real file and rename, so a crash mid-write cannot leave half a queue.
            val temp = java.io.File(file.path + ".tmp")
            temp.writeText(json.encodeToString(taskListSerializer, tasks))
            if (!temp.renameTo(file)) {
                file.writeText(temp.readText())
                temp.delete()
            }
        }
    }
}

class DownloadQueue(
    private val store: DownloadStore,
    private val maxAttempts: Int = 3,
) {

    private val tasks = LinkedHashMap<String, DownloadTask>()

    /** What the Downloads screen shows: queued and running and done, never temporary files. */
    val visible: List<DownloadTask>
        get() = tasks.values.filter { it.state == DownloadState.Queued || it.state == DownloadState.Running || it.state == DownloadState.Done }

    val failed: List<DownloadTask> get() = tasks.values.filter { it.state == DownloadState.Failed }

    fun task(id: String): DownloadTask? = tasks[id]

    /**
     * Loads the queue and puts anything that was mid-flight back in line. Called once, before
     * anything starts draining, so a restore cannot race a start.
     */
    fun restore() {
        tasks.clear()
        store.load().forEach { saved ->
            val repaired = if (saved.state == DownloadState.Running) {
                saved.copy(state = DownloadState.Queued, bytes = 0L)
            } else {
                saved
            }
            tasks[repaired.id] = repaired
        }
        persist()
    }

    /** Adds a download. The queue is on disk before this returns. */
    fun enqueue(task: DownloadTask) {
        if (tasks.containsKey(task.id)) return
        tasks[task.id] = task.copy(state = DownloadState.Queued, attempts = 0, bytes = 0L, error = null)
        persist()
    }

    /**
     * The next task to run, marking it running on disk so a crash cannot silently drop it.
     * [except] lets one pass over the queue give each task a single attempt: a failure puts the
     * task back in line, and without this the same task would be retried three times in a row
     * before the person saw anything happen.
     */
    fun next(except: Set<String> = emptySet()): DownloadTask? {
        val task = tasks.values.firstOrNull { it.state == DownloadState.Queued && it.id !in except } ?: return null
        val running = task.copy(state = DownloadState.Running, bytes = 0L, error = null)
        tasks[task.id] = running
        persist()
        return running
    }

    /** Progress is not persisted on every tick: only the state changes are worth a write. */
    fun onProgress(id: String, bytes: Long, totalBytes: Long) {
        val task = tasks[id] ?: return
        tasks[id] = task.copy(bytes = bytes, totalBytes = if (totalBytes > 0) totalBytes else task.totalBytes)
    }

    /**
     * The bytes are complete and validated. Anything short of that is a failure: publishing a file
     * that does not decode is worse than not having it.
     */
    fun onComplete(id: String, validated: Boolean) {
        val task = tasks[id] ?: return
        if (validated) {
            tasks[id] = task.copy(state = DownloadState.Done, error = null)
        } else {
            fail(task, "the file did not validate")
        }
        persist()
    }

    /**
     * One failed attempt. Returns true when the task will be retried, so the caller knows whether
     * to hand it back to the resolver; false when it is spent.
     */
    fun onFailure(id: String, error: String): Boolean {
        val task = tasks[id] ?: return false
        val retrying = fail(task, error)
        persist()
        return retrying
    }

    /** The media collection's uri for a finished download: where the library will find it. */
    fun onPublished(id: String, uri: String) {
        val task = tasks[id] ?: return
        tasks[id] = task.copy(publishedUri = uri, error = null)
        persist()
    }

    /**
     * A download that finished but could not be added to the library. The audio is on the device
     * and the row says so, rather than the app reporting a success nobody can see.
     */
    fun onNotInLibrary(id: String) {
        val task = tasks[id] ?: return
        tasks[id] = task.copy(error = "saved on this device, not added to the library")
        persist()
    }

    /** The person removed it, or the file is gone: forget it entirely. */
    fun remove(id: String) {
        tasks.remove(id)
        persist()
    }

    /**
     * A completed download whose tag or metadata write failed afterwards. The audio stays: it is
     * the expensive part and it plays.
     */
    fun onMetadataFailure(id: String) {
        val task = tasks[id] ?: return
        if (task.state == DownloadState.Done) tasks[id] = task.copy(error = "metadata not written")
    }

    private fun fail(task: DownloadTask, error: String): Boolean {
        val attempts = task.attempts + 1
        return if (attempts >= maxAttempts) {
            tasks[task.id] = task.copy(state = DownloadState.Failed, attempts = attempts, error = error)
            false
        } else {
            tasks[task.id] = task.copy(state = DownloadState.Queued, attempts = attempts, bytes = 0L, error = error)
            true
        }
    }

    private fun persist() = store.save(tasks.values.toList())
}
