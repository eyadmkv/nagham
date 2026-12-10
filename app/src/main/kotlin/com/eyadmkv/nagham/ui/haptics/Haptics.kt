/*
 * Lifted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: BitChord declares Haptics as an expect class with a desktop
 * actual that does nothing; Nagham is Android only, so this is the one implementation and it drives
 * the vibrator directly. Package and imports rewritten.
 * Nagham modification: the handle reads the system's touch-feedback setting at every play, which the
 * class doc below already promised and nothing used to do.
 * Nagham is GPL-3.0 as well, so this file stays under that licence and the corresponding source
 * ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.ui.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * What a touch *meant*, not what it should feel like — the shape of the buzz is this file's
 * business, so a screen never has to know what the motor under it can do.
 *
 * Everything here is deliberately brief. The longest pattern is a three-beat one under 65ms; a
 * haptic that outlasts the finger stops reading as a response to the tap and starts reading as the
 * phone ringing.
 */
enum class Haptic {
    /** The lightest single beat, for something that repeats while a finger is still down. */
    Tick,

    /** A plain button press with no state behind it: More, Download, Menu. */
    Tap,

    /** A discrete choice landing: a tab, a filter pill, the end of a scrub. */
    Select,

    /** Switching something on — a light lead-in rising into a firm beat. */
    ToggleOn,

    /** Switching it off — the same pair mirrored, so it falls away. */
    ToggleOff,

    /** Forward through the queue: an accelerating triplet. */
    SkipNext,

    /** Backward: [SkipNext] reversed, which is what makes the pair legible. */
    SkipPrevious,

    /** Playback starting — swells into the beat that lands. */
    Resume,

    /** Playback stopping — lands first, then releases. */
    Pause,

    /** Something growing to fill the screen, e.g. the mini player opening. */
    Expand,

    /** Something heavy landing on the screen: a full-strength beat with a low one under it. */
    Slam,
}

/**
 * A handle on the device's motor, obtained with [rememberHaptics].
 *
 * A phone without one, or with touch feedback switched off in its settings, gets a handle that
 * does nothing: every call here is best-effort, and none of them may throw into a gesture.
 */
class Haptics(
    private val vibrator: Vibrator?,
    /**
     * Whether the user still wants touch feedback, asked at every play rather than read once: the
     * setting can change while the app is running, and a handle made before the change would go on
     * buzzing a phone whose owner has just turned that off.
     */
    private val feedbackEnabled: () -> Boolean = { true },
) {

    fun play(haptic: Haptic) {
        val motor = vibrator ?: return
        if (!motor.hasVibrator()) return
        if (!feedbackEnabled()) return
        runCatching { motor.vibrate(effect(haptic)) }
    }

    private fun effect(haptic: Haptic): VibrationEffect = when (haptic) {
        // 8ms is the shortest beat a phone motor can render as a beat rather than a click.
        Haptic.Tick -> VibrationEffect.createOneShot(8L, 60)
        Haptic.Tap -> VibrationEffect.createOneShot(12L, 90)
        Haptic.Select -> VibrationEffect.createOneShot(18L, 110)
        Haptic.ToggleOn -> VibrationEffect.createWaveform(longArrayOf(0L, 10L, 18L, 22L), intArrayOf(0, 70, 0, 140), -1)
        Haptic.ToggleOff -> VibrationEffect.createWaveform(longArrayOf(0L, 16L, 18L, 12L), intArrayOf(0, 140, 0, 70), -1)
        Haptic.SkipNext -> VibrationEffect.createWaveform(longArrayOf(0L, 8L, 26L, 10L, 20L, 14L), intArrayOf(0, 70, 0, 110, 0, 160), -1)
        Haptic.SkipPrevious -> VibrationEffect.createWaveform(longArrayOf(0L, 14L, 20L, 10L, 26L, 8L), intArrayOf(0, 160, 0, 110, 0, 70), -1)
        Haptic.Resume -> VibrationEffect.createWaveform(longArrayOf(0L, 12L, 30L, 20L), intArrayOf(0, 90, 0, 170), -1)
        Haptic.Pause -> VibrationEffect.createWaveform(longArrayOf(0L, 20L, 30L, 12L), intArrayOf(0, 170, 0, 90), -1)
        Haptic.Expand -> VibrationEffect.createWaveform(longArrayOf(0L, 10L, 40L, 16L), intArrayOf(0, 80, 0, 130), -1)
        Haptic.Slam -> VibrationEffect.createWaveform(longArrayOf(0L, 26L, 24L, 30L), intArrayOf(0, 255, 0, 140), -1)
    }

    companion object {
        /** The phone's motor, or null where the platform will not hand one over. */
        fun from(context: Context): Haptics {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
            return Haptics(vibrator) { touchFeedbackEnabled(context) }
        }

        /**
         * The system's "touch feedback" switch, which is what the class doc above promises to
         * respect and what nothing used to read: the vibrator itself does not care, so every
         * transport tap buzzed a phone with feedback turned off. Absent the setting, assume on.
         */
        private fun touchFeedbackEnabled(context: Context): Boolean = runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1,
            ) != 0
        }.getOrDefault(true)
    }
}

/** `val haptics = rememberHaptics()`, then `haptics.play(Haptic.Select)`. */
@Composable
fun rememberHaptics(): Haptics {
    val context = LocalContext.current.applicationContext
    return remember(context) { Haptics.from(context) }
}
