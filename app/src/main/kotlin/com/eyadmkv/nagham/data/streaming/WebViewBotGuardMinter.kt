package com.eyadmkv.nagham.data.streaming

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.metrolist.innertubex.extraction.potoken.parseAttestationChallengeData
import com.metrolist.innertubex.extraction.potoken.parseAttestationInterpreterUrl
import com.metrolist.innertubex.extraction.potoken.parseIntegrityTokenData
import com.metrolist.innertubex.extraction.potoken.parseWebPageAttestationContext
import com.metrolist.innertubex.extraction.potoken.requireTrustedAttestationInterpreterUrl
import com.metrolist.innertubex.extraction.potoken.u8ToBase64
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive

/**
 * The WebView half of the token service: a hidden page that runs YouTube's own BotGuard
 * interpreter and hands back tokens.
 *
 * The flow is four steps and each one is a separate failure:
 *
 *  1. the watch page returns the attestation challenge (no challenge = the page shape changed);
 *  2. the interpreter script for that challenge is fetched from google.com;
 *  3. the interpreter runs in the WebView and produces a snapshot;
 *  4. the snapshot is exchanged for an integrity token, and the integrity token becomes a minter.
 *
 * Everything that is not JavaScript runs here in Kotlin. The page never sees the network and never
 * sees a token in a URL.
 *
 * A WebView that dies (renderer exit, low memory) is thrown away and rebuilt on the next mint; the
 * caller only ever sees a failure, never a half-dead page.
 */
class WebViewBotGuardMinter(private val context: Context) : PoTokenMinter {

    private val main = Handler(Looper.getMainLooper())
    private val gate = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { isLenient = true }

    private var view: WebView? = null
    private var ready: CompletableDeferred<Unit>? = null
    private var failure: String? = null
    private var userAgent: String = DEFAULT_USER_AGENT
    private var closed = false

    override suspend fun mint(videoId: String, visitorData: String): RawPoToken = gate.withLock {
        ensureReady(visitorData)
        // The player request token is bound to the visitor, the streaming token to the video.
        val playerToken = evaluateToken(visitorData)
        val streamingToken = evaluateToken(videoId)
        RawPoToken(playerToken, streamingToken, visitorData)
    }

    override suspend fun invalidateAttestation() {
        gate.withLock { destroy() }
    }

    override suspend fun close() {
        closed = true
        gate.withLock { destroy() }
        scope.cancel()
    }

    // ------------------------------------------------------------------ setup

    private suspend fun ensureReady(visitorData: String) {
        if (closed) throw StreamFailure.TokenRequired(IllegalStateException("minter closed"))
        val existing = ready
        if (existing != null && existing.isCompleted && !existing.isCancelled && failure == null) return

        destroy()
        failure = null
        val deferred = CompletableDeferred<Unit>()
        ready = deferred

        withContext(Dispatchers.Main) {
            val web = createView(visitorData)
            view = web
            val html = context.assets.open(ASSET).bufferedReader().use { it.readText() }
            val bootstrap = html.replaceFirst("</script>", "\nNaghamTokens.start();</script>")
            web.loadDataWithBaseURL(PAGE_ORIGIN, bootstrap, "text/html", "utf-8", null)
        }

        try {
            withTimeout(INIT_TIMEOUT_MS) { deferred.await() }
        } catch (timeout: Throwable) {
            destroy()
            throw StreamFailure.TokenRequired(IllegalStateException(failure ?: "attestation timed out", timeout))
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createView(visitorData: String): WebView {
        val web = WebView(context)
        web.settings.apply {
            javaScriptEnabled = true
            // The page is a local asset; it never loads anything itself.
            blockNetworkLoads = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
        }
        userAgent = web.settings.userAgentString ?: DEFAULT_USER_AGENT
        web.addJavascriptInterface(Bridge(visitorData), BRIDGE)
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                fail("renderer exited")
                return true
            }
        }
        return web
    }

    private fun destroy() {
        val web = view ?: return
        view = null
        // Whoever is waiting is told the page is gone. Nulling the deferred first left that awaiter
        // with nothing to complete it, so it sat until its 20 s timeout on every teardown.
        ready?.completeExceptionally(IllegalStateException(failure ?: "attestation stopped"))
        ready = null
        main.post {
            runCatching {
                web.loadUrl("about:blank")
                web.removeJavascriptInterface(BRIDGE)
                web.removeAllViews()
                web.destroy()
            }
        }
    }

    private fun fail(reason: String) {
        if (failure == null) failure = reason
        ready?.completeExceptionally(IllegalStateException(reason))
    }

    // -------------------------------------------------------------- the bridge

