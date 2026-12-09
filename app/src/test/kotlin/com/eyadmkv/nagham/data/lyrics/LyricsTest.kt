package com.eyadmkv.nagham.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsTest {

    private val plain = """
        [ti:Test]
        [offset:+120]
        [00:12.34]first line
        [00:15.00]second line
        [00:18.50]third line
    """.trimIndent()

    @Test
    fun plainLrcKeepsLineTimingsAndOffset() {
        val lyrics = LrcParser.parse(plain)
        assertEquals(3, lyrics.lines.size)
        assertEquals(12_340L, lyrics.lines[0].startMs)
        assertEquals(15_000L, lyrics.lines[1].startMs)
        assertEquals(120L, lyrics.offsetMs)
        assertEquals("second line", lyrics.lines[1].text)
        assertTrue(!lyrics.wordSynced)
    }

    @Test
    fun lineAtFollowsThePositionWithTheOffsetApplied() {
        val lyrics = LrcParser.parse(plain)
        assertEquals(-1, lyrics.lineAt(1_000))
        assertEquals(0, lyrics.lineAt(12_500))
        assertEquals(1, lyrics.lineAt(15_000 + 120))
        assertEquals(2, lyrics.lineAt(60_000))
    }

    @Test
    fun enhancedLrcCarriesWordTimings() {
        val text = "[00:10.00]<00:10.00>نحن <00:11.00>نجرب <00:12.00>الكلمات"
        val lyrics = LrcParser.parse(text)
        val line = lyrics.lines.single()
        assertEquals("نحن نجرب الكلمات", line.text)
        assertEquals(3, line.words.size)
        assertEquals("نجرب", line.words[1].text)
        assertEquals(11_000L, line.words[1].startMs)
        assertEquals(12_000L, line.words[1].endMs)
        assertTrue(lyrics.wordSynced)
    }

    @Test
    fun wordAtAndProgressTrackTheVoice() {
        val lyrics = LrcParser.parse("[00:10.00]<00:10.00>a <00:11.00>b")
        val line = 0
        assertEquals(-1, lyrics.wordAt(9_000, line))
        assertEquals(0, lyrics.wordAt(10_500, line))
        assertEquals(1, lyrics.wordAt(11_100, line))
        assertEquals(0.5f, lyrics.wordProgress(11_160, line, 1), 0.01f)
    }

    @Test
    fun aTrackWithNoWordsIsNotWordSynced() {
        val lyrics = LrcParser.parse(plain)
        assertEquals(-1, lyrics.wordAt(20_000, 0))
        assertEquals(0f, lyrics.wordProgress(20_000, 0, 0), 0.001f)
    }

    @Test
    fun anOffsetMovesEveryLine() {
        val lyrics = LrcParser.parse(plain).withOffset(1_000)
        assertEquals(0, lyrics.lineAt(13_500))
        assertEquals(1, lyrics.lineAt(16_200))
    }

    // ---- the embedded tag -------------------------------------------------------------------

    private fun id3WithUslt(text: String): ByteArray {
        val body = byteArrayOf(3, 'e'.code.toByte(), 'n'.code.toByte(), 'g'.code.toByte()) +
            "desc".toByteArray(Charsets.ISO_8859_1) + byteArrayOf(0) +
            text.toByteArray(Charsets.ISO_8859_1)
        val frame = "USLT".toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(((body.size shr 24) and 0xFF).toByte(), ((body.size shr 16) and 0xFF).toByte(), ((body.size shr 8) and 0xFF).toByte(), (body.size and 0xFF).toByte()) +
            byteArrayOf(0, 0) + body
        val size = frame.size
        val header = "ID3".toByteArray(Charsets.ISO_8859_1) + byteArrayOf(3, 0, 0) +
            byteArrayOf(((size shr 21) and 0x7F).toByte(), ((size shr 14) and 0x7F).toByte(), ((size shr 7) and 0x7F).toByte(), (size and 0x7F).toByte())
        return header + frame
    }

    @Test
    fun readsUsltFromAnId3Tag() {
        val bytes = id3WithUslt("[00:01.00]hello\n[00:02.00]world")
        val text = TagLyrics.embedded(bytes)
        assertTrue("got $text", text!!.contains("hello"))
        assertEquals(2, LrcParser.parse(text).lines.size)
    }

    @Test
    fun aFileWithNoTagHasNoEmbeddedLyrics() {
        assertNull(TagLyrics.embedded("not a tag at all".toByteArray()))
    }

    @Test
    fun readsTheVorbisComment() {
        val vendor = "test".toByteArray(Charsets.UTF_8)
        val entry = "LYRICS=[00:01.00]words".toByteArray(Charsets.UTF_8)
        val comment = byteArrayOf(vendor.size.toByte(), 0, 0, 0) + vendor +
            byteArrayOf(1, 0, 0, 0) +
            byteArrayOf(entry.size.toByte(), 0, 0, 0) + entry
        val block = byteArrayOf(0x84.toByte(), ((comment.size shr 16) and 0xFF).toByte(), ((comment.size shr 8) and 0xFF).toByte(), (comment.size and 0xFF).toByte()) + comment
        val bytes = "fLaC".toByteArray(Charsets.ISO_8859_1) + block
        assertEquals("[00:01.00]words", TagLyrics.embedded(bytes))
    }
}
