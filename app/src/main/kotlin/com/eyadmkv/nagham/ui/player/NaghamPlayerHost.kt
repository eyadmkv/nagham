/*
 * Written for Nagham on 2026-12-10, as part of the BitChord player port
 * (github.com/kushagrasinghx/BitChord, commit 06b6585, GPL-3.0).
 *
 * The player is BitChord's, and it asks the application it is drawn in for everything it cannot
 * know: settings, the system volume, the outputs, a party, a Canvas. This is Nagham's answer.
 *
 * What Nagham does have is wired: the system volume bar drives the phone's own music stream, a
 * notice is a Toast, the artwork is the track's own thumbnail. What Nagham does not have is left
 * empty rather than faked, so the player draws those controls disabled:
 *  - no Canvas clips, so nothing is ever cached or looked up;
 *  - no music video picture (the player is audio-first here);
 *  - no audio output enumeration beyond the phone, so the output drawer lists nothing to pick;
 *  - no Listen Together server, so no party;
 *  - no lyric translation or romanisation.
 */
package com.eyadmkv.nagham.ui.player

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.eyadmkv.nagham.data.canvas.CanvasArtwork
import com.eyadmkv.nagham.data.lyrics.LyricsSource
import com.eyadmkv.nagham.data.lyrics.pane.LyricLine
import com.eyadmkv.nagham.data.model.Song
import com.eyadmkv.nagham.data.settings.AudioQuality
import com.eyadmkv.nagham.data.settings.LastPlayerScreen
import com.eyadmkv.nagham.data.settings.MixBlend
import com.eyadmkv.nagham.data.settings.MixTransitionView
import com.eyadmkv.nagham.data.settings.PlayerTheme
import com.eyadmkv.nagham.data.settings.SmartAnalysis
import com.eyadmkv.nagham.data.settings.TransitionWindow
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Installs Nagham's answer once; later calls keep the first one. */
fun installNaghamPlayerHost(context: Context) {
    if (PlayerPlatformInstalled) return
    PlayerPlatform.install(NaghamPlayerHost(context.applicationContext))
    PlayerPlatformInstalled = true
}

private var PlayerPlatformInstalled = false

class NaghamPlayerHost(private val context: Context) : PlayerHost {

    override val settings: PlayerSettingsSource = NaghamPlayerSettings

    /** Nagham decodes no Canvas clips, so there is never one to hand back. */
    override fun cachedCanvas(song: Song): CanvasArtwork? = null

    override suspend fun canvasFor(song: Song): CanvasArtwork? = null

    @Composable
    override fun CanvasVideo(spec: CanvasVideoSpec, modifier: Modifier) = Unit

    /** The cover is the track's own thumbnail; nothing is extracted from a remote file. */
    @Composable
    override fun rememberRemoteArtworkUrl(song: Song?): String? = song?.thumbnailUrl

    /** The phone's own music stream, which is what the volume bar has always driven. */
    override val volume: SystemVolume = AndroidSystemVolume(context)

    /**
     * Nagham plays to the phone itself: no cast, no watch, no device picker. The phone is the one
     * row the output drawer has, marked active.
     *
     * Modified for Nagham on 2026-12-10: the row used to be named `Build.MODEL`, so the line under
     * the transport read the handset's model number (and, in the render harness, "robolectric" —
     * the test runtime's own name). A model number is not a name a listener reads, so the row now
     * carries no name of its own and the player's own `outputLabel` gives it Nagham's wording for
     * this phone, in the app's language.
     */
    @Composable
    override fun rememberAudioOutputs(): List<AudioOutputDevice> = listOf(
        AudioOutputDevice(
            id = 0,
            name = "",
            kind = AudioOutputKind.PHONE,
            isActive = true,
        ),
    )

    @Composable
    override fun rememberOutputPicker(onOpen: () -> Unit): () -> Unit = onOpen

    override fun selectAudioOutput(id: Int?) = Unit

    override val outputFormat: StateFlow<OutputFormatUi> = MutableStateFlow(OutputFormatUi())

    /** No party server: this device is never in a party. */
    override val party: StateFlow<PartyUi> = MutableStateFlow(PartyUi())

    override suspend fun translateLyrics(
        trackId: String,
        lines: List<LyricLine>,
        targetLanguageTag: String,
    ): LyricsTranslationResult = LyricsTranslationResult.Unavailable

