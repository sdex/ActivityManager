package com.sdex.activityrunner.shortcut

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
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

/**
 * @param isAdaptiveBitmap the source is an image or an app icon (no background is drawn).
 * @param isFullBleed the source already covers the full adaptive canvas
 * (see [toFullBleedBitmap]), so no padding is added.
 */
fun Bitmap.applyShortcutTweaks(
    isAdaptiveBitmap: Boolean,
    invertIconColors: Boolean,
    isFullBleed: Boolean = false,
): Bitmap {
    val paint = Paint().apply {
        isAntiAlias = true
        isFilterBitmap = true
        if (invertIconColors) {
            colorFilter = ShortcutColorInvertColorFilter()
        }
    }

    // An adaptive icon is 108dp; launchers show the inner 72dp and may mask it down to a
    // 66dp circle. Images and app icons fill the 72dp viewport (canvas = 1.5x source).
    // Icon-pack glyphs are drawn with a background, so shrink them to ~48dp to keep their
    // corners inside the circular mask (canvas = 2.25x source).
    val sourceMaxSide = max(width, height)
    val scale = when {
        isFullBleed -> 1f
        isAdaptiveBitmap -> ADAPTIVE_CANVAS_SCALE
        else -> GLYPH_CANVAS_SCALE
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

    if (!isAdaptiveBitmap) {
        val backgroundColor = if (invertIconColors) {
            Color.BLACK
        } else {
            Color.WHITE
        }
        canvas.drawColor(backgroundColor)
    }

    canvas.drawBitmap(
        this,
        left,
        top,
        paint,
    )

    return tweakedIcon
}
