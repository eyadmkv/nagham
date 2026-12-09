package com.eyadmkv.nagham.data.streaming

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Test

class StreamResolverTest {

    private var now = 1_000_000L

    private fun audio(videoId: String, client: String = "WEB_REMIX", lifetimeMs: Long? = 6 * 60 * 60 * 1000L) =
        ResolvedAudio(
            videoId = videoId,
            url = "https://rr1.example/$videoId?sig=1",
            mimeType = "audio/mp4",
            expiresAtMs = lifetimeMs?.let { now + it },
            client = client,
        )

    @Test
    fun `concurrent asks for one id extract once`() = runTest {
        var calls = 0
        val source = StreamSource { id, _, _ ->
            calls++
            audio(id)
        }
        val resolver = StreamResolver(source, this, clock = { now })

        val results = (1..5).map { async { resolver.resolve("abc") } }.awaitAll()

        assertThat(calls).isEqualTo(1)
        assertThat(results.all { it.isSuccess }).isTrue()
    }

    @Test
    fun `a stream is reused while its url has time left`() = runTest {
        var calls = 0
        val source = StreamSource { id, _, _ -> calls++; audio(id) }
        val resolver = StreamResolver(source, this, clock = { now })

        resolver.resolve("abc")
        now += 60 * 60 * 1000L
        resolver.resolve("abc")

        assertThat(calls).isEqualTo(1)
    }

    @Test
    fun `a stream is re-resolved once it nears its expiry`() = runTest {
        var calls = 0
        val source = StreamSource { id, _, _ -> calls++; audio(id, lifetimeMs = 5 * 60 * 1000L) }
        val resolver = StreamResolver(source, this, clock = { now }, freshnessSkewMs = 60_000L)

        resolver.resolve("abc")
        now += 5 * 60 * 1000L
        resolver.resolve("abc")

        assertThat(calls).isEqualTo(2)
    }

    @Test
    fun `a removed track is remembered for minutes, never for good`() = runTest {
        var calls = 0
        val source = StreamSource { _, _, _ -> calls++; throw StreamFailure.Gone("deleted") }
        val resolver = StreamResolver(source, this, clock = { now }, forgottenAfterMs = 10 * 60 * 1000L)

        val first = resolver.resolve("abc")
        val second = resolver.resolve("abc")
        now += 11 * 60 * 1000L
        resolver.resolve("abc")

        assertThat(first.exceptionOrNull()).isInstanceOf(StreamFailure.Gone::class.java)
        assertThat(second.exceptionOrNull()).isInstanceOf(StreamFailure.Gone::class.java)
        assertThat(calls).isEqualTo(2)
    }

    @Test
    fun `a token problem is not remembered as a song state`() = runTest {
        var calls = 0
        val source = StreamSource { id, _, _ ->
            calls++
            if (calls == 1) throw StreamFailure.TokenRequired() else audio(id)
        }
        val resolver = StreamResolver(source, this, clock = { now })

        val first = resolver.resolve("abc")
        val second = resolver.resolve("abc")

        assertThat(first.exceptionOrNull()).isInstanceOf(StreamFailure.TokenRequired::class.java)
        assertThat(second.isSuccess).isTrue()
        assertThat(calls).isEqualTo(2)
    }

    @Test
    fun `a refused client is retried once without it, then skipped`() = runTest {
        val asked = mutableListOf<Set<String>>()
        var calls = 0
        val source = StreamSource { id, excluded, _ ->
            asked += excluded
            calls++
            if (calls == 1) throw StreamFailure.ClientRejected("TVHTML5", "403") else audio(id)
        }
        val resolver = StreamResolver(source, this, clock = { now }, clientCooldownMs = 5 * 60 * 1000L)

        val result = resolver.resolve("abc")
        resolver.resolve("def")

        assertThat(result.isSuccess).isTrue()
        assertThat(asked.first()).isEmpty()
        assertThat(asked[1]).contains("TVHTML5")
        assertThat(asked[2]).contains("TVHTML5")
    }

    @Test
    fun `offline is returned and nothing is remembered`() = runTest {
        var calls = 0
        val source = StreamSource { id, _, _ ->
            calls++
            if (calls == 1) throw StreamFailure.Offline() else audio(id)
        }
        val resolver = StreamResolver(source, this, clock = { now })

        assertThat(resolver.resolve("abc").exceptionOrNull()).isInstanceOf(StreamFailure.Offline::class.java)
        assertThat(resolver.resolve("abc").isSuccess).isTrue()
    }

    @Test
    fun `a progressive retry skips the sabr attempt`() = runTest {
        val asked = mutableListOf<Boolean>()
        val source = StreamSource { id, _, preferProgressive ->
            asked += preferProgressive
            audio(id)
        }
        val resolver = StreamResolver(source, this, clock = { now })

        resolver.resolve("abc")
        resolver.forget("abc")
        resolver.resolve("abc", preferProgressive = true)

        assertThat(asked).containsExactly(false, true).inOrder()
    }
}
