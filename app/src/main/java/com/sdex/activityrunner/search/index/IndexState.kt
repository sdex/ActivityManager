package com.sdex.activityrunner.search.index

import androidx.compose.runtime.Immutable

@Immutable
sealed interface IndexState {

    data class NotLoaded(val reason: Reason = Reason.INITIAL) : IndexState

    data class Loading(val processed: Int, val total: Int) : IndexState

    data class Ready(val activitiesCount: Int) : IndexState

    enum class Reason { INITIAL, LOW_MEMORY, FAILED }
}
