package com.geecee.escapelauncher.core.ui.utils

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance

/**
 * Draws an icon in the theme's colours: in shades between the colour of the app's name and the colour that goes on
 * top of that one. Its dark parts take the darker of the two.
 *
 * An icon that is a shape in one colour gets the colour of the name, or it could be hard to see on the background.
 */
@Composable
internal fun rememberTintedIconFilter(icon: ImageBitmap, nameColor: Color): ColorFilter {
    val colorScheme = MaterialTheme.colorScheme
    val name = nameColor.copy(alpha = 1f)
    // Names on a wallpaper use the fixed colour
    val onName = if (name == colorScheme.primaryFixed) colorScheme.onPrimaryFixed else colorScheme.onPrimary
    val isSingleColourShape = remember(icon) { icon.isSingleColourShape() }
    return remember(isSingleColourShape, name, onName) {
        if (isSingleColourShape) return@remember ColorFilter.tint(name)
        val (dark, light) = listOf(name, onName).sortedBy { it.luminance() }
        ColorFilter.colorMatrix(brightnessToColour(dark, light))
    }
}

/** Replaces each colour with one between [dark] and [light], by how bright it is. Transparency stays the same. */
private fun brightnessToColour(dark: Color, light: Color): ColorMatrix {
    fun row(from: Float, to: Float) = floatArrayOf(
        0.2126f * (to - from), // How much red, green and blue add to the brightness
        0.7152f * (to - from),
        0.0722f * (to - from),
        0f,
        from * 255f
    )

    return ColorMatrix(
        row(dark.red, light.red) +
                row(dark.green, light.green) +
                row(dark.blue, light.blue) +
                floatArrayOf(0f, 0f, 0f, 1f, 0f)
    )
}
