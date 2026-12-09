package com.eyadmkv.nagham

import android.app.Application
import com.eyadmkv.nagham.data.db.NaghamDatabase
import com.eyadmkv.nagham.data.lyrics.LyricsRepository
import com.eyadmkv.nagham.data.media.MediaStoreRepository
import com.eyadmkv.nagham.data.prefs.Settings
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
    val playback: PlaybackConnection by lazy { PlaybackConnection(this) }
    val lyrics: LyricsRepository by lazy { LyricsRepository(this, database, settings) }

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
