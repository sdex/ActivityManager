package com.sdex.activityrunner.shortcut

import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShortcutColorsTest {

    @Test
    fun `parse hex color with and without hash`() {
        assertEquals(0xFFFF9800.toInt(), parseHexColor("FF9800"))
        assertEquals(0xFFFF9800.toInt(), parseHexColor("#ff9800"))
        assertEquals(0xFFFF9800.toInt(), parseHexColor("  #Ff9800 "))
    }

    @Test
    fun `parse hex color rejects other formats`() {
        assertNull(parseHexColor(""))
        assertNull(parseHexColor("#FFF"))
        assertNull(parseHexColor("FF98001"))
        assertNull(parseHexColor("80FF9800"))
        assertNull(parseHexColor("GG9800"))
    }

    @Test
    fun `format hex color ignores alpha`() {
        assertEquals("#FF9800", 0x80FF9800.toInt().toHexColor())
        assertEquals("#000000", Color.BLACK.toHexColor())
        assertEquals("#00000A", 0x0A.toHexColor())
    }

    @Test
    fun `format and parse round trip`() {
        SHORTCUT_COLOR_PRESETS.forEach { color ->
            assertEquals(color, parseHexColor(color.toHexColor()))
        }
    }

    @Test
    fun `opaque sets full alpha`() {
        assertEquals(0xFF123456.toInt(), 0x00123456.opaque())
        assertEquals(Color.WHITE, Color.WHITE.opaque())
    }

    @Test
    fun `contrast ratio`() {
        assertEquals(21.0, contrastRatio(Color.BLACK, Color.WHITE), 0.01)
        assertEquals(1.0, contrastRatio(Color.RED, Color.RED), 0.01)
        // alpha is ignored
        assertEquals(21.0, contrastRatio(0x00000000, Color.WHITE), 0.01)
        assertTrue(contrastRatio(0xFFFFC107.toInt(), Color.WHITE) < MIN_ICON_CONTRAST)
    }

    @Test
    fun `presets are opaque and unique`() {
        assertEquals(SHORTCUT_COLOR_PRESETS.size, SHORTCUT_COLOR_PRESETS.toSet().size)
        SHORTCUT_COLOR_PRESETS.forEach { assertEquals(it, it.opaque()) }
    }
}
