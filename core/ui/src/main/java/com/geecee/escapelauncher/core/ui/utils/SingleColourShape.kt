package com.geecee.escapelauncher.core.ui.utils

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.max
import kotlin.math.min

private const val VISIBLE_ALPHA = 128
private const val MAX_BRIGHTNESS_RANGE = 0.1f

/** Whether an icon is a shape in one colour with nothing behind it, like those in line icon packs */
internal fun ImageBitmap.isSingleColourShape(): Boolean {
    val pixels = IntArray(width * height)
    readPixels(pixels)
    return isSingleColourShape(pixels)
}

/** @param pixels colours as ARGB numbers */
internal fun isSingleColourShape(pixels: IntArray): Boolean {
    var darkest = 1f
    var lightest = 0f
    var hasShape = false
    var hasGap = false
    for (pixel in pixels) {
        if (pixel ushr 24 < VISIBLE_ALPHA) {
            hasGap = true
            continue
        }
        hasShape = true
        val brightness = brightness(pixel)
        darkest = min(darkest, brightness)
        lightest = max(lightest, brightness)
        if (lightest - darkest > MAX_BRIGHTNESS_RANGE) return false
    }
    return hasShape && hasGap
}

private fun brightness(pixel: Int) =
    (0.2126f * (pixel shr 16 and 0xFF) + 0.7152f * (pixel shr 8 and 0xFF) + 0.0722f * (pixel and 0xFF)) / 255f
