/*
 * Nagham's stand-in for BitChord's Compose Resources, written 2026-12-10 for the player port.
 *
 * BitChord's screens say `stringResource(Res.string.some_key)` and `painterResource(Res.drawable.x)`.
 * Nagham has no Compose Resources: it has one generated `S` object over plain string resources, and
 * plain drawables. This file gives the copied screens the shape they expect without touching their
 * bodies: `Res.string.x` is the key itself, and `stringResource(key)` resolves it here.
 *
 * Every string the player itself shows is Nagham's own wording, taken from `S`. The rest are
 * BitChord feature names whose features Nagham does not have (cast, Automix analysis, the audio
 * pipeline, Listen Together, lyric translation): those controls render visible and disabled, and
 * their labels are still English until they are translated. `pending()` marks them so the gap is
 * visible in the code rather than hidden.
 */
package com.eyadmkv.nagham.sharedui.resources

import androidx.compose.runtime.Composable
import com.eyadmkv.nagham.R
import com.eyadmkv.nagham.ui.Localized
import com.eyadmkv.nagham.ui.S

/** The keys the copied screens name. Values are the keys; [stringResource] resolves them. */
object Res {
    object string {
        val add_to_queue = "add_to_queue"
        val analysis_complete = "analysis_complete"
        val analysis_in_progress = "analysis_in_progress"
        val analysis_refining = "analysis_refining"
        val audio_output = "audio_output"
        val audio_output_playing = "audio_output_playing"
        val audio_pipeline = "audio_pipeline"
        val automix_analysis_status = "automix_analysis_status"
        val automix_not_supported_video = "automix_not_supported_video"
        val automix_overview_unavailable = "automix_overview_unavailable"
        val automix_stopped_in_party = "automix_stopped_in_party"
        val autoplay = "autoplay"
        val autoplay_empty_description = "autoplay_empty_description"
        val autoplay_off = "autoplay_off"
        val autoplay_on = "autoplay_on"
        val autoplay_queue_description = "autoplay_queue_description"
        val best_part = "best_part"
        val best_part_description = "best_part_description"
        val bit_depth = "bit_depth"
        val cancel = "cancel"
        val cast = "cast"
        val cast_casting = "cast_casting"
        val cast_connecting = "cast_connecting"
        val cast_row_subtitle = "cast_row_subtitle"
        val channel_count = "channel_count"
        val choose_lyrics_provider = "choose_lyrics_provider"
        val clear = "clear"
        val clear_search = "clear_search"
        val close_lyrics = "close_lyrics"
        val decrease_lyrics_offset = "decrease_lyrics_offset"
        val downloaded = "downloaded"
        val drag_to_reorder = "drag_to_reorder"
        val failed = "failed"
        val hdmi_output = "hdmi_output"
        val hi_res_lossless = "hi_res_lossless"
        val high_quality = "high_quality"
        val increase_lyrics_offset = "increase_lyrics_offset"
        val instrumental = "instrumental"
        val like = "like"
        val listen_together = "listen_together"
        val listen_together_away = "listen_together_away"
        val listen_together_host = "listen_together_host"
        val listen_together_in_party = "listen_together_in_party"
        val listen_together_jam = "listen_together_jam"
        val listen_together_jam_unnamed = "listen_together_jam_unnamed"
        val listen_together_manage = "listen_together_manage"
        val listen_together_open = "listen_together_open"
        val listen_together_open_count = "listen_together_open_count"
        val listen_together_you = "listen_together_you"
        val lossless = "lossless"
        val lyrics_already_in_language = "lyrics_already_in_language"
        val lyrics_already_romanized = "lyrics_already_romanized"
        val lyrics_by = "lyrics_by"
        val lyrics_not_available = "lyrics_not_available"
        val lyrics_offset = "lyrics_offset"
        val lyrics_offset_description = "lyrics_offset_description"
        val lyrics_offset_reset = "lyrics_offset_reset"
        val lyrics_provider_current = "lyrics_provider_current"
        val lyrics_provider_fetching = "lyrics_provider_fetching"
        val lyrics_provider_found = "lyrics_provider_found"
        val lyrics_provider_not_fetched = "lyrics_provider_not_fetched"
        val lyrics_provider_not_found = "lyrics_provider_not_found"
        val lyrics_romanization_unavailable = "lyrics_romanization_unavailable"
        val lyrics_romanized = "lyrics_romanized"
        val lyrics_saved_with_download = "lyrics_saved_with_download"
        val lyrics_share_pick_limit = "lyrics_share_pick_limit"
        val lyrics_translated_to = "lyrics_translated_to"
        val lyrics_translation_unavailable = "lyrics_translation_unavailable"
        val mix_view_bars = "mix_view_bars"
        val mix_view_bpm = "mix_view_bpm"
        val mix_view_one_bar = "mix_view_one_bar"
        val mix_view_seconds = "mix_view_seconds"
        val mixing = "mixing"
        val mono = "mono"
        val more = "more"
        val next_from = "next_from"
        val next_in_queue = "next_in_queue"
        val no_lyrics_for_track = "no_lyrics_for_track"
        val no_lyrics_found = "no_lyrics_found"
        val now_playing = "now_playing"
        val open_lyrics = "open_lyrics"
        val pause = "pause"
        val personal_phone = "personal_phone"
        val play = "play"
        val play_next = "play_next"
        val played_by = "played_by"
        val playing_from = "playing_from"
        val playing_radio = "playing_radio"
        val previously_played = "previously_played"
        val queue = "queue"
        val queue_add_all_to_playlist = "queue_add_all_to_playlist"
        val queue_add_to_playlist = "queue_add_to_playlist"
        val queue_close_selection = "queue_close_selection"
        val queue_download = "queue_download"
        val queue_select = "queue_select"
        val queue_select_all = "queue_select_all"
        val queue_selected_count = "queue_selected_count"
        val queue_selection_remove = "queue_selection_remove"
        val remove_from_liked = "remove_from_liked"
        val remove_from_queue = "remove_from_queue"
        val repeat_all = "repeat_all"
        val repeat_off = "repeat_off"
        val repeat_one = "repeat_one"
        val romanize_lyrics = "romanize_lyrics"
        val romanizing_lyrics = "romanizing_lyrics"
        val search = "search"
        val search_hint = "search_hint"
        val selected = "selected"
        val share = "share"
        val show_original_lyrics = "show_original_lyrics"
        val shuffle_off = "shuffle_off"
        val shuffle_on = "shuffle_on"
        val sign_in_with_google = "sign_in_with_google"
        val sign_in_youtube_music = "sign_in_youtube_music"
        val stereo = "stereo"
        val this_phone = "this_phone"
        val translate_lyrics = "translate_lyrics"
        val translating_lyrics_to = "translating_lyrics_to"
        val up_next = "up_next"
        val upgrading_quality = "upgrading_quality"
        val usb_audio = "usb_audio"
        val video_quality = "video_quality"
        val video_quality_auto = "video_quality_auto"
        val waiting = "waiting"
        val watch_output = "watch_output"
        val watch_output_subtitle = "watch_output_subtitle"
        val widget_next = "widget_next"
        val widget_previous = "widget_previous"
        val wired_headphones = "wired_headphones"
    }

