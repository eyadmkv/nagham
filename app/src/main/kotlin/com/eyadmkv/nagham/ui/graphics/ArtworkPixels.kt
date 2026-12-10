package com.eyadmkv.nagham.ui.graphics

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.palette.graphics.Palette
import coil3.Image
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap

fun ImageRequest.Builder.forPixelAccess(): ImageRequest.Builder = allowHardware(false)

fun Image.toImageBitmap(): ImageBitmap = toBitmap().asImageBitmap()

/** Every pixel of [image], packed ARGB, row by row. */
fun ImageBitmap.argbPixels(): IntArray = IntArray(width * height).also { readPixels(it) }

/*
 * `imageBitmapOf` and `paletteSwatches` below are copied from BitChord
 * (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0, with `actual` dropped and the
 * package changed; the rest of this file is Nagham's. Nagham is GPL-3.0 as well, so these two
 * stay under that licence and the corresponding source ships with every build (docs/RELEASING.md).
 */
fun imageBitmapOf(pixels: IntArray, width: Int, height: Int): ImageBitmap =
    Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()

fun paletteSwatches(image: ImageBitmap, maxColors: Int, clearFilters: Boolean): List<Swatch> {
    val builder = Palette.from(image.asAndroidBitmap()).maximumColorCount(maxColors)
    if (clearFilters) builder.clearFilters()
    return builder.generate().swatches.map { Swatch(it.rgb, it.population) }
}

/** One colour the palette found, with how many pixels carried it. */
class Swatch(val rgb: Int, val population: Int)
