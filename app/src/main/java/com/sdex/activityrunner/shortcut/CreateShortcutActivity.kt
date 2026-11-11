package com.sdex.activityrunner.shortcut

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmapOrNull
import androidx.core.view.MenuProvider
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.google.android.material.textfield.TextInputLayout
import com.maltaisn.icondialog.IconDialog
import com.maltaisn.icondialog.IconDialogSettings
import com.maltaisn.icondialog.data.Icon
import com.maltaisn.icondialog.pack.IconDrawableLoader
import com.maltaisn.icondialog.pack.IconPack
import com.maltaisn.icondialog.pack.IconPackLoader
import com.maltaisn.iconpack.mdi.createMaterialDesignIconPack
import com.sdex.activityrunner.R
import com.sdex.activityrunner.app.ActivityModel
import com.sdex.activityrunner.commons.BaseActivity
import com.sdex.activityrunner.databinding.ActivityAddShortcutBinding
import com.sdex.activityrunner.db.history.HistoryModel
import com.sdex.activityrunner.extensions.serializable
import com.sdex.activityrunner.shortcut.widget.ShortcutWidgetProvider
import com.sdex.activityrunner.util.makeShortcutIntent
import kotlinx.coroutines.launch
import kotlin.properties.Delegates

/**
 * Possible icons:
 *  default - R.drawable.bookmark_24px
 *  icon from icon pack
 *  image from gallery
 *  activity icon
 */
class CreateShortcutActivity : BaseActivity(), IconDialog.Callback {

    private lateinit var binding: ActivityAddShortcutBinding

    private val pickMedia = registerForActivityResult(PickVisualMedia()) { uri ->
        uri?.let { loadIcon(uri) }
    }
    private var launcherLargeIconSize by Delegates.notNull<Int>()
    private val viewModel: CreateShortcutViewModel by viewModels()
    private var iconPack: IconPack? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddShortcutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbarContainer.toolbar.apply {
            setNavigationIcon(R.drawable.ic_close)
            setNavigationIconTint(
                ContextCompat.getColor(this@CreateShortcutActivity, R.color.white),
            )
            setNavigationContentDescription(android.R.string.cancel)
            setNavigationOnClickListener {
                finish()
            }
            setSupportActionBar(this)
        }

        val activityModel = intent?.serializable<ActivityModel>(ARG_ACTIVITY_MODEL)
        val historyModel = intent?.serializable<HistoryModel>(ARG_HISTORY_MODEL)

        // launch with root is available only for external activities
        binding.launchWithRoot.isVisible = (activityModel != null)

        addMenuProvider(
            AddShortcutMenuProvider(
                activityModel = activityModel,
                historyModel = historyModel,
            ),
        )

        val loader = IconPackLoader(applicationContext)
        iconPack = createMaterialDesignIconPack(loader)
        iconPack?.loadDrawables(loader.drawableLoader)

        val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        launcherLargeIconSize = activityManager.launcherLargeIconSize

        // after a rotation the ViewModel already has the icon, possibly one the user picked
        if (activityModel != null && !viewModel.hasIcon) {
            loadActivityIcon(activityModel)
        }

        if (activityModel != null) {
            binding.activityInfo.isVisible = true
            binding.className.text = activityModel.componentName.className

            binding.rootWarning.isVisible = activityModel.launchRequiresRoot
            binding.launchWithRoot.isChecked = activityModel.launchRequiresRoot

            binding.label.doOnTextChanged { _, _, _, count ->
                binding.valueLayout.endIconMode = if (count == 0) {
                    TextInputLayout.END_ICON_DROPDOWN_MENU
                } else {
                    TextInputLayout.END_ICON_CLEAR_TEXT
                }
            }
            val labels = setOf(activityModel.label, activityModel.name)
                .filterNot { it.isNullOrBlank() }
                .toTypedArray()
            binding.label.setText(labels.firstOrNull())
            binding.label.text?.let { binding.label.setSelection(it.length) }
            binding.label.setSimpleItems(labels)
        }

