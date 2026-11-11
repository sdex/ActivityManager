package com.sdex.activityrunner.shortcut

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShortcutIconUtilsTest {

    private val cyan = 0xFF00FFFF.toInt()

    @Test
    fun `glyph is tinted and drawn on the background color`() {
        val glyph = squareInTransparent(size = 20, color = Color.BLACK)
        val style = ShortcutIconStyle(glyphColor = Color.BLUE, glyphBackground = Color.YELLOW)

        val icon = glyph.applyShortcutTweaks(ShortcutIconSource.GLYPH, style)

        assertEquals(45, icon.width) // 20 * 108 / 48
        assertEquals(Color.YELLOW, icon.getPixel(0, 0))
        assertEquals(Color.BLUE, icon.center())
    }

    @Test
    fun `glyph ignores invert`() {
        val glyph = squareInTransparent(size = 20, color = Color.BLACK)
        val style = ShortcutIconStyle(invertImage = true)

        val icon = glyph.applyShortcutTweaks(ShortcutIconSource.GLYPH, style)

        assertEquals(ShortcutIconStyle.DEFAULT_GLYPH_BACKGROUND, icon.getPixel(0, 0))
        assertEquals(ShortcutIconStyle.DEFAULT_GLYPH_COLOR, icon.center())
    }

    @Test
    fun `image keeps its colors and fills transparent areas`() {
        val image = squareInTransparent(size = 20, color = Color.RED)
        val style = ShortcutIconStyle(imageBackground = Color.GREEN)

        val icon = image.applyShortcutTweaks(ShortcutIconSource.IMAGE, style)

        assertEquals(30, icon.width) // 20 * 108 / 72
        assertEquals(Color.GREEN, icon.getPixel(0, 0))
        assertEquals(Color.RED, icon.center())
    }

    @Test
    fun `image default background is black like before`() {
        val image = squareInTransparent(size = 20, color = Color.RED)

        val icon = image.applyShortcutTweaks(ShortcutIconSource.IMAGE, ShortcutIconStyle())

        assertEquals(Color.BLACK, icon.getPixel(0, 0))
    }

    @Test
    fun `invert changes the image but not the background color`() {
        val image = squareInTransparent(size = 20, color = Color.RED)
        val style = ShortcutIconStyle(imageBackground = Color.GREEN, invertImage = true)

        val icon = image.applyShortcutTweaks(ShortcutIconSource.IMAGE, style)

        assertEquals(Color.GREEN, icon.getPixel(0, 0))
        assertEquals(cyan, icon.center())
    }

    @Test
    fun `full bleed icon is not padded and gets no background`() {
        val layers = createBitmap(24, 24).apply { eraseColor(Color.RED) }

        val icon = layers.applyShortcutTweaks(
            ShortcutIconSource.FULL_BLEED,
            ShortcutIconStyle(imageBackground = Color.GREEN),
        )

        assertEquals(24, icon.width)
        assertEquals(Color.RED, icon.getPixel(0, 0))
    }

    @Test
    fun `full bleed icon can be inverted`() {
        val layers = createBitmap(24, 24).apply { eraseColor(Color.RED) }

        val icon = layers.applyShortcutTweaks(
            ShortcutIconSource.FULL_BLEED,
            ShortcutIconStyle(invertImage = true),
        )

        assertEquals(cyan, icon.center())
    }

    /** A transparent bitmap with an opaque square in the middle half. */
    private fun squareInTransparent(size: Int, color: Int): Bitmap {
        val bitmap = createBitmap(size, size)
        val quarter = size / 4f
        Canvas(bitmap).drawRect(
            quarter,
            quarter,
            size - quarter,
            size - quarter,
            Paint().apply { this.color = color },
        )
        return bitmap
    }

    private fun Bitmap.center() = getPixel(width / 2, height / 2)
}
