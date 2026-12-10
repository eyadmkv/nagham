package com.eyadmkv.nagham.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import com.eyadmkv.nagham.data.streaming.SabrByteClock
import com.eyadmkv.nagham.data.streaming.SabrChunkData
import com.eyadmkv.nagham.data.streaming.SabrChunkSource
import com.eyadmkv.nagham.data.streaming.SabrSession
import com.eyadmkv.nagham.data.streaming.StreamFailure
import java.io.IOException
import kotlinx.coroutines.runBlocking

/** A playback failure the player can surface, carrying why it happened. */
class SabrPlaybackException(val failure: StreamFailure, cause: Throwable? = failure) :
    IOException(failure.message, cause)

/**
 * The player's byte stream, served from a SABR session.
 *
 * A SABR session is asked for a media time and then streams the media from there; the player asks
 * for byte offsets and reads forward. This class is the join: it opens a session near the byte
 * position the player wants (see [SabrByteClock]), skips forward to the exact byte, and hands out
 * bytes chunk by chunk. A seek opens a new session, because asking a SABR stream for a different
 * part of the track is the only way to get there.
 *
 * Reads block while a chunk is in flight. That is the DataSource contract (the player calls it on
 * its loading thread, never on the main thread), and it keeps buffering honest: nothing is read
 * ahead of the player by more than the channel in the session holds.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class SabrAudioDataSource(private val session: SabrSession) : BaseDataSource(/* isNetwork = */ true) {

    private val clock = SabrByteClock(session.bitrateBps)

    private var source: SabrChunkSource? = null
    private var chunk: SabrChunkData? = null
    private var offsetInChunk = 0
    private var positionBytes = 0L
    private var remaining = C.LENGTH_UNSET.toLong()
    private var uri: Uri? = null
    private var spec: DataSpec? = null
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        close()
        uri = dataSpec.uri
        spec = dataSpec
        transferInitializing(dataSpec)
        remaining = if (dataSpec.length == C.LENGTH_UNSET.toLong()) C.LENGTH_UNSET.toLong() else dataSpec.length

        openSessionAt(clock.startMsFor(dataSpec.position), dataSpec.position)
        opened = true
        transferStarted(dataSpec)
        return remaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining == 0L) return C.RESULT_END_OF_INPUT
        while (true) {
            val current = chunk ?: return C.RESULT_END_OF_INPUT
            val available = current.bytes.size - offsetInChunk
            if (available > 0) {
                val toCopy = if (remaining == C.LENGTH_UNSET.toLong()) {
                    minOf(available, length)
                } else {
                    minOf(available, length, remaining.toInt())
                }
                if (toCopy <= 0) return C.RESULT_END_OF_INPUT
                System.arraycopy(current.bytes, offsetInChunk, buffer, offset, toCopy)
                offsetInChunk += toCopy
                positionBytes += toCopy
                if (remaining != C.LENGTH_UNSET.toLong()) remaining -= toCopy
                bytesTransferred(toCopy)
                return toCopy
            }
            chunk = pull() ?: return C.RESULT_END_OF_INPUT
            offsetInChunk = 0
        }
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        source?.close()
        source = null
        chunk = null
        offsetInChunk = 0
        if (opened) {
            spec = null
            opened = false
            transferEnded()
        }
    }

    /**
     * Opens a session at [startMs] and leaves [chunk] on the chunk that contains [positionBytes].
     *
     * A session that starts past the requested byte cannot serve it, so it is reopened from the
     * beginning once. That costs a second request and keeps the parser's view of the stream
     * contiguous, which matters more than the request.
     */
    private fun openSessionAt(startMs: Long, positionBytes: Long) {
        source?.close()
        source = session.open(startMs)
        var first = pull()
        if (first != null && first.startRange > positionBytes) {
            source?.close()
            source = session.open(0L)
            first = pull()
        }
        chunk = first
        offsetInChunk = 0
        this.positionBytes = positionBytes
        while (chunk != null && chunkEnd(chunk!!) <= positionBytes) {
            chunk = pull()
            offsetInChunk = 0
        }
        val start = chunk
            ?: throw SabrPlaybackException(StreamFailure.NoPlayableStream("sabr stream ended before the start position"))
        offsetInChunk = (positionBytes - start.startRange).coerceIn(0L, start.bytes.size.toLong()).toInt()
    }

    private fun chunkEnd(chunk: SabrChunkData): Long = chunk.startRange + chunk.bytes.size

    private fun pull(): SabrChunkData? {
        val stream = source ?: return null
        val next = try {
            runBlocking { stream.next() }
        } catch (failure: StreamFailure) {
            throw SabrPlaybackException(failure)
        } catch (io: IOException) {
            throw SabrPlaybackException(StreamFailure.Offline(io), io)
        } catch (error: Throwable) {
            throw SabrPlaybackException(StreamFailure.NoPlayableStream(error.message), error)
        }
        clock.note(next.startRange, next.startMs)
        return next
    }
}
