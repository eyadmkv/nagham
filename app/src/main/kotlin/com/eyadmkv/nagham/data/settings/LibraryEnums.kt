/*
 * Adapted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: package and imports rewritten, and its data calls wired
 * to Nagham's own. Nagham is GPL-3.0 as well, so this file stays under that licence and the
 * corresponding source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.data.settings

/**
 * Stable persisted ordering for a Library "Show all" grid — playlists or
 * albums. A card there only ever carries a title, so unlike `LocalMusicSort`
 * there is nothing date-based to offer.
 */
enum class LibrarySort {
    /** Whatever order the shelf itself arrived in — YouTube Music's own. */
    DEFAULT,
    TITLE_ASC,
    TITLE_DESC,
}

/** Display mode for music lists: compact rows or grid cards. */
enum class LibraryViewType {
    LIST,
    GRID,
}
