package com.eyadmkv.nagham.data.streaming

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * The filter tokens are the one part of search that fails silently: a wrong or repeated token
 * does not error, YouTube answers with the unfiltered page, and the filter looks like it does
 * nothing. So the tokens are pinned here.
 */
class SearchFilterTest {

    @Test
    fun `all carries no token, because the mixed page is the unfiltered request`() {
        assertThat(SearchFilter.ALL.params).isNull()
    }

    @Test
    fun `every other category has its own token`() {
        val tokens = SearchFilter.values()
            .filter { it != SearchFilter.ALL }
            .map { it.params }

        assertThat(tokens).hasSize(4)
        assertThat(tokens).doesNotContain(null)
        assertThat(tokens.toSet()).hasSize(4)
    }

    @Test
    fun `the tokens are the reference build's, verbatim`() {
        assertThat(SearchFilter.SONGS.params).isEqualTo("EgWKAQIIAWoKEAkQChAFEAMQBA==")
        assertThat(SearchFilter.VIDEOS.params).isEqualTo("EgWKAQIQAWoKEAkQChAFEAMQBA==")
        assertThat(SearchFilter.ALBUMS.params).isEqualTo("EgWKAQIYAWoKEAkQChAFEAMQBA==")
        assertThat(SearchFilter.ARTISTS.params).isEqualTo("EgWKAQIgAWoKEAkQChAFEAMQBA==")
    }
}
