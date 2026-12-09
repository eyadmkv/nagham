package com.eyadmkv.nagham.playback

/**
 * The sleep timer's arithmetic, kept away from the player so it can be tested on its own.
 *
 * The timer is a deadline, not a countdown held in memory: the person sets it and goes to sleep,
 * so the app has to be able to answer "when does this end" after its process was killed.
 */
object SleepTimer {

    /** The choices the sheet offers, in minutes. */
    val MINUTES = listOf("15", "30", "45")

    /** The moment [choice] ends at, or null when the choice is not one of [MINUTES]. */
    fun deadlineFor(choice: String?, nowMs: Long): Long? {
        if (choice == null || choice !in MINUTES) return null
        return nowMs + choice.toLong() * 60_000L
    }

    /** How long is left, never negative: a deadline in the past is simply over. */
    fun remaining(deadlineMs: Long, nowMs: Long): Long = (deadlineMs - nowMs).coerceAtLeast(0L)
}
