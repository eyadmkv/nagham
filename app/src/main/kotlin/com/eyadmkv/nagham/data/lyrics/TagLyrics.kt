package com.eyadmkv.nagham.data.lyrics

import java.nio.charset.Charset

/**
 * The lyrics tag inside the file itself, which is the first place the chain looks and the only
 * one that needs no network (ROADMAP, lyrics §1). ID3v2 `USLT` for MP3 and the Vorbis comment
 * `LYRICS` for FLAC and Ogg. MP4 `©lyr` is not read yet.
 */
object TagLyrics {

    fun embedded(bytes: ByteArray): String? = when {
        startsWith(bytes, "ID3") -> id3(bytes)
        startsWith(bytes, "fLaC") -> flac(bytes)
        startsWith(bytes, "OggS") -> ogg(bytes)
        else -> null
    }

    private fun startsWith(bytes: ByteArray, text: String): Boolean {
        val head = text.toByteArray(Charsets.ISO_8859_1)
        if (bytes.size < head.size) return false
        return head.indices.all { bytes[it] == head[it] }
    }

    // ---- ID3v2 ------------------------------------------------------------------------------

    private fun id3(bytes: ByteArray): String? {
        if (bytes.size < 10) return null
        val version = bytes[3].toInt() and 0xFF
        if (version < 3) return null
        var position = 10
        val end = minOf(bytes.size, position + syncSafe(bytes, 6))
        while (position + 10 <= end) {
            val id = String(bytes, position, 4, Charsets.ISO_8859_1)
            val size = if (version == 4) {
                syncSafe(bytes, position + 4)
            } else {
                bigEndian(bytes, position + 4, 4)
            }
            if (size <= 0) break
            val body = position + 10
            if (body + size > bytes.size) break
            if (id == "USLT") {
                val text = unsynchronisedLyrics(bytes, body, size)
                if (!text.isNullOrBlank()) return text
            }
            position = body + size
        }
        return null
    }

    private fun unsynchronisedLyrics(bytes: ByteArray, start: Int, size: Int): String? {
        if (size < 4) return null
        val encoding = bytes[start].toInt() and 0xFF
        val charset = when (encoding) {
            0 -> Charsets.ISO_8859_1
            1, 2 -> Charsets.UTF_16
            else -> Charsets.UTF_8
        }
        var cursor = start + 4 // encoding + language
        // Skip the content descriptor: terminated by one or two zero bytes depending on encoding.
        val wide = encoding == 1 || encoding == 2
        while (cursor < start + size) {
            val zero = bytes[cursor].toInt() == 0
            val nextZero = cursor + 1 < bytes.size && bytes[cursor + 1].toInt() == 0
            if (wide) {
                if (zero && nextZero) {
                    cursor += 2
                    break
                }
                cursor += 2
            } else {
                if (zero) {
                    cursor += 1
                    break
                }
                cursor += 1
            }
        }
        val length = (start + size - cursor).coerceAtLeast(0)
        if (length == 0) return null
        val raw = bytes.copyOfRange(cursor, cursor + length)
        val text = raw.toString(charset)
        return clean(text)
    }

    private fun syncSafe(bytes: ByteArray, at: Int): Int =
        ((bytes[at].toInt() and 0x7F) shl 21) or
            ((bytes[at + 1].toInt() and 0x7F) shl 14) or
            ((bytes[at + 2].toInt() and 0x7F) shl 7) or
            (bytes[at + 3].toInt() and 0x7F)

    private fun bigEndian(bytes: ByteArray, at: Int, length: Int): Int {
        var value = 0
        for (index in 0 until length) {
            value = (value shl 8) or (bytes[at + index].toInt() and 0xFF)
        }
        return value
    }

    // ---- Vorbis comments (FLAC, Ogg) --------------------------------------------------------

    private fun flac(bytes: ByteArray): String? {
        var position = 4
        while (position + 4 <= bytes.size) {
            val header = bytes[position].toInt() and 0xFF
            val last = header and 0x80 != 0
            val type = header and 0x7F
            val length = bigEndian(bytes, position + 1, 3)
            val body = position + 4
            if (body + length > bytes.size) return null
            if (type == 4) return vorbis(bytes, body, length)
            if (last) return null
            position = body + length
        }
        return null
    }

    /** Ogg puts the Vorbis comment in the first packet of the second page; scan for its magic. */
    private fun ogg(bytes: ByteArray): String? {
        var index = 0
        val magic = byteArrayOf(0x03, 'v'.code.toByte(), 'o'.code.toByte(), 'r'.code.toByte(), 'b'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte())
        while (index + magic.size < bytes.size) {
            var match = true
            for (offset in magic.indices) {
                if (bytes[index + offset] != magic[offset]) {
                    match = false
                    break
                }
            }
            if (match) {
                val vendorAt = index + magic.size
                val vendorLength = littleEndian(bytes, vendorAt, 4)
                val commentAt = vendorAt + 4 + vendorLength
                if (commentAt + 4 > bytes.size) return null
                val commentLength = littleEndian(bytes, commentAt, 4)
                return vorbis(bytes, commentAt + 4, commentLength)
            }
            index++
        }
        return null
    }

    private fun vorbis(bytes: ByteArray, start: Int, length: Int): String? {
        var cursor = start
        val end = minOf(bytes.size, start + length)
        if (cursor + 4 > end) return null
        val vendorLength = littleEndian(bytes, cursor, 4)
        cursor += 4 + vendorLength
        if (cursor + 4 > end) return null
        val count = littleEndian(bytes, cursor, 4)
        cursor += 4
        repeat(count) {
            if (cursor + 4 > end) return null
            val size = littleEndian(bytes, cursor, 4)
            cursor += 4
            if (cursor + size > end) return null
            val entry = String(bytes, cursor, size, Charsets.UTF_8)
            cursor += size
            val key = entry.substringBefore('=')
            if (key.equals("LYRICS", true) || key.equals("UNSYNCEDLYRICS", true) || key.equals("UNSYNCED LYRICS", true)) {
                val value = entry.substringAfter('=', "")
                if (value.isNotBlank()) return clean(value)
            }
        }
        return null
    }

    private fun littleEndian(bytes: ByteArray, at: Int, length: Int): Int {
        var value = 0
        for (index in length - 1 downTo 0) {
            value = (value shl 8) or (bytes[at + index].toInt() and 0xFF)
        }
        return value
    }

    private fun clean(text: String): String =
        text.trim('\u0000', '\uFEFF', ' ', '\n', '\r')
            .replace("\r\n", "\n")
            .trim()

    /** Kept for callers that already know the charset they are dealing with. */
    internal fun decode(bytes: ByteArray, charset: Charset): String = bytes.toString(charset)
}
