package com.sdex.activityrunner.shortcut

import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.annotation.ColorInt
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max

/**
 * Holds the shortcut icon and its colors, and produces the final icon.
 *
 * The chosen bitmap survives a configuration change (such as a rotation) here, but it is not put
 * into the saved state: it can be too large for a Bundle. The colors and the invert flag are saved,
 * so they also come back after the process was recreated.
 *
 * Only an icon-pack glyph takes the picked colors. Images and app icons can be inverted instead;
 * transparent areas of an image are filled with [ShortcutIconStyle.imageBackground].
 */
class CreateShortcutViewModel(
    private val savedState: SavedStateHandle,
) : ViewModel() {

    /** The icon before [applyShortcutTweaks]; `null` until an icon is loaded or chosen. */
    private var originalBitmap: Bitmap? = null

    private val _uiState = MutableStateFlow(
        CreateShortcutUiState(
            iconSource = ShortcutIconSource.IMAGE,
            style = restoreStyle(),
        ),
    )
    val uiState: StateFlow<CreateShortcutUiState> = _uiState.asStateFlow()

    val hasIcon: Boolean
        get() = originalBitmap != null

    /**
     * Sets the icon the screen starts with (the activity icon or the default bookmark).
     * Ignored when there is an icon already, for example one the user picked while it was loading.
     */
    fun setDefaultIcon(bitmap: Bitmap, source: ShortcutIconSource) {
        if (hasIcon) return
        setIcon(bitmap, source)
    }

    /** Sets the activity icon as the default; adaptive icons keep their layers unmasked. */
    fun setDefaultActivityIcon(drawable: Drawable, launcherIconSize: Int) {
        if (hasIcon) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            // the launcher applies its own mask
            val viewportSize = max(launcherIconSize, drawable.intrinsicWidth)
            setIcon(drawable.toFullBleedBitmap(viewportSize), ShortcutIconSource.FULL_BLEED)
        } else {
            setIcon(drawable.toBitmap(), ShortcutIconSource.IMAGE)
        }
    }

    /** An icon from the icon pack: a one-color glyph that takes the icon and background colors. */
    fun setGlyph(drawable: Drawable, size: Int) {
        setIcon(drawable.toBitmap(width = size, height = size), ShortcutIconSource.GLYPH)
    }

    /** An image from the gallery. */
    fun setImage(bitmap: Bitmap) {
        setIcon(bitmap, ShortcutIconSource.IMAGE)
    }

    fun setIcon(bitmap: Bitmap, source: ShortcutIconSource) {
        originalBitmap = bitmap
        update { it.copy(iconSource = source) }
    }

    fun setIconColor(@ColorInt color: Int) {
        updateStyle { it.copy(glyphColor = color) }
    }

    fun setBackgroundColor(@ColorInt color: Int) {
        updateStyle { it.copy(glyphBackground = color) }
    }

    fun swapColors() {
        updateStyle { it.copy(glyphColor = it.glyphBackground, glyphBackground = it.glyphColor) }
    }

    fun resetColors() {
        val defaults = ShortcutIconStyle()
        updateStyle {
            it.copy(glyphColor = defaults.glyphColor, glyphBackground = defaults.glyphBackground)
        }
    }

    fun setInvertImage(invert: Boolean) {
        if (_uiState.value.style.invertImage == invert) return
        updateStyle { it.copy(invertImage = invert) }
    }

    /** What the icon color picker opens with: the glyph color, checked against the background. */
    fun iconColorRequest() = with(_uiState.value.style) {
        ColorPickerRequest(color = glyphColor, contrastColor = glyphBackground)
    }

    /** What the background color picker opens with: the background, checked against the glyph. */
    fun backgroundColorRequest() = with(_uiState.value.style) {
        ColorPickerRequest(color = glyphBackground, contrastColor = glyphColor)
    }

    private fun updateStyle(transform: (ShortcutIconStyle) -> ShortcutIconStyle) {
        update { it.copy(style = transform(it.style)) }
        saveStyle(_uiState.value.style)
    }

    private fun update(transform: (CreateShortcutUiState) -> CreateShortcutUiState) {
        val state = transform(_uiState.value)
        _uiState.value = state.copy(
            icon = originalBitmap?.applyShortcutTweaks(state.iconSource, state.style),
        )
    }

    private fun restoreStyle(): ShortcutIconStyle {
        val defaults = ShortcutIconStyle()
        return ShortcutIconStyle(
            glyphColor = savedState[STATE_GLYPH_COLOR] ?: defaults.glyphColor,
            glyphBackground = savedState[STATE_GLYPH_BACKGROUND] ?: defaults.glyphBackground,
            invertImage = savedState[STATE_INVERT_IMAGE] ?: defaults.invertImage,
        )
    }

    private fun saveStyle(style: ShortcutIconStyle) {
        savedState[STATE_GLYPH_COLOR] = style.glyphColor
        savedState[STATE_GLYPH_BACKGROUND] = style.glyphBackground
        savedState[STATE_INVERT_IMAGE] = style.invertImage
    }

    private companion object {
        const val STATE_GLYPH_COLOR = "state_glyph_color"
        const val STATE_GLYPH_BACKGROUND = "state_glyph_background"
        const val STATE_INVERT_IMAGE = "state_invert_image"
    }
}

/**
 * @property icon the final shortcut icon, `null` until an icon is loaded or chosen
 */
data class CreateShortcutUiState(
    val iconSource: ShortcutIconSource,
    val style: ShortcutIconStyle,
    val icon: Bitmap? = null,
) {
    /** Only an icon-pack glyph is drawn in the picked icon and background colors. */
    val showColorOptions: Boolean
        get() = iconSource == ShortcutIconSource.GLYPH

    /** Images and app icons keep their own colors, which can only be inverted. */
    val showInvert: Boolean
        get() = !showColorOptions
}

data class ColorPickerRequest(
    @param:ColorInt val color: Int,
    @param:ColorInt val contrastColor: Int?,
)