    /**
     * Drawables the copied screens name, as Nagham resource ids so Compose's own
     * `painterResource`/`vectorResource` take them unchanged. The four transport glyphs are
     * BitChord's own, converted to Nagham vectors; the rest are Nagham's nearest equivalents and
     * belong to controls Nagham cannot offer.
     */
    /**
     * Fonts the copied pane names. BitChord ships Vazirmatn for Persian and Arabic script; Nagham
     * already has Cairo, its own Arabic typeface, so that is what those lines are set in.
     */
    object font {
        const val vazirmatn_regular = R.font.cairo
    }

    object drawable {
        const val ic_player_next = R.drawable.ic_transport_next
        const val ic_player_previous = R.drawable.ic_transport_previous
        const val ic_player_play = R.drawable.ic_transport_play
        const val ic_player_pause = R.drawable.ic_transport_pause
        const val ic_lossless = R.drawable.ic_music
        const val ic_dolby_atmos = R.drawable.ic_music
        const val ic_google_g = R.drawable.ic_music
        const val ic_output_buds = R.drawable.ic_headphones
        const val ic_output_speaker = R.drawable.ic_headphones
    }
}

/**
 * Nagham's wording for the keys the player itself draws. Anything not here is a BitChord feature
 * name with no Nagham equivalent, and falls through to [pending].
 */
private fun naghamString(key: String): String? = when (key) {
    "more" -> S.s123
    "cancel" -> S.s058
    "queue" -> S.s198
    "play" -> S.s117
    "pause" -> S.s117
    "share" -> S.t_share
    "audio_output" -> S.t_audio_output
    "audio_output_playing" -> S.t_audio_output
    "lyrics_by" -> S.s117
    "no_lyrics_for_track", "no_lyrics_found", "lyrics_not_available" -> S.s117
    "clear_search" -> S.s058
    "clear" -> S.s058
    "this_phone", "personal_phone" -> S.t_audio_output
    "failed" -> S.s265
    else -> null
}

/** English words for a key, used only until the feature behind it has a Nagham translation. */
private fun pending(key: String): String =
    key.split('_').joinToString(" ") { word ->
        if (word.isEmpty()) word else word[0].uppercase() + word.substring(1)
    }

/** `stringResource(Res.string.x)`, resolved in the app's language. */
@Composable
fun stringResource(key: String): String {
    naghamString(key)?.let { return it }
    // Localized keeps the language for the whole app; reading it here makes a language switch
    // recompose the copied screens with everything else.
    Localized.locale
    return pending(key)
}

/**
 * `stringArrayResource`. BitChord rotates a few slang lines through the lyrics pane while a track
 * loads and while an instrumental plays; Nagham has no wording for those, so they resolve to one
 * empty line: the pane shows nothing there rather than English filler. Anything else falls back to
 * the single string under its key.
 */
@Composable
fun stringArrayResource(vararg keys: String): List<String> = keys.flatMap { key ->
    when (key) {
        "lyrics_intro_lines" -> listOf("")
        "lyrics_loading_lines" -> listOf("")
        else -> listOf(stringResource(key))
    }
}
