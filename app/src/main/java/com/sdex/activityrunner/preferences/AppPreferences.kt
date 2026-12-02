package com.sdex.activityrunner.preferences

import androidx.appcompat.app.AppCompatDelegate
import com.sdex.activityrunner.app.launcher.AssistantBackup
import kotlinx.coroutines.flow.Flow

interface AppPreferences {
    val preferences: Flow<PreferencesState>
    val displayConfig: Flow<DisplayConfig>
    var isNotExportedDialogShown: Boolean
    val appOpenCounter: Int
    /** How many activities and intents the app has launched, shortcuts included. */
    val launchCounter: Int
    /** How many times the donation prompt was answered; see DonatePrompt. */
    var donatePromptAnswerCount: Int
    /** When the donation prompt was last answered, in epoch millis; 0 if never. */
    var donatePromptAnsweredAt: Long
    /** Set by the user in the settings; the app can't verify a donation. */
    var hasDonated: Boolean
    var isShowSystemApps: Boolean
    var isShowSystemAppIndicator: Boolean
    var isShowDisabledApps: Boolean
    var isShowDisabledAppIndicator: Boolean
    var isHighlightDisabledActivities: Boolean
    var showNotExported: Boolean
    var showLineNumbers: Boolean
    var isShowLaunchToast: Boolean
    var isInterceptIntents: Boolean
    var isCardLayoutEnabled: Boolean
    @get:AppCompatDelegate.NightMode
    @setparam:AppCompatDelegate.NightMode
    var theme: Int
    var sortBy: String
    var sortOrder: String
    var suExecutable: String
    var lastSequenceNumber: Int
    var lastBootCount: Int
    /** Persisted secure-assistant snapshot for the restore flow; set to null to clear it. */
    var assistantBackup: AssistantBackup?
    fun onAppOpened()
    fun onActivityLaunched()
}
