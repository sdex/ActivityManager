package com.sdex.activityrunner.search

import com.sdex.activityrunner.app.ActivityModel
import com.sdex.activityrunner.db.cache.ApplicationModel

internal fun application(
    packageName: String = "com.test",
    name: String? = "Test App",
    system: Boolean = false,
) = ApplicationModel(
    packageName = packageName,
    name = name,
    activitiesCount = 1,
    exportedActivitiesCount = 1,
    system = system,
    enabled = true,
    versionCode = 1,
    versionName = "1.0",
    updateTime = 0,
    installTime = 0,
)

internal fun activity(
    name: String = "MainActivity",
    packageName: String = "com.test",
    label: String? = null,
    exported: Boolean = true,
    enabled: Boolean = true,
    permission: String? = null,
) = ActivityModel(
    name = name,
    packageName = packageName,
    className = "$packageName.$name",
    label = label,
    exported = exported,
    enabled = enabled,
    permission = permission,
)
