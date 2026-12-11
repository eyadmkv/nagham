package com.eyadmkv.nagham.screens

import com.eyadmkv.nagham.ui.Localized
import com.eyadmkv.nagham.ui.Locales

/**
 * The language a capture starts in, and the one the stamp records.
 *
 * The app's language is a single global mutable (`Localized.locale`), so a capture's language
 * depended on which test ran before it: the same screens came out different from a full-suite run
 * and from a run of the screenshot classes alone, with every diff percentage unchanged. A gate
 * whose pixels depend on test order fails someone for no reason, and the first fix anyone reaches
 * for is re-recording the baseline, which is how a gate stops meaning anything.
 *
 * Every screenshot class resets this before each test, so a test that switches to English gets
 * English because it asked for it and not because the test before it forgot to switch back. The
 * stamp records the value a run starts from, so a render set carries the language that produced it.
 */
internal object HarnessLocale {
    const val STARTING = Locales.AR

    fun reset() {
        Localized.locale = STARTING
    }
}
