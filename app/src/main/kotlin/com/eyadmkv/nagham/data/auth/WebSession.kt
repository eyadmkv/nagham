/*
 * Nagham - a music player for Android.
 * Copyright (C) 2026 Eyad Mohammed
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version. See LICENSE.
 *
 * Lifted from BitChord, commit 06b6585, app/src/main/java/com/music/bitchord/auth/WebSession.kt.
 * Modifications: the channel-switch mode is dropped (Nagham has one session and no account
 * switcher yet), so only the sign-in path and the cookie-jar helpers are kept; package and log tag
 * changed. Date: 2026-12-10.
 */
package com.eyadmkv.nagham.data.auth

import android.util.Log
import android.webkit.CookieManager

/**
 * A session lifted out of the in-app browser: the cookie, plus who the page being looked at says
 * it is.
 *
 * The identity fields come from the live page's `ytcfg` rather than from a later server-side fetch
 * of the shell, and that is the entire point. Which channel YouTube Music serves by default is not
 * a question this app gets to answer, but which channel the page in front of the listener is
 * currently showing is not a question at all - it is written down in the page.
 *
 * Individual identity fields are nullable because a personal viewer need not have a channel. The
 * capture itself is accepted only from a page whose config says it is signed in.
 */
data class CapturedSession(
    val cookie: String,
    /** `DELEGATED_SESSION_ID` - set only while a brand channel is selected. */
    val pageId: String?,
    /** Active identity used as `context.user.onBehalfOfUser`. */
    val dataSyncId: String?,
    /** `SESSION_INDEX` - which Google account in the cookie jar. */
    val authUser: String?,
    val visitorData: String?,
    val clientVersion: String?,
    val loggedIn: Boolean,
)

/**
 * `DATASYNC_ID` arrives as `channel-id||hash`; the identity YouTube wants on behalf of is the part
 * after the separator. A value with no separator is taken as it stands.
 */
internal fun normalizeDataSyncId(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return value.substringAfter("||").takeIf { it.isNotBlank() } ?: value
}

/**
 * The WebView's own cookie jar, which is not the app's.
 *
 * These are separate stores and the difference is invisible until it bites: signing out of Nagham
 * forgets the cookie the app makes requests with, and leaves the browser's copy untouched. The next
 * sign-in then loads accounts.google.com, is recognised immediately, redirects straight through to
 * music.youtube.com and hands back a cookie for the account that was just signed out of.
 */
internal object BrowserSession {

    private const val TAG = "Nagham"

    /**
     * Makes the in-app YouTube page use a saved account without asking Google to sign any account
     * out: the jar is replaced with the saved snapshot before YouTube Music loads.
     */
    fun installGoogleCookies(cookieHeader: String) {
        clearGoogleCookies()
        val manager = runCatching { CookieManager.getInstance() }.getOrElse {
            Log.w(TAG, "no cookie manager to restore: ${it.message}")
            return
        }
        val entries = cookieHeader.split(';').mapNotNull { entry ->
            val name = entry.substringBefore('=').trim()
            val value = entry.substringAfter('=', "").trim()
            if (name.isEmpty() || value.isEmpty()) null else "$name=$value; Path=/; Secure"
        }
        YOUTUBE_ORIGINS.forEach { origin ->
            entries.forEach { cookie -> manager.setCookie(origin, cookie) }
        }
        runCatching { manager.flush() }
        Log.d(TAG, "restored ${entries.size} browser cookies")
    }

    /**
     * Forgets the Google login the in-app browser is holding.
     *
     * Google's cookies only, by name, rather than `removeAllCookies`: there is no per-domain removal
     * in the API, so each cookie is overwritten with an expired one of the same name. Best effort
     * throughout - CookieManager needs a WebView provider, and on a device without one that is a
     * reason for the next sign-in to be less convenient, not a reason for signing out to crash.
     */
    fun clearGoogleCookies() {
        val manager = runCatching { CookieManager.getInstance() }.getOrElse {
            Log.w(TAG, "no cookie manager to clear: ${it.message}")
            return
        }
        var cleared = 0
        GOOGLE_ORIGINS.forEach { origin ->
            val jar = manager.getCookie(origin) ?: return@forEach
            val host = origin.substringAfter("://")
            jar.split(';').forEach { entry ->
                val name = entry.substringBefore('=').trim()
                if (name.isEmpty()) return@forEach
                // Both the host-only and the domain-wide form: a cookie set on `.google.com` is not
                // removed by expiring it on the host, and which of the two a cookie used is not
                // recorded here.
                val expired = "$name=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Max-Age=0"
                manager.setCookie(origin, "$expired; Path=/")
                manager.setCookie(origin, "$expired; Path=/; Domain=$host")
                manager.setCookie(origin, "$expired; Path=/; Domain=.$host")
                manager.setCookie(origin, "$expired; Path=/accounts")
                manager.setCookie(origin, "$expired; Path=/ServiceLogin")
                cleared++
            }
        }
        runCatching {
            val storage = android.webkit.WebStorage.getInstance()
            GOOGLE_ORIGINS.forEach { origin -> storage.deleteOrigin(origin) }
            manager.flush()
        }
        Log.d(TAG, "cleared $cleared browser cookies for Google")
    }

    private val GOOGLE_ORIGINS = listOf(
        "https://music.youtube.com",
        "https://www.youtube.com",
        "https://youtube.com",
        "https://accounts.google.com",
        "https://www.google.com",
        "https://google.com",
    )

    private val YOUTUBE_ORIGINS = listOf(
        "https://music.youtube.com",
        "https://www.youtube.com",
        "https://youtube.com",
    )
}
