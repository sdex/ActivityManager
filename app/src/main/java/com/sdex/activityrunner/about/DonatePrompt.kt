package com.sdex.activityrunner.about

import com.sdex.activityrunner.preferences.AppPreferences
import javax.inject.Inject

/**
 * Decides when the main screen asks for a donation.
 *
 * The prompt waits until the app has proved useful ([MIN_LAUNCHES] launches, shortcuts included),
 * comes back [SNOOZE_MILLIS] after a "Not now", and stops for good after [MAX_PROMPTS] answers or
 * once the user opens the donation page. It also stays away while "I already donated" is on in the
 * settings.
 */
class DonatePrompt @Inject constructor(
    private val appPreferences: AppPreferences,
) {

    fun shouldShow(now: Long = System.currentTimeMillis()): Boolean {
        if (appPreferences.hasDonated) return false
        if (appPreferences.donatePromptAnswerCount >= MAX_PROMPTS) return false
        if (appPreferences.launchCounter < MIN_LAUNCHES) return false
        val answeredAt = appPreferences.donatePromptAnsweredAt
        return answeredAt == 0L || now - answeredAt >= SNOOZE_MILLIS
    }

    fun onLater(now: Long = System.currentTimeMillis()) {
        appPreferences.donatePromptAnswerCount += 1
        appPreferences.donatePromptAnsweredAt = now
    }

    fun onDonate() {
        appPreferences.donatePromptAnswerCount = MAX_PROMPTS
    }

    companion object {

        const val MIN_LAUNCHES = 10
        const val MAX_PROMPTS = 3
        const val SNOOZE_MILLIS = 60L * 24 * 60 * 60 * 1000
    }
}
