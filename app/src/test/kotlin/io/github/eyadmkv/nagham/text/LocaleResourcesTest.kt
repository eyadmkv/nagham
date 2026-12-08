package io.github.eyadmkv.nagham.text

import android.content.Context
import android.text.TextUtils
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.eyadmkv.nagham.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Robolectric, because the questions are about the merged resources and the
 * platform's own text direction, not about Kotlin: does the app ship the right
 * name per locale, does Arabic resolve to RTL, and does the bundled Cairo face
 * load out of `res/font`.
 */
@RunWith(AndroidJUnit4::class)
class LocaleResourcesTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    @Config(qualifiers = "ar")
    fun `arabic is the default locale and reads right to left`() {
        assertThat(context.getString(R.string.app_name)).isEqualTo("نغم")
        assertThat(layoutDirection()).isEqualTo(View.LAYOUT_DIRECTION_RTL)
    }

    @Test
    @Config(qualifiers = "en")
    fun `english keeps the app name in latin and reads left to right`() {
        assertThat(context.getString(R.string.app_name)).isEqualTo("Nagham")
        assertThat(layoutDirection()).isEqualTo(View.LAYOUT_DIRECTION_LTR)
    }

    private fun layoutDirection(): Int =
        TextUtils.getLayoutDirectionFromLocale(context.resources.configuration.locales[0])

    @Test
    @Config(qualifiers = "ar")
    fun `cairo ships as a real font file in the app's resources`() {
        // Read the bytes rather than build a Typeface: this proves the face is
        // packaged, which is what a missing font would break, and it does not
        // depend on how a test runtime parses fonts. 0x00010000 is TrueType.
        val header = context.resources.openRawResource(R.font.cairo).use { stream ->
            ByteArray(4).also { stream.read(it) }
        }
        assertThat(header).isEqualTo(byteArrayOf(0x00, 0x01, 0x00, 0x00))
    }
}
