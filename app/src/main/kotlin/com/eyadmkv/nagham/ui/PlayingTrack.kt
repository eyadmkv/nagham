/*
 * Written for Nagham on 2026-12-10.
 */
package com.eyadmkv.nagham.ui

import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.player.SongAdapter
import com.eyadmkv.nagham.playback.PlayerUiState

/**
 * The library track the session is playing, matched by the id the session carries.
 *
 * Every "is this the playing one" check used to compare titles, and a title is not an identity:
 * a live cut and a studio cut of the same song, a duplicate file, or the same song with and
 * without diacritics are indistinguishable. What went wrong when they collided was never subtle —
 * the wrong row showed the playing indicator, the heart favourited the wrong track, add-to-playlist
 * added the wrong file, and the lyrics screen loaded the wrong song's words.
 *
 * A local item's media id is the MediaStore id as text, so it matches one row exactly. A stream's
 * media id is a video id, which no library track carries: nothing in the library is playing, which
 * is the truth rather than a coincidence of titles.
 */
fun List<Track>.playingTrack(player: PlayerUiState): Track? = firstOrNull { it.isThePlayingTrack(player) }

/** The same match for one row: is this the track the session is on? */
fun Track.isThePlayingTrack(player: PlayerUiState): Boolean {
    val id = player.mediaId?.takeIf { it.isNotBlank() } ?: return false
    return this.id.toString() == id || SongAdapter.LOCAL_PREFIX + this.id == id
}
