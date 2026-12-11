package com.sdex.activityrunner.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PackageInfoProviderImplTest {

    // the same activity is listed twice, as com.airbnb.android does
    private val packageInfo = PackageInfo().apply {
        packageName = PACKAGE_NAME
        applicationInfo = appInfo()
        activities = arrayOf(activityInfo("Main"), activityInfo("DeepLink"), activityInfo("DeepLink"))
    }
    private val provider = PackageInfoProviderImpl(
        mockk<Context> {
            every { packageManager } returns mockk(relaxed = true) {
                every { getPackageInfo(PACKAGE_NAME, any<Int>()) } returns packageInfo
                every {
                    getPackageInfo(
                        PACKAGE_NAME,
                        any<PackageManager.PackageInfoFlags>(),
                    )
                } returns packageInfo
            }
        },
    )

    @Test
    fun `activity listed twice is returned once`() {
        listOf(
            provider.getActivities(PACKAGE_NAME),
            provider.getActivities(packageInfo),
            provider.getAllActivities(PACKAGE_NAME),
        ).forEach { activities ->
            assertThat(activities.map { it.name }).containsExactly("Main", "DeepLink").inOrder()
        }
    }

    @Test
    fun `activity listed by the system is enabled whatever the manifest declares`() {
        val packageInfo = PackageInfo().apply {
            packageName = PACKAGE_NAME
            applicationInfo = appInfo()
            activities = arrayOf(activityInfo("Main"), activityInfo("Enabled", enabled = false))
        }
        val provider = provider(packageManager { packageInfo })

        listOf(provider.getActivities(PACKAGE_NAME), provider.getActivities(packageInfo))
            .forEach { activities ->
                assertThat(activities.map { it.enabled }).containsExactly(true, true)
            }
    }

    @Test
    fun `activities of a disabled app are disabled`() {
        val packageInfo = PackageInfo().apply {
            packageName = PACKAGE_NAME
            applicationInfo = appInfo(enabled = false)
        }
        val provider = provider(
            packageManager(archiveActivities = arrayOf(activityInfo("Main"), activityInfo("Other"))) {
                packageInfo
            },
        )

        listOf(provider.getActivities(PACKAGE_NAME), provider.getActivities(packageInfo))
            .forEach { activities ->
                assertThat(activities.map { it.name }).containsExactly("Main", "Other")
                assertThat(activities.map { it.enabled }).containsExactly(false, false)
            }
    }

    @Test
    fun `activities read from the APK get their state from the system`() {
        val packageManager = packageManager(
            archiveActivities = arrayOf(
                activityInfo("Default"),
                activityInfo("DefaultDisabled", enabled = false),
                activityInfo("Enabled", enabled = false),
                activityInfo("Disabled"),
            ),
        ) { flags ->
            if (flags and PackageManager.GET_ACTIVITIES != 0) throw RuntimeException("too large")
            PackageInfo().apply {
                packageName = PACKAGE_NAME
                applicationInfo = appInfo()
            }
        }
        every { packageManager.getComponentEnabledSetting(any()) } answers {
            when (firstArg<ComponentName>().shortClassName) {
                ".Enabled" -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                ".Disabled" -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                else -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
        }

        val activities = provider(packageManager).getActivities(PACKAGE_NAME)

        assertThat(activities.associate { it.name to it.enabled }).containsExactly(
            "Default", true,
            "DefaultDisabled", false,
            "Enabled", true,
            "Disabled", false,
        )
    }

    private fun provider(packageManager: PackageManager) = PackageInfoProviderImpl(
        mockk<Context> { every { this@mockk.packageManager } returns packageManager },
    )

    /** [packageInfoFor] answers each getPackageInfo call for its flags. */
    private fun packageManager(
        archiveActivities: Array<ActivityInfo>? = null,
        packageInfoFor: (flags: Int) -> PackageInfo,
    ) = mockk<PackageManager>(relaxed = true) {
        every { getPackageInfo(PACKAGE_NAME, any<Int>()) } answers { packageInfoFor(secondArg()) }
        every {
            getPackageInfo(PACKAGE_NAME, any<PackageManager.PackageInfoFlags>())
        } answers { packageInfoFor(secondArg<PackageManager.PackageInfoFlags>().value.toInt()) }
        every {
            getPackageArchiveInfo(any(), any<PackageManager.PackageInfoFlags>())
        } returns PackageInfo().apply { activities = archiveActivities }
    }

    private fun appInfo(enabled: Boolean = true) = ApplicationInfo().apply {
        packageName = PACKAGE_NAME
        publicSourceDir = "/data/app/$PACKAGE_NAME/base.apk"
        this.enabled = enabled
    }

    private fun activityInfo(className: String, enabled: Boolean = true) = ActivityInfo().apply {
        packageName = PACKAGE_NAME
        name = "$PACKAGE_NAME.$className"
        applicationInfo = appInfo()
        nonLocalizedLabel = className
        this.enabled = enabled
    }

    private companion object {

        const val PACKAGE_NAME = "com.test"
    }
}
