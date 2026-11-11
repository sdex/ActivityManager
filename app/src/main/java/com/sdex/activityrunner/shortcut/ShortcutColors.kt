package com.sdex.activityrunner.shortcut

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import java.util.Locale

/** Colors offered as one-tap presets in the color picker. */
val SHORTCUT_COLOR_PRESETS: List<Int> = listOf(
    0xFF000000, // black
    0xFFFFFFFF, // white
    0xFF9E9E9E, // gray
    0xFFF44336, // red
    0xFFE91E63, // pink
    0xFF9C27B0, // purple
    0xFF673AB7, // deep purple
    0xFF3F51B5, // indigo
    0xFF2196F3, // blue
    0xFF03A9F4, // light blue
    0xFF00BCD4, // cyan
    0xFF009688, // teal
    0xFF4CAF50, // green
    0xFF8BC34A, // light green
    0xFFFFC107, // amber
    0xFFFF9800, // orange
).map { it.toInt() }

/**
 * The contrast ratio a glyph needs against its background to stay recognizable
 * (WCAG 2.1, non-text contrast).
 */
const val MIN_ICON_CONTRAST = 3.0

/** Drops the alpha channel: shortcut icon colors are always opaque. */
@ColorInt
fun Int.opaque(): Int = this or 0xFF000000.toInt()

/** Formats a color as `#RRGGBB`, ignoring alpha. */
fun Int.toHexColor(): String = String.format(Locale.ROOT, "#%06X", this and 0xFFFFFF)

/**
 * Parses `RRGGBB` or `#RRGGBB` (case-insensitive, surrounding spaces ignored) into an opaque
 * color, or returns `null` if the text is not a 6-digit hex color.
 */
@ColorInt
fun parseHexColor(text: String): Int? {
    val hex = text.trim().removePrefix("#")
    if (hex.length != 6 || !hex.all { it.isHexDigit() }) {
        return null
    }
    return hex.toInt(16).opaque()
}

private fun Char.isHexDigit() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

/** The contrast ratio between two opaque colors, from 1.0 to 21.0. */
fun contrastRatio(@ColorInt first: Int, @ColorInt second: Int): Double =
    ColorUtils.calculateContrast(first.opaque(), second.opaque())

/** Shows [color] as a round swatch with a thin outline, so white is visible on light themes. */
fun View.setSwatchColor(@ColorInt color: Int) {
    val outline = MaterialColors.getColor(
        this,
        com.google.android.material.R.attr.colorOutline,
        Color.GRAY,
    )
    background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setStroke((resources.displayMetrics.density).toInt().coerceAtLeast(1), outline)
    }
}
