/*
 * Taken from BitChord (github.com/.../bitchord, commit 06b6585), file
 * sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/components/Common.kt, on 2026-12-10.
 * Modified for Nagham: package rewritten; the video-thumbnail setting is a plain false here, because
 * Nagham has no "square video thumbnails" preference to read. This program is free software under
 * the GNU General Public License v3.0.
 */
package com.eyadmkv.nagham.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The page inset every list and sheet keeps to. */
val PAGE_GUTTER = 16.dp

/** The width of one card in a shelf. */
val SHELF_CARD_WIDTH = 150.dp

/** Share of the row a page of tracks takes, so the next page peeks in past it. */
private const val TRACK_COLUMN_FRACTION = 0.88f

/** How wide a sideways-paging column of track rows is ever allowed to get. */
private val TRACK_COLUMN_MAX_WIDTH = 400.dp

fun trackColumnWidth(available: Dp): Dp =
    minOf(available * TRACK_COLUMN_FRACTION, TRACK_COLUMN_MAX_WIDTH)

/**
 * The "Square video thumbnails" setting. Nagham has no such preference, so it stays false: video
 * artwork keeps its 16:9 shape everywhere, which is what Nagham's own rows already did.
 */
object VideoThumbnails {
    var square by mutableStateOf(false)
}

/** A track row's artwork box, wider for a video unless square thumbnails are asked for. */
fun Modifier.trackArtSize(height: Dp, isVideo: Boolean): Modifier =
    if (isVideo && !VideoThumbnails.square) size(width = height * (16f / 9f), height = height) else size(height)
