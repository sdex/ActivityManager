package com.sdex.activityrunner.search.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sdex.activityrunner.app.ActivityLauncher
import com.sdex.activityrunner.app.ActivityModel
import com.sdex.activityrunner.search.filter.SearchFilter
import com.sdex.activityrunner.search.index.ActivitiesCache
import com.sdex.activityrunner.search.index.IndexState
import com.sdex.activityrunner.search.index.IndexedActivity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdvancedSearchViewModel @Inject constructor(
    private val activitiesCache: ActivitiesCache,
    private val activityLauncher: ActivityLauncher,
) : ViewModel() {

    val indexState: StateFlow<IndexState> = activitiesCache.state

    // a snapshot state rather than a flow: it backs text fields, which need synchronous updates
    var filter by mutableStateOf(SearchFilter())
        private set

    private val _results = MutableStateFlow<List<IndexedActivity>?>(null)

    /** `null` until the first search. */
    val results: StateFlow<List<IndexedActivity>?> = _results.asStateFlow()

    private var searchJob: Job? = null

    init {
        activitiesCache.acquire()
        viewModelScope.launch {
            activitiesCache.state.collect { state ->
                if (state !is IndexState.Ready) {
                    // the index is being rebuilt, the results are outdated
                    searchJob?.cancel()
                    _results.value = null
                }
            }
        }
    }

    override fun onCleared() {
        activitiesCache.release()
    }

    fun loadIndex() {
        activitiesCache.load()
    }

    fun updateFilter(filter: SearchFilter) {
        this.filter = filter
    }

    fun search() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _results.value = activitiesCache.search(filter.toPredicate())
        }
    }

    fun launchActivity(model: ActivityModel) {
        activityLauncher.launch(model)
    }

    fun launchActivityWithRoot(model: ActivityModel) {
        activityLauncher.launchWithRoot(model)
    }
}
