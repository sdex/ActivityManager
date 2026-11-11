package com.sdex.activityrunner.shortcut

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import androidx.core.graphics.createBitmap
import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CreateShortcutViewModelTest {

    private val savedState = SavedStateHandle()
    private val viewModel = CreateShortcutViewModel(savedState)

    @Test
    fun `there is no icon until one is set`() {
        assertThat(viewModel.hasIcon).isFalse()
        assertThat(viewModel.uiState.value.icon).isNull()
    }

    @Test
    fun `the icon is drawn with the current colors`() {
        viewModel.setIcon(opaque(Color.BLACK), ShortcutIconSource.GLYPH)

        viewModel.setIconColor(Color.BLUE)

        val icon = viewModel.uiState.value.icon!!
        assertThat(icon.getPixel(icon.width / 2, icon.height / 2)).isEqualTo(Color.BLUE)
    }

    @Test
    fun `a default icon does not replace a picked one`() {
        viewModel.setImage(opaque(Color.RED))

        viewModel.setDefaultIcon(opaque(Color.BLACK), ShortcutIconSource.GLYPH)

        assertThat(viewModel.uiState.value.iconSource).isEqualTo(ShortcutIconSource.IMAGE)
    }

    @Test
    fun `an adaptive activity icon keeps its layers`() {
        val drawable = AdaptiveIconDrawable(ColorDrawable(Color.RED), ColorDrawable(Color.BLUE))

        viewModel.setDefaultActivityIcon(drawable, launcherIconSize = 48)

        assertThat(viewModel.uiState.value.iconSource).isEqualTo(ShortcutIconSource.FULL_BLEED)
    }

    @Test
    fun `a plain activity icon is an image`() {
        val drawable = BitmapDrawable(Resources.getSystem(), opaque(Color.RED))

        viewModel.setDefaultActivityIcon(drawable, launcherIconSize = 48)

        assertThat(viewModel.uiState.value.iconSource).isEqualTo(ShortcutIconSource.IMAGE)
    }

    @Test
    fun `a glyph is drawn at the requested size`() {
        viewModel.setGlyph(ColorDrawable(Color.BLACK), size = 48)

        assertThat(viewModel.uiState.value.icon!!.width).isEqualTo(108) // 48 * 108 / 48
    }

    @Test
    fun `the glyph is drawn on the background color`() {
        viewModel.setIcon(squareInTransparent(), ShortcutIconSource.GLYPH)

        viewModel.setBackgroundColor(Color.YELLOW)

        assertThat(viewModel.uiState.value.style.glyphBackground).isEqualTo(Color.YELLOW)
        assertThat(viewModel.uiState.value.icon!!.getPixel(0, 0)).isEqualTo(Color.YELLOW)
    }

    @Test
    fun `swap exchanges the glyph colors`() {
        viewModel.setIcon(opaque(Color.BLACK), ShortcutIconSource.GLYPH)
        viewModel.setIconColor(Color.BLUE)
        viewModel.setBackgroundColor(Color.YELLOW)

        viewModel.swapColors()

        val style = viewModel.uiState.value.style
        assertThat(style.glyphColor).isEqualTo(Color.YELLOW)
        assertThat(style.glyphBackground).isEqualTo(Color.BLUE)
    }

    @Test
    fun `reset restores the default glyph colors`() {
        viewModel.setIcon(opaque(Color.BLACK), ShortcutIconSource.GLYPH)
        viewModel.setIconColor(Color.BLUE)
        viewModel.setBackgroundColor(Color.YELLOW)

        viewModel.resetColors()

        val style = viewModel.uiState.value.style
        assertThat(style.glyphColor).isEqualTo(ShortcutIconStyle.DEFAULT_GLYPH_COLOR)
        assertThat(style.glyphBackground).isEqualTo(ShortcutIconStyle.DEFAULT_GLYPH_BACKGROUND)
    }

    @Test
    fun `each color is checked for contrast against the other`() {
        viewModel.setIcon(opaque(Color.BLACK), ShortcutIconSource.GLYPH)
        viewModel.setIconColor(Color.BLUE)
        viewModel.setBackgroundColor(Color.YELLOW)

        assertThat(viewModel.iconColorRequest())
            .isEqualTo(ColorPickerRequest(color = Color.BLUE, contrastColor = Color.YELLOW))
        assertThat(viewModel.backgroundColorRequest())
            .isEqualTo(ColorPickerRequest(color = Color.YELLOW, contrastColor = Color.BLUE))
    }

    @Test
    fun `a glyph shows the colors and hides invert`() {
        viewModel.setGlyph(ColorDrawable(Color.BLACK), size = 48)

        val state = viewModel.uiState.value
        assertThat(state.showColorOptions).isTrue()
        assertThat(state.showInvert).isFalse()
    }

    @Test
    fun `a gallery image shows invert and hides the colors`() {
        viewModel.setImage(opaque(Color.RED))

        val state = viewModel.uiState.value
        assertThat(state.showColorOptions).isFalse()
        assertThat(state.showInvert).isTrue()
    }

    @Test
    fun `an app icon shows invert and hides the colors`() {
        viewModel.setIcon(opaque(Color.RED), ShortcutIconSource.FULL_BLEED)

        val state = viewModel.uiState.value
        assertThat(state.showColorOptions).isFalse()
        assertThat(state.showInvert).isTrue()
    }

    @Test
    fun `colors and invert come back after the process was recreated`() {
        viewModel.setIconColor(Color.BLUE)
        viewModel.setBackgroundColor(Color.YELLOW)
        viewModel.setInvertImage(true)

        val restored = CreateShortcutViewModel(savedState).uiState.value.style

        assertThat(restored).isEqualTo(
            ShortcutIconStyle(
                glyphColor = Color.BLUE,
                glyphBackground = Color.YELLOW,
                invertImage = true,
            ),
        )
    }

    private fun opaque(color: Int): Bitmap = createBitmap(20, 20).apply { eraseColor(color) }

    /** A transparent bitmap with a black square in the middle half. */
    private fun squareInTransparent(): Bitmap = createBitmap(20, 20).apply {
        Canvas(this).drawRect(5f, 5f, 15f, 15f, Paint().apply { color = Color.BLACK })
    }
}
