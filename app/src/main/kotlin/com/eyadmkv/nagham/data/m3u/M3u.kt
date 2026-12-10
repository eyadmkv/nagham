package com.eyadmkv.nagham.data.m3u

import com.eyadmkv.nagham.data.model.Track

/**
 * Playlists travel as extended M3U (`.m3u8`, UTF-8), the format every player reads.
 * Export writes absolute paths so the file is still usable outside Nagham; import reads both
 * `#EXTINF` lines and bare paths, and tolerates the CRLF endings Windows tools leave behind.
 */
object M3u {

    fun write(tracks: List<Track>): String = buildString {
        appendLine("#EXTM3U")
        tracks.forEach { track ->
            val seconds = (track.durationMs / 1000).toInt()
            appendLine("#EXTINF:$seconds,${track.artist} - ${track.title}")
            appendLine(track.path)
        }
    }

    /** The entries of a playlist file, in order: absolute paths, or names when no path is present. */
    fun read(text: String): List<String> {
        val entries = mutableListOf<String>()
        var pendingTitle: String? = null
        text.lineSequence().forEach { raw ->
            val line = raw.trim().trimEnd('\r')
            when {
                line.isEmpty() || line.startsWith("#EXTM3U") -> Unit
                line.startsWith("#EXTINF:") -> {
                    // `#EXTINF:226,Artist - Title`
                    pendingTitle = line.substringAfter(',', "").trim().ifBlank { null }
                }
                line.startsWith("#") -> Unit
                else -> {
                    entries += line
                    pendingTitle = null
                }
            }
        }
        return entries
    }

    /**
     * Every entry with the "Artist - Title" line that introduced it, in one pass.
     *
     * A file from another player usually holds relative paths, and those name nothing on this
     * device; the title beside each one is what makes the import land. The old reader parsed
     * that title and threw it away.
     */
    fun readWithTitles(text: String): List<Pair<String, String?>> {
        val entries = mutableListOf<Pair<String, String?>>()
        var pendingTitle: String? = null
        text.lineSequence().forEach { raw ->
            val line = raw.trim().trimEnd('\r')
            when {
                line.isEmpty() || line.startsWith("#EXTM3U") -> Unit
                line.startsWith("#EXTINF:") ->
                    pendingTitle = line.substringAfter(',', "").trim().ifBlank { null }
                line.startsWith("#") -> Unit
                else -> {
                    entries += line to pendingTitle
                    pendingTitle = null
                }
            }
        }
        return entries
    }

    /** The "Artist - Title" a line carried, when the file had one. */
    fun titles(text: String): List<String> =
        text.lineSequence()
            .map { it.trim().trimEnd('\r') }
            .filter { it.startsWith("#EXTINF:") }
            .mapNotNull { it.substringAfter(',', "").trim().ifBlank { null } }
            .toList()
}