        if (historyModel != null) {
            binding.label.setText(historyModel.name)
            binding.valueLayout.endIconMode = TextInputLayout.END_ICON_CLEAR_TEXT

            ContextCompat.getDrawable(this, R.drawable.bookmark_24px)
                ?.toBitmapOrNull()
                ?.let { viewModel.setDefaultIcon(it, ShortcutIconSource.GLYPH) }
        }

        binding.invertIconColors.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setInvertImage(isChecked)
        }

        setUpColorOptions()

        lifecycleScope.launch {
            viewModel.uiState.flowWithLifecycle(lifecycle)
                .collect { render(it) }
        }

        binding.changeIconButton.setOnClickListener {
            showIconMenu(it)
        }
    }

    private fun loadActivityIcon(activityModel: ActivityModel) {
        Glide.with(this)
            .load(activityModel)
            .error(R.drawable.bookmark_24px)
            .into(
                object : CustomTarget<Drawable>() {
                    override fun onResourceReady(
                        resource: Drawable,
                        transition: Transition<in Drawable>?,
                    ) {
                        viewModel.setDefaultActivityIcon(resource, launcherLargeIconSize)
                    }

                    override fun onLoadCleared(placeholder: Drawable?) {
                    }
                },
            )
    }

    private fun createShortcut(
        activityModel: ActivityModel?,
        historyModel: HistoryModel?,
        asWidget: Boolean = false,
    ) {
        binding.valueLayout.error = null
        val shortcutName = binding.label.text.toString()
        if (shortcutName.isBlank()) {
            binding.valueLayout.error = getString(R.string.shortcut_name_empty)
            return
        }

        val shortcutBitmap = viewModel.uiState.value.icon

        val intent = activityModel?.makeShortcutIntent(
            context = this,
            useRoot = binding.launchWithRoot.isChecked,
        ) ?: historyModel?.makeShortcutIntent()

        if (intent != null && asWidget) {
            // a widget has no launcher badge, unlike a pinned shortcut
            val requested = ShortcutWidgetProvider.requestPin(
                context = this,
                label = shortcutName,
                intent = intent,
                icon = shortcutBitmap,
            )
            if (!requested) {
                Toast.makeText(this, R.string.shortcut_widget_not_supported, Toast.LENGTH_SHORT)
                    .show()
                return
            }
        } else if (intent != null) {
            createShortcut(
                context = this,
                name = shortcutName,
                intent = intent,
                icon = shortcutBitmap,
            )
        }

        finish()
    }

    private fun render(state: CreateShortcutUiState) {
        // preview the icon the way the launcher shows it: as an adaptive icon
        binding.icon.setImageDrawable(
            state.icon?.let { IconCompat.createWithAdaptiveBitmap(it).loadDrawable(this) },
        )

        binding.iconColorRow.isVisible = state.showColorOptions
        binding.backgroundColorRow.isVisible = state.showColorOptions
        binding.colorActions.isVisible = state.showColorOptions
        binding.invertIconColors.isVisible = state.showInvert
        binding.invertIconColors.isChecked = state.style.invertImage

        binding.iconColorSwatch.setSwatchColor(state.style.glyphColor)
        binding.iconColorValue.text = state.style.glyphColor.toHexColor()
        binding.backgroundColorSwatch.setSwatchColor(state.style.glyphBackground)
        binding.backgroundColorValue.text = state.style.glyphBackground.toHexColor()
    }

    private fun setUpColorOptions() {
        val fragments = supportFragmentManager
        fragments.setFragmentResultListener(REQUEST_ICON_COLOR, this) { _, result ->
            viewModel.setIconColor(result.getInt(ShortcutColorPickerDialog.KEY_COLOR))
        }
        fragments.setFragmentResultListener(REQUEST_BACKGROUND_COLOR, this) { _, result ->
            viewModel.setBackgroundColor(result.getInt(ShortcutColorPickerDialog.KEY_COLOR))
        }

        binding.iconColorRow.setOnClickListener {
            showColorPicker(
                requestKey = REQUEST_ICON_COLOR,
                title = R.string.shortcut_icon_color,
                request = viewModel.iconColorRequest(),
            )
        }
        binding.backgroundColorRow.setOnClickListener {
            showColorPicker(
                requestKey = REQUEST_BACKGROUND_COLOR,
                title = R.string.shortcut_background_color,
                request = viewModel.backgroundColorRequest(),
            )
        }
        binding.swapColors.setOnClickListener { viewModel.swapColors() }
        binding.resetColors.setOnClickListener { viewModel.resetColors() }
    }

    private fun showColorPicker(
        requestKey: String,
        @StringRes title: Int,
        request: ColorPickerRequest,
    ) {
        ShortcutColorPickerDialog.show(
            fragmentManager = supportFragmentManager,
            requestKey = requestKey,
            title = title,
            color = request.color,
            contrastColor = request.contrastColor,
        )
    }

    override val iconDialogIconPack: IconPack?
        get() = iconPack

    override fun onIconDialogIconsSelected(dialog: IconDialog, icons: List<Icon>) {
        val icon = icons.first()
        IconDrawableLoader(this).loadDrawable(icon)
        icon.drawable?.let { viewModel.setGlyph(it, launcherLargeIconSize) }
    }

    private fun showIconMenu(it: View) {
        val popupMenu = PopupMenu(this, it)
        popupMenu.inflate(R.menu.shortcut_icon)
        popupMenu.setOnMenuItemClickListener { menuItem ->
            if (menuItem.itemId == R.id.pick_gallery) {
                pickMedia.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            } else if (menuItem.itemId == R.id.pick_icon) {
                if (iconPack != null) {
                    val iconDialog = IconDialog.newInstance(
                        IconDialogSettings {
                            showSelectBtn = false
                        },
                    )
                    iconDialog.show(supportFragmentManager, ICON_DIALOG_TAG)
                } else {
                    Toast.makeText(
                        this,
                        R.string.icons_loading_error,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            true
        }
        popupMenu.show()
    }

    private fun loadIcon(uri: Uri) {
        Glide.with(this)
            .asBitmap()
            .load(uri)
            .error(R.drawable.bookmark_24px)
            .apply(
                RequestOptions().centerCrop(),
            )
            .into(
                object : CustomTarget<Bitmap>(
                    launcherLargeIconSize,
                    launcherLargeIconSize,
                ) {
                    override fun onResourceReady(
                        resource: Bitmap,
                        transition: Transition<in Bitmap>?,
                    ) {
                        viewModel.setImage(resource)
                    }

                    override fun onLoadCleared(placeholder: Drawable?) {
                    }
                },
            )
    }

    private inner class AddShortcutMenuProvider(
        private val activityModel: ActivityModel? = null,
        private val historyModel: HistoryModel? = null,
    ) : MenuProvider {
        override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            menuInflater.inflate(R.menu.add_shortcut_menu, menu)
            menu.findItem(R.id.action_save_widget)?.isVisible =
                ShortcutWidgetProvider.isPinSupported(this@CreateShortcutActivity)
        }

        override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
            return when (menuItem.itemId) {
                R.id.action_save -> {
                    createShortcut(activityModel, historyModel)
                    true
                }

                R.id.action_save_widget -> {
                    createShortcut(activityModel, historyModel, asWidget = true)
                    true
                }

                else -> false
            }
        }
    }

    companion object {

        private const val ARG_ACTIVITY_MODEL = "arg_activity_model"
        private const val ARG_HISTORY_MODEL = "arg_history_model"
        private const val ICON_DIALOG_TAG = "icons_dialog"
        private const val REQUEST_ICON_COLOR = "request_icon_color"
        private const val REQUEST_BACKGROUND_COLOR = "request_background_color"

        fun start(context: Context, activityModel: ActivityModel) {
            context.startActivity(
                Intent(context, CreateShortcutActivity::class.java).apply {
                    putExtra(ARG_ACTIVITY_MODEL, activityModel)
                },
            )
        }

        fun start(context: Context, historyModel: HistoryModel) {
            context.startActivity(
                Intent(context, CreateShortcutActivity::class.java).apply {
                    putExtra(ARG_HISTORY_MODEL, historyModel)
                },
            )
        }
    }
}
