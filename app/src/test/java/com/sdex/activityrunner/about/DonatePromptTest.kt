package com.sdex.activityrunner.about

import com.google.common.truth.Truth.assertThat
import com.sdex.activityrunner.about.DonatePrompt.Companion.MAX_PROMPTS
import com.sdex.activityrunner.about.DonatePrompt.Companion.MIN_LAUNCHES
import com.sdex.activityrunner.about.DonatePrompt.Companion.SNOOZE_MILLIS
import com.sdex.activityrunner.preferences.FakeAppPreferences
import org.junit.Test

class DonatePromptTest {

    private val appPreferences = FakeAppPreferences()
    private val prompt = DonatePrompt(appPreferences)

    @Test
    fun `stays hidden until the app has launched enough activities`() {
        appPreferences.launchCounter = MIN_LAUNCHES - 1

        assertThat(prompt.shouldShow(NOW)).isFalse()
    }

    @Test
    fun `shows once the app has launched enough activities`() {
        appPreferences.launchCounter = MIN_LAUNCHES

        assertThat(prompt.shouldShow(NOW)).isTrue()
    }

    @Test
    fun `not now hides the prompt for the snooze period`() {
        appPreferences.launchCounter = MIN_LAUNCHES

        prompt.onLater(NOW)

        assertThat(prompt.shouldShow(NOW)).isFalse()
        assertThat(prompt.shouldShow(NOW + SNOOZE_MILLIS - 1)).isFalse()
        assertThat(prompt.shouldShow(NOW + SNOOZE_MILLIS)).isTrue()
    }

    @Test
    fun `stays hidden when the clock moves back past the last answer`() {
        appPreferences.launchCounter = MIN_LAUNCHES

        prompt.onLater(NOW)

        assertThat(prompt.shouldShow(NOW - SNOOZE_MILLIS)).isFalse()
    }

    @Test
    fun `stops for good after the last not now`() {
        appPreferences.launchCounter = MIN_LAUNCHES

        var now = NOW
        repeat(MAX_PROMPTS) {
            assertThat(prompt.shouldShow(now)).isTrue()
            prompt.onLater(now)
            now += SNOOZE_MILLIS
        }

        assertThat(prompt.shouldShow(now)).isFalse()
        assertThat(prompt.shouldShow(now + 10 * SNOOZE_MILLIS)).isFalse()
    }

    @Test
    fun `stops for good once the donation page is opened`() {
        appPreferences.launchCounter = MIN_LAUNCHES

        prompt.onDonate()

        assertThat(prompt.shouldShow(NOW)).isFalse()
        assertThat(prompt.shouldShow(NOW + 10 * SNOOZE_MILLIS)).isFalse()
    }

    @Test
    fun `stays hidden while the user says they already donated`() {
        appPreferences.launchCounter = MIN_LAUNCHES

        appPreferences.hasDonated = true
        assertThat(prompt.shouldShow(NOW)).isFalse()

        appPreferences.hasDonated = false
        assertThat(prompt.shouldShow(NOW)).isTrue()
    }

    private companion object {

        const val NOW = 1_800_000_000_000L
    }
}
