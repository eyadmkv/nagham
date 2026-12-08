package io.github.eyadmkv.nagham.text

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The instrumented half of the RTL checks in docs/TESTING.md section 3. It runs
 * on a device or emulator in Arabic and asserts what only a real runtime can
 * answer; the screen-level assertions (transport order, slider fill, elapsed and
 * remaining sides) join it as each screen is implemented.
 */
@RunWith(AndroidJUnit4::class)
class RtlLayoutTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun appResolvesArabicAndMirrors() {
        assertThat(context.resources.configuration.layoutDirection)
            .isEqualTo(View.LAYOUT_DIRECTION_RTL)
    }
}
