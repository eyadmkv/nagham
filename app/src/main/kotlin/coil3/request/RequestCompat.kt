/*
 * Written for Nagham on 2026-12-10 for the BitChord player port: Coil 3's request types under Coil
 * 2's names, so the copied screens' bodies stay untouched.
 */
package coil3.request

typealias ImageRequest = coil.request.ImageRequest
typealias SuccessResult = coil.request.SuccessResult
typealias ImageResult = coil.request.ImageResult
typealias ErrorResult = coil.request.ErrorResult

/**
 * Coil 3 reaches its request builder through a nested class, `ImageRequest.Builder(context)`.
 * A Kotlin typealias does not expose nested classifiers, so the copied screens call this
 * factory instead; it hands back Coil 2's builder, which takes the same chain.
 */
fun imageRequestBuilder(context: android.content.Context): coil.request.ImageRequest.Builder =
    coil.request.ImageRequest.Builder(context)

/**
 * Coil 3 keeps extra memory-cache key parts on the builder. Coil 2 has no such field and no
 * getter for the key it already holds, so each extra is folded into the key as it is set.
 * Callers here set the extras once, at the start of a chain.
 */
private val cacheKeyExtras =
    java.util.Collections.synchronizedMap(
        java.util.WeakHashMap<coil.request.ImageRequest.Builder, MutableList<Pair<String, String>>>(),
    )

fun coil.request.ImageRequest.Builder.memoryCacheKeyExtra(
    key: String,
    value: String?,
): coil.request.ImageRequest.Builder = apply {
    val parts = cacheKeyExtras.getOrPut(this) { mutableListOf() }
    parts += key to (value ?: "")
    memoryCacheKey(parts.joinToString("|") { "${it.first}=${it.second}" })
}

/** Coil 3's `SuccessResult.image`; Coil 2 calls the same drawable `drawable`. */
val coil.request.SuccessResult.image: android.graphics.drawable.Drawable get() = drawable