    override suspend fun romanizeLyrics(
        trackId: String,
        lines: List<LyricLine>,
        targetLanguageTag: String,
    ): LyricsRomanizationResult = LyricsRomanizationResult.Unavailable

    override fun showMessage(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    @Composable
    override fun AudioPipelineDialog(hazeState: HazeState, isPlaying: Boolean, onDismiss: () -> Unit) = Unit
}

/** The phone's music stream, through the same AudioManager the rest of the app uses. */
private class AndroidSystemVolume(context: Context) : SystemVolume {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _level = MutableStateFlow(read())
    override val level: StateFlow<Float> = _level

    private fun read(): Float {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    override fun refresh() {
        _level.value = read()
    }

    override fun set(level: Float) {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val index = (level.coerceIn(0f, 1f) * max).toInt()
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, index, 0) }
        _level.value = level.coerceIn(0f, 1f)
    }
}

/**
 * The settings the player reads. Nagham's own preferences hold sort order, language, digits and
 * favourites, none of which the player asks for; everything here is the player's own state, kept
 * for the session and reset with the app. Hooking it to DataStore is the next step, and nothing
 * below pretends to have done it.
 */
object NaghamPlayerSettings : PlayerSettingsSource {
    override val animatedCanvas = MutableStateFlow(false)
    override val audioQualityCellular = MutableStateFlow(AudioQuality.HIGH)
    override val audioQualityWifi = MutableStateFlow(AudioQuality.HIGH)
    override val canvasOverCellular = MutableStateFlow(false)
    override val fullBleedArtwork = MutableStateFlow(true)
    override val showTotalDuration = MutableStateFlow(false)
    override val hideSongStatus = MutableStateFlow(false)
    override val hideLyricsPreview = MutableStateFlow(false)
    override val showQueueHistory = MutableStateFlow(false)
    override val hideVolumeBar = MutableStateFlow(false)
    override val hideStatusBar = MutableStateFlow(false)
    override val lastPlayerScreen = MutableStateFlow(LastPlayerScreen.MAIN)
    override val playerTheme = MutableStateFlow(PlayerTheme.DEFAULT)
    override val lyricsBlur = MutableStateFlow(true)
    override val lyricsOffsetMs = MutableStateFlow(0)
    override val lyricsSourceOrder = MutableStateFlow(LyricsSource.entries.toList())
    override val meteredConnection = MutableStateFlow<Boolean?>(null)
    override val streamCeilingOverride = MutableStateFlow<AudioQuality?>(null)
    override val preferUsbDac = MutableStateFlow(false)
    override val disableSpotifyCanvas = MutableStateFlow(true)
    override val prioritizeSpotifyCanvas = MutableStateFlow(false)
    override val reduceAnimation = MutableStateFlow(false)
    override val reduceDynamicBlur = MutableStateFlow(false)
    override val disableBlendEffects = MutableStateFlow(false)
    override val showNerdStats = MutableStateFlow(false)
    override val showBestPart = MutableStateFlow(false)
    override val showListenTogetherButton = MutableStateFlow(false)
    override val smartAnalysis = MutableStateFlow(SmartAnalysis())
    override val automixDetail = MutableStateFlow<String?>(null)
    override val smartFadeEnabled = MutableStateFlow(false)
    override val smartMixInProgress = MutableStateFlow(false)
    override val smartMixBlend = MutableStateFlow<MixBlend?>(null)
    override val smartMixView = MutableStateFlow<MixTransitionView?>(null)
    override val smartMixProgress = MutableStateFlow(0f)
    override val smartMixPreview = MutableStateFlow<MixTransitionView?>(null)
    override val smartTransitionWindow = MutableStateFlow<TransitionWindow?>(null)
    override val spotifyCanvasAutoHide = MutableStateFlow(false)
    override val syncedLyrics = MutableStateFlow(true)
    override val translationLanguage = MutableStateFlow("en")
    override val versionAlignmentInProgress = MutableStateFlow(false)

    override fun setLastPlayerScreen(value: LastPlayerScreen) {
        lastPlayerScreen.value = value
    }

    override fun setLyricsOffsetMs(value: Int) {
        lyricsOffsetMs.value = value.coerceIn(MIN_LYRICS_OFFSET_MS, MAX_LYRICS_OFFSET_MS)
    }

    override fun setMixViewOpen(open: Boolean) = Unit
}
