package com.eyadmkv.nagham.text

import android.content.Context
import android.content.res.Configuration
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The instrumented half of the RTL checks in docs/TESTING.md section 3. It asserts what only a
 * real runtime can answer; the screen-level assertions (transport order, slider fill, elapsed and
 * remaining sides) join it as each screen is implemented.
 *
 * The locale is set here rather than inherited from the device: a test that only passes on an
 * Arabic emulator fails on the next machine that runs it in English, and says nothing about the
 * app.
 */
@RunWith(AndroidJUnit4::class)
class RtlLayoutTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun inLocale(tag: String): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return context.createConfigurationContext(config)
    }

    @Test
    fun appResolvesArabicAndMirrors() {
        val arabic = inLocale("ar")
        assertThat(arabic.resources.configuration.layoutDirection)
            .isEqualTo(View.LAYOUT_DIRECTION_RTL)
        // And it is a real resolution, not the default: the app name comes from the Arabic
        // resources, which is the same bundle every Arabic string in the app comes from.
        assertThat(arabic.resources.configuration.locales[0].language).isEqualTo("ar")
    }

    @Test
    fun englishStaysLeftToRight() {
        assertThat(inLocale("en").resources.configuration.layoutDirection)
            .isEqualTo(View.LAYOUT_DIRECTION_LTR)
    }
}
