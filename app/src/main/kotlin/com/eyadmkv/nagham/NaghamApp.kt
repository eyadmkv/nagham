package com.eyadmkv.nagham

import android.app.Application
import com.eyadmkv.nagham.data.db.NaghamDatabase
import com.eyadmkv.nagham.data.lyrics.LyricsRepository
import com.eyadmkv.nagham.data.media.MediaStoreRepository
import com.eyadmkv.nagham.data.prefs.SearchHistory
import com.eyadmkv.nagham.data.prefs.Settings
import com.eyadmkv.nagham.data.streaming.StreamingRepository
import com.eyadmkv.nagham.playback.PlaybackConnection

/**
 * The object graph is small enough that it is built by hand rather than with Hilt
 * (ARCHITECTURE.md allows either). Everything is lazy so a cold start only pays for what
 * the first screen uses.
 */
class NaghamApp : Application() {

    val database: NaghamDatabase by lazy { NaghamDatabase.build(this) }
    val media: MediaStoreRepository by lazy { MediaStoreRepository(this) }
    val settings: Settings by lazy { Settings(this) }
    /** What has been opened from search lately. Own DataStore file, see SearchHistory. */
    val searchHistory: SearchHistory by lazy { SearchHistory(this) }
    // The settings screen gave the connection the settings store it now reads; the search branch
    // added the history above. Both are kept.
    val playback: PlaybackConnection by lazy { PlaybackConnection(this, settings) }
    val lyrics: LyricsRepository by lazy { LyricsRepository(this, database, settings) }
    /** Search, browse and stream extraction. Touching it builds the client; the WebView inside it
     *  only starts when a token is actually needed. */
    val streaming: StreamingRepository by lazy { StreamingRepository(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        com.eyadmkv.nagham.data.crash.CrashLog.install(this)
    }

    companion object {
        lateinit var instance: NaghamApp
            private set
    }
}
