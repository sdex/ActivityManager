package com.sdex.activityrunner.shortcut

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.sdex.activityrunner.R
import com.sdex.activityrunner.databinding.DialogShortcutColorBinding
import com.sdex.activityrunner.extensions.createBottomSheetDialog
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener
import java.util.Locale

/**
 * Picks an opaque color for the shortcut icon: presets, an HSV wheel with a brightness slider,
 * and a hex field. The result is delivered with [FragmentManager.setFragmentResult]:
 * the request key passed to [show], with the color in [KEY_COLOR].
 */
class ShortcutColorPickerDialog : BottomSheetDialogFragment() {

    private var _binding: DialogShortcutColorBinding? = null
    private val binding get() = _binding!!

    @ColorInt
    private var currentColor = 0

    // set while the hex field is updated from code, so its listener ignores the change
    private var isUpdatingHex = false

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return createBottomSheetDialog()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val contextThemeWrapper = ContextThemeWrapper(activity, R.style.AppTheme)
        _binding = DialogShortcutColorBinding.inflate(
            inflater.cloneInContext(contextThemeWrapper),
            container,
            false,
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val args = requireArguments()
        val initialColor = args.getInt(ARG_COLOR).opaque()
        currentColor = savedInstanceState?.getInt(STATE_COLOR) ?: initialColor

        binding.title.setText(args.getInt(ARG_TITLE))
        binding.currentSwatch.setSwatchColor(initialColor)

        setUpPresets()
        setUpWheel()
        setUpHexField()

        binding.cancel.setOnClickListener { dismiss() }
        binding.select.setOnClickListener {
            parentFragmentManager.setFragmentResult(
                args.getString(ARG_REQUEST_KEY)!!,
                bundleOf(KEY_COLOR to currentColor),
            )
            dismiss()
        }

        showColor(currentColor, updateWheel = true)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_COLOR, currentColor)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setUpPresets() {
        val size = resources.getDimensionPixelSize(R.dimen.color_picker_swatch_size)
        val margin = resources.getDimensionPixelSize(R.dimen.color_picker_swatch_margin)
        SHORTCUT_COLOR_PRESETS.forEach { color ->
            val swatch = View(requireContext()).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = size
                    height = size
                    setMargins(margin, margin, margin, margin)
                }
                setSwatchColor(color)
                contentDescription = color.toHexColor()
                isClickable = true
                isFocusable = true
                setOnClickListener { showColor(color, updateWheel = true) }
            }
            binding.presets.addView(swatch)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setUpWheel() {
        binding.colorPickerView.attachBrightnessSlider(binding.brightnessSlideBar)
        binding.colorPickerView.setColorListener(
            ColorEnvelopeListener { envelope, fromUser ->
                // colors set from code (presets, hex, initial color) are already shown
                if (fromUser) {
                    showColor(envelope.color.opaque(), updateWheel = false)
                }
            },
        )
        // keep the bottom sheet from moving while the user drags inside the picker
        val keepTouches = View.OnTouchListener { v, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                v.parent.requestDisallowInterceptTouchEvent(true)
            }
            false
        }
        binding.colorPickerView.setOnTouchListener(keepTouches)
        binding.brightnessSlideBar.setOnTouchListener(keepTouches)
    }

    private fun setUpHexField() {
        // the field accepts only up to 6 hex digits, so a color is applied once it is complete
        binding.hex.doAfterTextChanged { text ->
            if (isUpdatingHex) return@doAfterTextChanged
            val color = parseHexColor(text?.toString().orEmpty())
            if (color != null && color != currentColor) {
                showColor(color, updateWheel = true, updateHex = false)
            }
        }
    }

    private fun showColor(
        @ColorInt color: Int,
        updateWheel: Boolean,
        updateHex: Boolean = true,
    ) {
        currentColor = color
        binding.newSwatch.setSwatchColor(color)
        if (updateHex) {
            isUpdatingHex = true
            binding.hex.setText(color.toHexColor().removePrefix("#"))
            binding.hex.setSelection(binding.hex.length())
            isUpdatingHex = false
        }
        if (updateWheel) {
            selectOnWheel(color)
        }
        showContrast(color)
    }

    private fun selectOnWheel(@ColorInt color: Int) {
        val wheel = binding.colorPickerView
        val select = {
            try {
                wheel.selectByHsvColor(color)
            } catch (_: IllegalAccessException) {
                // only thrown for a custom palette; this picker always uses the HSV palette
            }
        }
        // the wheel needs its size to place the selector
        if (wheel.width > 0) select() else wheel.post { select() }
    }

    private fun showContrast(@ColorInt color: Int) {
        val args = requireArguments()
        if (!args.containsKey(ARG_CONTRAST_COLOR)) {
            binding.contrastWarning.isVisible = false
            return
        }
        val ratio = contrastRatio(color, args.getInt(ARG_CONTRAST_COLOR))
        binding.contrastWarning.isVisible = ratio < MIN_ICON_CONTRAST
        binding.contrastWarning.text = getString(
            R.string.color_picker_low_contrast,
            String.format(Locale.getDefault(), "%.1f", ratio),
        )
    }

    companion object {

        const val KEY_COLOR = "color"

        private const val TAG = "ShortcutColorPickerDialog"
        private const val ARG_REQUEST_KEY = "request_key"
        private const val ARG_TITLE = "title"
        private const val ARG_COLOR = "color"
        private const val ARG_CONTRAST_COLOR = "contrast_color"
        private const val STATE_COLOR = "state_color"

        /**
         * @param contrastColor if set, a warning is shown when the picked color has too little
         * contrast against it (the other color of the glyph icon).
         */
        fun show(
            fragmentManager: FragmentManager,
            requestKey: String,
            @StringRes title: Int,
            @ColorInt color: Int,
            @ColorInt contrastColor: Int? = null,
        ) {
            ShortcutColorPickerDialog().apply {
                arguments = bundleOf(
                    ARG_REQUEST_KEY to requestKey,
                    ARG_TITLE to title,
                    ARG_COLOR to color,
                ).apply {
                    contrastColor?.let { putInt(ARG_CONTRAST_COLOR, it) }
                }
            }.show(fragmentManager, TAG)
        }
    }
}
