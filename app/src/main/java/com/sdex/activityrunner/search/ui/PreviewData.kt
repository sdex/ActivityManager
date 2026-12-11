package com.sdex.activityrunner.search.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import com.sdex.activityrunner.app.ActivityModel
import com.sdex.activityrunner.commons.AppComposeTheme
import com.sdex.activityrunner.db.cache.ApplicationModel
import com.sdex.activityrunner.search.index.IndexedActivity

/** Sample data for the previews of the advanced search. */
internal object PreviewData {

    val application = ApplicationModel(
        packageName = "com.example.sample",
        name = "Sample App",
        activitiesCount = 2,
        exportedActivitiesCount = 1,
        system = false,
        enabled = true,
        versionCode = 1,
        versionName = "1.0",
        updateTime = 0,
        installTime = 0,
    )

    val longNamedApplication = application.copy(
        packageName = "com.example.application.with.a.very.long.package.name",
        name = "Application with a name that doesn't fit into a single line",
        system = true,
    )

    val activity = ActivityModel(
        name = "MainActivity",
        packageName = application.packageName,
        className = "${application.packageName}.MainActivity",
        label = "Main screen",
        exported = true,
        enabled = true,
        permission = null,
    )

    val restrictedActivity = activity.copy(
        name = "DebugActivity",
        className = "${application.packageName}.debug.DebugActivity",
        label = null,
        exported = false,
        enabled = false,
        permission = "com.example.permission.DEBUG",
    )

    val results = listOf(
        IndexedActivity(activity, application),
        IndexedActivity(restrictedActivity, application),
        IndexedActivity(
            activity.copy(
                packageName = longNamedApplication.packageName,
                className = "${longNamedApplication.packageName}.MainActivity",
            ),
            longNamedApplication,
        ),
    )
}

/** The app theme with its background, for previews of the parts of a screen. */
@Composable
internal fun PreviewSurface(content: @Composable () -> Unit) {
    AppComposeTheme {
        Surface(color = MaterialTheme.colorScheme.background, content = content)
    }
}
