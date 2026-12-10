/*
 * Nagham - a music player for Android.
 * Copyright (C) 2026 Eyad Mohammed
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version. See LICENSE.
 *
 * Lifted from BitChord, commit 06b6585, app/src/main/java/com/music/bitchord/auth/
 * YtMusicLoginScreen.kt. Modifications: the channel-switch mode, the WebView configuration hook and
 * the debug logging are dropped (Nagham has one session and no account switcher yet); package
 * changed. Date: 2026-12-10.
 */
package com.eyadmkv.nagham.ui.auth

import android.annotation.SuppressLint
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.eyadmkv.nagham.data.auth.AuthStore
import com.eyadmkv.nagham.data.auth.BrowserSession
import com.eyadmkv.nagham.data.auth.CapturedSession
import com.eyadmkv.nagham.data.auth.normalizeDataSyncId
import com.eyadmkv.nagham.data.web.QuietWebChromeClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

private const val MUSIC_ORIGIN = "https://music.youtube.com"

private const val LOGIN_URL =
    "https://accounts.google.com/ServiceLogin" +
        "?ltmpl=music&service=youtube&prompt=select_account" +
        "&continue=https%3A%2F%2Fmusic.youtube.com%2F"

private const val TAG = "Nagham"

/**
 * In-app Google sign-in for YouTube Music.
 *
 * The standard Google web login is loaded with `continue=music.youtube.com`. The listener
 * authenticates directly against accounts.google.com - 2FA, passkeys and the rest all work, because
 * it is the real page - and when Google redirects back to YouTube Music the session is taken from
 * the live page's own `ytcfg`. The credential never passes through app code.
 *
 * Arriving on a signed-in page only enables confirmation; nothing is captured until the host asks
 * for it through [captureRequest], so a multiple-channel account has time to choose its identity.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YtMusicLoginScreen(
    onCaptured: (CapturedSession) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Raise to take the session from the page as it stands. Ignored at its initial value, so
     * arriving on the screen does not capture anything.
     */
    captureRequest: Int = 0,
    /** Told when a capture was asked for and there was no session to take. */
    onCaptureUnavailable: () -> Unit = {},
    /** True once a signed-in YouTube Music page is available for confirmation. */
    onPageReady: (Boolean) -> Unit = {},
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    val currentOnCaptured by rememberUpdatedState(onCaptured)
    val currentOnUnavailable by rememberUpdatedState(onCaptureUnavailable)
    val currentOnPageReady by rememberUpdatedState(onPageReady)

    LaunchedEffect(captureRequest) {
        if (captureRequest == 0) return@LaunchedEffect
        val view = webView
        if (view == null) currentOnUnavailable()
        else captureFrom(view, currentOnCaptured, currentOnUnavailable)
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            BrowserSession.clearGoogleCookies()
            WebView(context).apply {
                clearCache(true)
                clearHistory()
                clearFormData()
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webChromeClient = QuietWebChromeClient()

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        // Reaching the Music origin only enables confirmation. A multi-channel
                        // login can still be waiting for the listener to choose an identity on this
                        // very page, and capturing here is the race that used to save the wrong
                        // channel and close too soon.
                        currentOnPageReady(url?.startsWith(MUSIC_ORIGIN) == true)
                    }
                }

                webView = this
                loadUrl(LOGIN_URL)
            }
        },
    )
}

/**
 * Takes the session from [view], if it is holding one.
 *
 * @return whether there was one to take. False means the cookie jar has no signing secret in it
 *   yet - the page is mid-login, or is not a YouTube page at all - and the caller should leave the
 *   screen open rather than saving something that cannot sign a request.
 */
private fun captureFrom(
    view: WebView,
    onCaptured: (CapturedSession) -> Unit,
    onUnavailable: () -> Unit,
) {
    val cookies = CookieManager.getInstance().getCookie(MUSIC_ORIGIN)
    if (cookies == null || !AuthStore.hasApiSid(cookies)) {
        onUnavailable()
        return
    }
    // Flushed here rather than left to the WebView's own schedule: the screen is usually closing in
    // the next frame, and a cookie jar written after that is a jar the next sign-in reads instead of
    // this one.
    CookieManager.getInstance().flush()

    view.evaluateJavascript(YTCFG_PROBE) { raw ->
        val config = raw.parseConfig()
        val loggedIn = config?.get("loggedIn").let { it is JsonPrimitive && it.content == "true" }
        if (config == null || !loggedIn) {
            Log.w(TAG, "confirmation requested before the page exposed a signed-in identity")
            onUnavailable()
            return@evaluateJavascript
        }
        val pageId = config.string("pageId")
        onCaptured(
            CapturedSession(
                cookie = cookies,
                // A delegated identity is the most specific answer the live page can give.
                // Otherwise normalise its DATASYNC_ID.
                dataSyncId = pageId ?: normalizeDataSyncId(config.string("dataSyncId")),
                pageId = pageId,
                authUser = config.string("authUser"),
                visitorData = config.string("visitorData"),
                clientVersion = config.string("clientVersion"),
                loggedIn = true,
            ),
        )
    }
}

/**
 * The identity of the page as the page itself has it.
 *
 * Returns an object rather than a string so the WebView serialises it - a probe that stringified its
 * own result would come back double-encoded. A page without `ytcfg` (an error page, a redirect that
 * has not landed) returns null, which is a fine answer and not an error.
 */
private const val YTCFG_PROBE = """
(function () {
  try {
    if (!window.ytcfg || !window.ytcfg.get) return null;
    var get = function (key) {
      var value = window.ytcfg.get(key);
      return (value === undefined || value === null || value === '') ? null : String(value);
    };
    return {
      loggedIn: String(!!window.ytcfg.get('LOGGED_IN')),
      pageId: get('DELEGATED_SESSION_ID'),
      dataSyncId: get('DATASYNC_ID'),
      authUser: get('SESSION_INDEX'),
      visitorData: get('VISITOR_DATA'),
      clientVersion: get('INNERTUBE_CLIENT_VERSION')
    };
  } catch (e) {
    return null;
  }
})()
"""

private val json = Json { ignoreUnknownKeys = true }

/** The probe's result, or null for anything that is not the object it promises. */
private fun String?.parseConfig(): JsonObject? =
    this?.let { runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull() }

private fun JsonObject.string(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
