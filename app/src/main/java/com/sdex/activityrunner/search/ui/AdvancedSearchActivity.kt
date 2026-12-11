package com.sdex.activityrunner.search.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import coil.ImageLoader
import com.sdex.activityrunner.R
import com.sdex.activityrunner.commons.AppComposeTheme
import com.sdex.activityrunner.intent.IntentBuilderActivity
import com.sdex.activityrunner.preferences.AppPreferences
import com.sdex.activityrunner.shortcut.CreateShortcutActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Searches through the activities of all applications at once.
 *
 * It's an [AppCompatActivity] to follow the theme from the settings. `BaseActivity` doesn't fit, it
 * handles the window insets of view based screens.
 */
@AndroidEntryPoint
class AdvancedSearchActivity : AppCompatActivity() {

    @Inject
    lateinit var appPreferences: AppPreferences

    private val viewModel by viewModels<AdvancedSearchViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // light status bar icons, the toolbar behind them is dark in both themes
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))

        val imageLoader = ImageLoader.Builder(this)
            .components {
                add(PackageIconFetcher.PackageIconKeyer())
                add(
                    PackageIconFetcher.Factory(
                        resources.getDimensionPixelSize(R.dimen.app_icon_size),
                    ),
                )
            }
            .build()

        setContent {
            AppComposeTheme {
                AdvancedSearchScreen(
                    viewModel = viewModel,
                    imageLoader = imageLoader,
                    isCardLayoutEnabled = appPreferences.isCardLayoutEnabled,
                    onBackClick = { onBackPressedDispatcher.onBackPressed() },
                    onCreateShortcutClick = { CreateShortcutActivity.start(this, it) },
                    onLaunchWithParamsClick = { IntentBuilderActivity.start(this, it) },
                )
            }
        }
    }

    companion object {

        fun start(context: Context) {
            context.startActivity(Intent(context, AdvancedSearchActivity::class.java))
        }
    }
}
