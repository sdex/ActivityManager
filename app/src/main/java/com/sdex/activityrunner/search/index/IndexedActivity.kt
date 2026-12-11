package com.sdex.activityrunner.search.index

import com.sdex.activityrunner.app.ActivityModel
import com.sdex.activityrunner.db.cache.ApplicationModel

data class IndexedActivity(
    val activity: ActivityModel,
    val application: ApplicationModel,
)
