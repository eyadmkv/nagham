/*
 * Written for Nagham on 2026-12-10, for the BitChord player port.
 *
 * BitChord's player is written against Coil 3, whose image loading is suspend and whose types live
 * under `coil3`. Nagham is on Coil 2, and the copied screens are not to be edited. This stands the
 * handful of Coil 3 names they use up against Coil 2, so the bodies stay exactly as they are:
 *
 *  - `coil3.PlatformContext` is Android's `Context` on this app's one platform.
 *  - `coil3.compose.LocalPlatformContext` is Coil 2's `LocalContext`.
 *  - `coil3.SingletonImageLoader.get(context).execute(request)` runs a request on Coil 2's loader
 *    and hands back a `coil.request.SuccessResult`, which is the same type name in both versions.
 *  - `coil3.Image` is Coil 2's `Drawable`, so `toImageBitmap()` converts as it always did.
 */
package coil3

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult

/** On Android, Coil 3's `PlatformContext` is just the platform context. */
typealias PlatformContext = Context

/** Coil 3 hands back an `Image`; Coil 2 hands back a [Drawable]. */
typealias Image = Drawable

/** Coil 3's `BitmapImage` is Coil 2's drawable behind the same call. */
typealias BitmapImage = Drawable

/** Coil 2's drawable as a Compose bitmap, under the name the copied code calls. */
fun Image.toImageBitmap(): ImageBitmap = asImageBitmap()

/**
 * `SingletonImageLoader.get(context).execute(request)`.
 *
 * Coil 2's loader already has `execute` returning a `ImageResult`; this is the same call with the
 * same meaning, named the way the copied screens expect.
 */
object SingletonImageLoader {
    fun get(context: Context): Loader = Loader(context)
}

class Loader(private val context: Context) {
    suspend fun execute(request: ImageRequest): coil.request.ImageResult =
        context.imageLoader.execute(request)
}

/** Convenience for the copied code's `(result as? SuccessResult)?.image?.toImageBitmap()` chain. */
val SuccessResult.image: Drawable get() = drawable