    /**
     * The page calls in here at each step. The Kotlin side does the network work and then calls
     * back into the page, so a slow request never blocks the WebView's thread.
     */
    inner class Bridge(private val visitorData: String) {

        @JavascriptInterface
        fun start() {
            scope.launchSafely {
                val page = httpGet(watchPageUrl(), mapOf("X-Goog-Visitor-Id" to visitorData, "Cookie" to CONSENT_COOKIE))
                val attestation = parseWebPageAttestationContext(page)
                val interpreterUrl = requireTrustedAttestationInterpreterUrl(
                    parseAttestationInterpreterUrl(attestation.challenge),
                )
                val interpreter = httpGet(interpreterUrl, emptyMap())
                val challenge = parseAttestationChallengeData(attestation.challenge, interpreter)
                val eventId = JsonPrimitive(attestation.eventId).toString()
                evaluate(
                    """
                    try {
                      globalThis.yt = { config_: { EVENT_ID: $eventId } };
                      window.yt = globalThis.yt;
                      naghamRunBotGuard($challenge)
                        .then(function (response) { NaghamTokens.onSnapshot(response); })
                        .catch(function (error) { NaghamTokens.onError(String(error)); });
                    } catch (error) { NaghamTokens.onError(String(error)); }
                    """.trimIndent(),
                )
            }
        }

        @JavascriptInterface
        fun onSnapshot(botguardResponse: String) {
            scope.launchSafely {
                val integrity = parseIntegrityTokenData(httpPostGenerateIt(botguardResponse))
                evaluate(
                    """
                    naghamCreateMinter(${integrity.tokenJavaScript})
                      .then(function () { NaghamTokens.onReady(); })
                      .catch(function (error) { NaghamTokens.onError(String(error)); });
                    """.trimIndent(),
                )
            }
        }

        @JavascriptInterface
        fun onReady() {
            ready?.complete(Unit)
        }

        @JavascriptInterface
        fun onError(message: String) {
            fail(message.take(200))
        }
    }

    /** Runs one attestation step off the main thread; any failure becomes a token failure. */
    private fun CoroutineScope.launchSafely(block: suspend () -> Unit) {
        launch {
            try {
                block()
            } catch (error: Throwable) {
                fail(error.message ?: error::class.simpleName ?: "attestation failed")
            }
        }
    }

    private fun evaluate(script: String) {
        main.post { view?.evaluateJavascript(script, null) }
    }

    /** Runs one mint in the page and waits for the byte list it returns. */
    private suspend fun evaluateToken(identifier: String): String {
        val quoted = JsonPrimitive(identifier).toString()
        val raw = withTimeout(TOKEN_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                main.post {
                    val web = view
                    if (web == null) {
                        continuation.resume("")
                        return@post
                    }
                    web.evaluateJavascript("naghamToken($quoted)") { value ->
                        continuation.resume(value ?: "")
                    }
                }
            }
        }
        val bytes = decodeJsString(raw)
        if (bytes.isBlank()) throw StreamFailure.TokenRequired(IllegalStateException("empty token from page"))
        return runCatching { u8ToBase64(bytes) }
            .getOrElse { throw StreamFailure.TokenRequired(it) }
    }

    /** evaluateJavascript returns a JSON string literal; unwrap it and drop the surrounding quotes. */
    private fun decodeJsString(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isEmpty() || trimmed == "null") return ""
        return runCatching {
            (json.parseToJsonElement(trimmed) as? JsonPrimitive)?.content.orEmpty()
        }.getOrElse { trimmed.trim('"') }
    }

    // ------------------------------------------------------------- the network

    private fun watchPageUrl(): String = "$WATCH_PAGE?v=$CHALLENGE_VIDEO_ID&app=desktop"

    private fun httpGet(url: String, headers: Map<String, String>): String = open(url, "GET", headers, null)

    private fun httpPostGenerateIt(botguardResponse: String): String {
        val body = "[\"$REQUEST_KEY\",${JsonPrimitive(botguardResponse).toString()}]"
        return open(
            GENERATE_IT_URL,
            "POST",
            mapOf(
                "Content-Type" to "application/json+protobuf",
                "Accept" to "application/json",
                "x-goog-api-key" to GOOGLE_API_KEY,
                "x-user-agent" to "grpc-web-javascript/0.1",
            ),
            body,
        )
    }

    private fun open(url: String, method: String, headers: Map<String, String>, body: String?): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", userAgent)
            headers.forEach { (key, value) -> setRequestProperty(key, value) }
            if (body != null) {
                doOutput = true
                outputStream.use { it.write(body.toByteArray()) }
            }
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("http $status from ${URL(url).host}")
            }
            if (text.isBlank()) throw IllegalStateException("empty response from ${URL(url).host}")
            if (text.length > MAX_BODY_CHARS) throw IllegalStateException("oversized response")
            return text
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val ASSET = "po_token.html"
        const val BRIDGE = "NaghamTokens"
        const val PAGE_ORIGIN = "https://www.youtube.com"
        const val WATCH_PAGE = "https://www.youtube.com/watch"
        const val GENERATE_IT_URL = "https://www.youtube.com/api/jnn/v1/GenerateIT"
        const val CONSENT_COOKIE = "SOCS=CAI"

        /** The web player's own request key and API key: public values the page sends itself. */
        const val REQUEST_KEY = "O43z0dpjhgX20SCx4KAo"
        const val GOOGLE_API_KEY = "AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw"

        /** The challenge is bound to a video; any stable public one works, so a fixed id is used. */
        const val CHALLENGE_VIDEO_ID = "dQw4w9WgXcQ"

        const val INIT_TIMEOUT_MS = 20_000L
        const val TOKEN_TIMEOUT_MS = 8_000L
        const val MAX_BODY_CHARS = 8 * 1024 * 1024

        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0.0.0 Mobile Safari/537.36"
    }
}
