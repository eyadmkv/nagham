/*
 * Nagham - a music player for Android.
 * Copyright (C) 2026 Eyad Mohammed
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version. See LICENSE.
 *
 * Lifted from BitChord, commit 06b6585, app/src/main/java/com/music/bitchord/data/web/
 * QuietWebChromeClient.kt. Modification: package only. Date: 2026-12-10.
 */
package com.eyadmkv.nagham.data.web

import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient

/**
 * A [WebChromeClient] that keeps a page's `console` output out of logcat.
 *
 * Unless the client reports a console message handled, WebView writes it to logcat itself as a
 * `chromium` CONSOLE line, and R8's log stripping cannot reach that. Every WebView the app opens
 * uses this: what a page logs is either recorded where the crash log reads it, or nowhere.
 */
internal open class QuietWebChromeClient : WebChromeClient() {
    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean = true
}
