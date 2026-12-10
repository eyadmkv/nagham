/*
 * Coil 3's compose entry points under Coil 2's names. LocalPlatformContext is Coil 2's LocalContext;
 * the painter and the image composable forward to Coil 2's.
 */
package coil3.compose

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImagePainter as Coil2Painter

typealias AsyncImagePainter = Coil2Painter
typealias AsyncImagePainterState = Coil2Painter.State

/** Coil 3's `LocalPlatformContext`, which on Android is the platform context. */
val LocalPlatformContext: androidx.compose.runtime.ProvidableCompositionLocal<Context>
    get() = LocalContext

@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    coil.compose.AsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
    )
}

/** Coil 3's `asPainter()`: a plain painter from a drawable model. */
fun Any.asPainter(): Painter = coil.compose.AsyncImagePainter(this).let { it }
