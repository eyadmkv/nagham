/*
 * Nagham - a music player for Android.
 * Copyright (C) 2026 Eyad Mohammed
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version. See LICENSE.
 *
 * Lifted from BitChord, commit 06b6585, app/src/main/java/com/music/bitchord/auth/AuthStore.kt.
 * Modifications: trimmed to one YouTube Music session plus the identity the page reported -
 * BitChord's multi-account registry, profile list, channel-transition journal, Discord, WebDAV and
 * SMB secrets are all dropped because Nagham has none of those features. Package and log tag
 * changed. Date: 2026-12-10.
 */
package com.eyadmkv.nagham.data.auth

import android.content.Context
import android.content.SharedPreferences

/**
 * Encrypted-at-rest storage for the YouTube Music session.
 *
 * What is kept is a session cookie, not a password: the Google password is typed into
 * accounts.google.com inside the WebView and never passes through app code. The cookie does grant
 * full access to the account, so it does not go in the plain settings file, which Android's auto
 * backup copies off the device. See [EncryptedPrefs] for what happens when the Keystore that
 * protects it cannot be used.
 */
class AuthStore(context: Context) {

    private val prefs: SharedPreferences =
        EncryptedPrefs.open(context.applicationContext, "nagham_auth", "nagham_auth_plain")

    /** The cookie header the library sends with every request. */
    var cookie: String?
        get() = prefs.getString(KEY_COOKIE, null)
        set(value) = prefs.edit().apply {
            if (value.isNullOrBlank()) remove(KEY_COOKIE) else putString(KEY_COOKIE, value)
        }.apply()

    /**
     * Which channel the page was showing when the session was taken. `DELEGATED_SESSION_ID`: set
     * only while a brand channel is selected, and only meaningful with this cookie, so it is
     * cleared with it.
     */
    var pageId: String?
        get() = prefs.getString(KEY_PAGE_ID, null)
        private set(value) = put(KEY_PAGE_ID, value)

    /** The identity used as `context.user.onBehalfOfUser`. */
    var dataSyncId: String?
        get() = prefs.getString(KEY_DATASYNC_ID, null)
        private set(value) = put(KEY_DATASYNC_ID, value)

    /** `SESSION_INDEX` - which Google account in the jar. */
    var authUser: String?
        get() = prefs.getString(KEY_AUTH_USER, null)
        private set(value) = put(KEY_AUTH_USER, value)

    var visitorData: String?
        get() = prefs.getString(KEY_VISITOR_DATA, null)
        private set(value) = put(KEY_VISITOR_DATA, value)

    var clientVersion: String?
        get() = prefs.getString(KEY_CLIENT_VERSION, null)
        private set(value) = put(KEY_CLIENT_VERSION, value)

    /** When the session was taken, for the account row. */
    var signedInAtMs: Long
        get() = prefs.getLong(KEY_SIGNED_IN_AT, 0L)
        private set(value) = prefs.edit().putLong(KEY_SIGNED_IN_AT, value).apply()

    val isSignedIn: Boolean
        get() = cookie?.let { hasApiSid(it) } == true

    /** Keeps a session the page handed over. */
    fun save(session: CapturedSession) {
        if (!hasApiSid(session.cookie)) return
        prefs.edit()
            .putString(KEY_COOKIE, session.cookie)
            .putString(KEY_PAGE_ID, session.pageId)
            .putString(KEY_DATASYNC_ID, session.dataSyncId)
            .putString(KEY_AUTH_USER, session.authUser)
            .putString(KEY_VISITOR_DATA, session.visitorData)
            .putString(KEY_CLIENT_VERSION, session.clientVersion)
            .putLong(KEY_SIGNED_IN_AT, System.currentTimeMillis())
            .apply()
    }

    /**
     * Forgets the session. The identity fields go with it: a `dataSyncId` from one login, replayed
     * under another, is answered with 401 on every request.
     */
    fun signOut() {
        prefs.edit()
            .remove(KEY_COOKIE)
            .remove(KEY_PAGE_ID)
            .remove(KEY_DATASYNC_ID)
            .remove(KEY_AUTH_USER)
            .remove(KEY_VISITOR_DATA)
            .remove(KEY_CLIENT_VERSION)
            .remove(KEY_SIGNED_IN_AT)
            .apply()
    }

    private fun put(key: String, value: String?) = prefs.edit().apply {
        if (value.isNullOrBlank()) remove(key) else putString(key, value)
    }.apply()

    companion object {
        /**
         * Whether a cookie header carries a signing secret at all.
         *
         * A page mid-login, or a page that is not YouTube, has a jar full of consent and preference
         * cookies and nothing that can sign a request. Saving that produces an account that looks
         * signed in and answers 401 to everything, so the capture is refused instead.
         */
        fun hasApiSid(cookieHeader: String): Boolean =
            cookieHeader.split(';').any { entry ->
                val name = entry.substringBefore('=').trim()
                val value = entry.substringAfter('=', "").trim()
                name in API_SID_NAMES && value.isNotEmpty()
            }

        private val API_SID_NAMES =
            setOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID")

        private const val KEY_COOKIE = "cookie"
        private const val KEY_PAGE_ID = "channel_page_id"
        private const val KEY_DATASYNC_ID = "channel_datasync_id"
        private const val KEY_AUTH_USER = "channel_auth_user"
        private const val KEY_VISITOR_DATA = "visitor_data"
        private const val KEY_CLIENT_VERSION = "client_version"
        private const val KEY_SIGNED_IN_AT = "signed_in_at"
    }
}
