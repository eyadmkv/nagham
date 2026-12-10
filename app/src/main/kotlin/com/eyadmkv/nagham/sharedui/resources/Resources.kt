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
        const val add_to_queue = "add_to_queue"
        const val analysis_complete = "analysis_complete"
        const val analysis_in_progress = "analysis_in_progress"
        const val analysis_refining = "analysis_refining"
        const val audio_output = "audio_output"
        const val audio_output_playing = "audio_output_playing"
        const val audio_pipeline = "audio_pipeline"
        const val automix_analysis_status = "automix_analysis_status"
        const val automix_not_supported_video = "automix_not_supported_video"
        const val automix_overview_unavailable = "automix_overview_unavailable"
        const val automix_stopped_in_party = "automix_stopped_in_party"
        const val autoplay = "autoplay"
        const val autoplay_empty_description = "autoplay_empty_description"
        const val autoplay_off = "autoplay_off"
        const val autoplay_on = "autoplay_on"
        const val autoplay_queue_description = "autoplay_queue_description"
        const val best_part = "best_part"
        const val best_part_description = "best_part_description"
        const val bit_depth = "bit_depth"
        const val cancel = "cancel"
        const val cast = "cast"
        const val cast_casting = "cast_casting"
        const val cast_connecting = "cast_connecting"
        const val cast_row_subtitle = "cast_row_subtitle"
        const val channel_count = "channel_count"
        const val choose_lyrics_provider = "choose_lyrics_provider"
        const val clear = "clear"
        const val clear_search = "clear_search"
        const val close_lyrics = "close_lyrics"
        const val decrease_lyrics_offset = "decrease_lyrics_offset"
        const val downloaded = "downloaded"
        const val drag_to_reorder = "drag_to_reorder"
        const val failed = "failed"
        const val hdmi_output = "hdmi_output"
        const val hi_res_lossless = "hi_res_lossless"
        const val high_quality = "high_quality"
        const val increase_lyrics_offset = "increase_lyrics_offset"
        const val instrumental = "instrumental"
        const val like = "like"
        const val listen_together = "listen_together"
        const val listen_together_away = "listen_together_away"
        const val listen_together_host = "listen_together_host"
        const val listen_together_in_party = "listen_together_in_party"
        const val listen_together_jam = "listen_together_jam"
        const val listen_together_jam_unnamed = "listen_together_jam_unnamed"
        const val listen_together_manage = "listen_together_manage"
        const val listen_together_open = "listen_together_open"
        const val listen_together_open_count = "listen_together_open_count"
        const val listen_together_you = "listen_together_you"
        const val lossless = "lossless"
        const val lyrics_already_in_language = "lyrics_already_in_language"
        const val lyrics_already_romanized = "lyrics_already_romanized"
        const val lyrics_by = "lyrics_by"
        const val lyrics_not_available = "lyrics_not_available"
        const val lyrics_offset = "lyrics_offset"
        const val lyrics_offset_description = "lyrics_offset_description"
        const val lyrics_offset_reset = "lyrics_offset_reset"
        const val lyrics_provider_current = "lyrics_provider_current"
        const val lyrics_provider_fetching = "lyrics_provider_fetching"
        const val lyrics_provider_found = "lyrics_provider_found"
        const val lyrics_provider_not_fetched = "lyrics_provider_not_fetched"
        const val lyrics_provider_not_found = "lyrics_provider_not_found"
        const val lyrics_romanization_unavailable = "lyrics_romanization_unavailable"
        const val lyrics_romanized = "lyrics_romanized"
        const val lyrics_saved_with_download = "lyrics_saved_with_download"
        const val lyrics_share_pick_limit = "lyrics_share_pick_limit"
        const val lyrics_translated_to = "lyrics_translated_to"
        const val lyrics_translation_unavailable = "lyrics_translation_unavailable"
        const val mix_view_bars = "mix_view_bars"
        const val mix_view_bpm = "mix_view_bpm"
        const val mix_view_one_bar = "mix_view_one_bar"
        const val mix_view_seconds = "mix_view_seconds"
        const val mixing = "mixing"
        const val mono = "mono"
        const val more = "more"
        const val next_from = "next_from"
        const val next_in_queue = "next_in_queue"
        const val no_lyrics_for_track = "no_lyrics_for_track"
        const val no_lyrics_found = "no_lyrics_found"
        const val now_playing = "now_playing"
        const val open_lyrics = "open_lyrics"
        const val pause = "pause"
        const val personal_phone = "personal_phone"
        const val play = "play"
        const val play_next = "play_next"
        const val played_by = "played_by"
        const val playing_from = "playing_from"
        const val playing_radio = "playing_radio"
        const val previously_played = "previously_played"
        const val queue = "queue"
        const val queue_add_all_to_playlist = "queue_add_all_to_playlist"
        const val queue_add_to_playlist = "queue_add_to_playlist"
        const val queue_close_selection = "queue_close_selection"
        const val queue_download = "queue_download"
        const val queue_select = "queue_select"
        const val queue_select_all = "queue_select_all"
        const val queue_selected_count = "queue_selected_count"
        const val queue_selection_remove = "queue_selection_remove"
        const val remove_from_liked = "remove_from_liked"
        const val remove_from_queue = "remove_from_queue"
        const val repeat_all = "repeat_all"
        const val repeat_off = "repeat_off"
        const val repeat_one = "repeat_one"
        const val romanize_lyrics = "romanize_lyrics"
        const val romanizing_lyrics = "romanizing_lyrics"
        const val search = "search"
        const val search_hint = "search_hint"
        const val selected = "selected"
        const val share = "share"
        const val show_original_lyrics = "show_original_lyrics"
        const val shuffle_off = "shuffle_off"
        const val shuffle_on = "shuffle_on"
        const val sign_in_with_google = "sign_in_with_google"
        const val sign_in_youtube_music = "sign_in_youtube_music"
        const val stereo = "stereo"
        const val this_phone = "this_phone"
        const val translate_lyrics = "translate_lyrics"
        const val translating_lyrics_to = "translating_lyrics_to"
        const val up_next = "up_next"
        const val upgrading_quality = "upgrading_quality"
        const val usb_audio = "usb_audio"
        const val video_quality = "video_quality"
        const val video_quality_auto = "video_quality_auto"
        const val waiting = "waiting"
        const val watch_output = "watch_output"
        const val watch_output_subtitle = "watch_output_subtitle"
        const val widget_next = "widget_next"
        const val widget_previous = "widget_previous"
        const val wired_headphones = "wired_headphones"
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
    object array {
        const val lyrics_intro_lines = "lyrics_intro_lines"
        const val lyrics_loading_lines = "lyrics_loading_lines"
    }

    object font {
        val vazirmatn_regular = R.font.cairo
    }

    object drawable {
        val ic_player_next = R.drawable.ic_transport_next
        val ic_player_previous = R.drawable.ic_transport_previous
        val ic_player_play = R.drawable.ic_transport_play
        val ic_player_pause = R.drawable.ic_transport_pause
        val ic_lossless = R.drawable.ic_music
        val ic_dolby_atmos = R.drawable.ic_music
        val ic_google_g = R.drawable.ic_music
        val ic_output_buds = R.drawable.ic_headphones
        val ic_output_speaker = R.drawable.ic_headphones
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
    "play" -> S.s152
    "pause" -> S.s065
    "share" -> S.t_share
    "audio_output" -> S.t_audio_output
    "audio_output_playing" -> S.t_audio_output
    "lyrics_by" -> S.s118
    "no_lyrics_for_track" -> S.s214
    "no_lyrics_found", "lyrics_not_available" -> S.s210
    "clear_search" -> S.s058
    "clear" -> S.s058
    // The player's own controls and captions, mapped to the wording Nagham already has. Only the
    // features Nagham actually ships are here: the rest of the copied screens' keys stay on
    // [pending] on purpose, because their controls render disabled and an English label on a
    // disabled control is the honest state of a feature that does not exist.
    "drag_to_reorder" -> S.s074
    "queue_add_to_playlist" -> S.s047
    "queue_download" -> S.s163
    "queue_close_selection", "close_lyrics" -> S.s058
    "previously_played" -> S.s038
    "autoplay" -> S.s095
    "choose_lyrics_provider" -> S.s234
    "open_lyrics" -> S.s117
    "search" -> S.s088
    "search_hint" -> S.t_search_hint
    "like" -> S.s046
    "widget_next" -> S.s090
    "widget_previous" -> S.s108
    // Nagham has one output, the phone, and the row that names it is the device's own row: it
    // carries no name of its own, so this wording is what the caption shows. It used to share
    // t_audio_output with the account's phone, which made the caption read "إخراج الصوت".
    "this_phone" -> S.t_this_phone
    "personal_phone" -> S.t_audio_output
    "failed" -> S.s265
    // The queue's own actions and the player's state labels. "mixing" stays on [pending]: that is
    // BitChord's AutoMix, which Nagham does not ship.
    "queue_selected_count" -> S.queue_selected_count
    "queue_select_all" -> S.queue_select_all
    "queue_selection_remove" -> S.queue_selection_remove
    "add_to_queue" -> S.add_to_queue
    "play_next" -> S.play_next
    "remove_from_queue" -> S.remove_from_queue
    "up_next" -> S.up_next
    "next_in_queue" -> S.next_in_queue
    "queue_add_all_to_playlist" -> S.queue_add_all_to_playlist
    "repeat_off" -> S.repeat_off
    "repeat_one" -> S.repeat_one
    "repeat_all" -> S.repeat_all
    "shuffle_on" -> S.shuffle_on
    "shuffle_off" -> S.shuffle_off
    "autoplay_on" -> S.autoplay_on
    "autoplay_off" -> S.autoplay_off
    "lossless" -> S.lossless
    "hi_res_lossless" -> S.hi_res_lossless
    "high_quality" -> S.high_quality
    "mono" -> S.mono
    "stereo" -> S.stereo
    "playing_from" -> S.playing_from
    "instrumental" -> S.instrumental
    "audio_pipeline" -> S.audio_pipeline
    "lyrics_offset" -> S.lyrics_offset
    "lyrics_offset_description" -> S.lyrics_offset_description
    "lyrics_offset_reset" -> S.lyrics_offset_reset
    "decrease_lyrics_offset" -> S.decrease_lyrics_offset
    "increase_lyrics_offset" -> S.increase_lyrics_offset
    "lyrics_provider_current" -> S.lyrics_provider_current
    "lyrics_provider_fetching" -> S.lyrics_provider_fetching
    "lyrics_provider_found" -> S.lyrics_provider_found
    "lyrics_provider_not_fetched" -> S.lyrics_provider_not_fetched
    "lyrics_provider_not_found" -> S.lyrics_provider_not_found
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

/**
 * `stringResource(key, arg)`, which the copied screens use for a number or a name inside a line.
 * Nagham's wording is plain: the argument is applied when the line carries a placeholder and
 * ignored when it does not.
 */
@Composable
fun stringResource(key: String, vararg args: Any): String {
    val text = stringResource(key)
    if (args.isEmpty()) return text
    // A key with no Nagham wording resolves through [pending], whose label carries no
    // placeholder: String.format then returned the label alone and the value vanished, which is
    // how the player's origin caption lost the name it was asked for. Appending keeps the value
    // whatever the label turns out to be.
    val formatted = if (text.contains('%')) {
        runCatching { String.format(text, *args) }.getOrDefault(text)
    } else {
        (listOf(text) + args.map { it.toString() }).joinToString(" ")
    }
    // String.format always prints Latin digits, whatever the app's setting is, so the one number
    // in the player that would ignore it - a queue count, a track number - is converted here.
    return if (com.eyadmkv.nagham.ui.LocalArabicDigits.current) {
        com.eyadmkv.nagham.ui.arabicDigits(formatted)
    } else {
        formatted
    }
}
