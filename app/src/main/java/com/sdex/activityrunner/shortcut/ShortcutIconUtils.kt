package com.sdex.activityrunner.shortcut

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.annotation.ColorInt
import androidx.annotation.RequiresApi
import androidx.core.graphics.createBitmap
import kotlin.math.max

private const val ADAPTIVE_CANVAS_SCALE = 108f / 72f
private const val GLYPH_CANVAS_SCALE = 108f / 48f

/**
 * Renders the layers of an adaptive icon edge to edge (the full 108dp canvas) without the
 * system mask, so the launcher masks it once, like the original app icon.
 * [viewportSize] is the size of the visible 72dp area.
 */
@RequiresApi(Build.VERSION_CODES.O)
fun AdaptiveIconDrawable.toFullBleedBitmap(viewportSize: Int): Bitmap {
    val size = (viewportSize * ADAPTIVE_CANVAS_SCALE).toInt()
    val bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap)
    background?.run {
        setBounds(0, 0, size, size)
        draw(canvas)
    }
    foreground?.run {
        setBounds(0, 0, size, size)
        draw(canvas)
    }
    return bitmap
}

/** Where the shortcut icon comes from; it decides which options apply. */
enum class ShortcutIconSource {
    /** An icon-pack glyph or the default bookmark: tinted, drawn on a background color. */
    GLYPH,

    /** A gallery image or a legacy app icon: transparent areas get a background color. */
    IMAGE,

    /** The unmasked layers of an adaptive app icon (see [toFullBleedBitmap]). */
    FULL_BLEED,
}

/**
 * User choices for the shortcut icon. [glyphColor] and [glyphBackground] apply to
 * [ShortcutIconSource.GLYPH], [imageBackground] and [invertImage] to the other sources.
 */
data class ShortcutIconStyle(
    @param:ColorInt val glyphColor: Int = DEFAULT_GLYPH_COLOR,
    @param:ColorInt val glyphBackground: Int = DEFAULT_GLYPH_BACKGROUND,
    @param:ColorInt val imageBackground: Int = DEFAULT_IMAGE_BACKGROUND,
    val invertImage: Boolean = false,
) {

    companion object {
        const val DEFAULT_GLYPH_COLOR = Color.BLACK
        const val DEFAULT_GLYPH_BACKGROUND = Color.WHITE

        // adaptive icons fill transparent areas with black anyway, so black keeps the old look
        const val DEFAULT_IMAGE_BACKGROUND = Color.BLACK
    }
}

fun Bitmap.applyShortcutTweaks(
    source: ShortcutIconSource,
    style: ShortcutIconStyle,
): Bitmap {
    val paint = Paint().apply {
        isAntiAlias = true
        isFilterBitmap = true
        colorFilter = when {
            source == ShortcutIconSource.GLYPH ->
                PorterDuffColorFilter(style.glyphColor, PorterDuff.Mode.SRC_IN)

            style.invertImage -> ShortcutColorInvertColorFilter()
            else -> null
        }
    }

    // An adaptive icon is 108dp; launchers show the inner 72dp and may mask it down to a
    // 66dp circle. Images and app icons fill the 72dp viewport (canvas = 1.5x source).
    // Icon-pack glyphs are drawn with a background, so shrink them to ~48dp to keep their
    // corners inside the circular mask (canvas = 2.25x source).
    val sourceMaxSide = max(width, height)
    val scale = when (source) {
        ShortcutIconSource.FULL_BLEED -> 1f
        ShortcutIconSource.IMAGE -> ADAPTIVE_CANVAS_SCALE
        ShortcutIconSource.GLYPH -> GLYPH_CANVAS_SCALE
    }
    val canvasSize = (sourceMaxSide * scale).toInt()

    val left = (canvasSize - width) / 2f
    val top = (canvasSize - height) / 2f

    val tweakedIcon = createBitmap(
        width = canvasSize,
        height = canvasSize,
        config = this.config ?: Bitmap.Config.ARGB_8888,
    )

    val canvas = Canvas(tweakedIcon)

    when (source) {
        ShortcutIconSource.GLYPH -> canvas.drawColor(style.glyphBackground.opaque())
        ShortcutIconSource.IMAGE -> canvas.drawColor(style.imageBackground.opaque())
        // the adaptive icon layers are opaque already
        ShortcutIconSource.FULL_BLEED -> Unit
    }

    canvas.drawBitmap(
        this,
        left,
        top,
        paint,
    )

    return tweakedIcon
}
