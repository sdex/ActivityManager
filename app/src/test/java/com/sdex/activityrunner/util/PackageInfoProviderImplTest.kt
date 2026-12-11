package com.sdex.activityrunner.util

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

    private fun appInfo() = ApplicationInfo().apply {
        packageName = PACKAGE_NAME
        enabled = true
    }

    private fun activityInfo(className: String) = ActivityInfo().apply {
        packageName = PACKAGE_NAME
        name = "$PACKAGE_NAME.$className"
        applicationInfo = appInfo()
        nonLocalizedLabel = className
    }

    private companion object {

        const val PACKAGE_NAME = "com.test"
    }
}
