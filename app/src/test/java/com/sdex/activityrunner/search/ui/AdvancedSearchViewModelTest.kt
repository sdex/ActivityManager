package com.sdex.activityrunner.search.ui

import android.content.ComponentCallbacks2
import androidx.lifecycle.ViewModelStore
import com.google.common.truth.Truth.assertThat
import com.sdex.activityrunner.app.ActivityLauncher
import com.sdex.activityrunner.db.cache.CacheRepository
import com.sdex.activityrunner.search.activity
import com.sdex.activityrunner.search.application
import com.sdex.activityrunner.search.filter.SearchFilter
import com.sdex.activityrunner.search.index.ActivitiesCache
import com.sdex.activityrunner.search.index.IndexState
import com.sdex.activityrunner.util.PackageInfoProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@Suppress("DEPRECATION")
@OptIn(ExperimentalCoroutinesApi::class)
class AdvancedSearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val packageInfoProvider = mockk<PackageInfoProvider> {
        every { getInstalledPackages() } returns listOf("com.a", "com.b")
        every { getAllActivities("com.a") } returns listOf(activity("Main", "com.a"))
        every { getAllActivities("com.b") } returns
            listOf(activity("Main", "com.b"), activity("Settings", "com.b"))
    }
    private val cacheRepository = mockk<CacheRepository> {
        coEvery { getApplications(null as Set<String>?) } returns
            listOf(application("com.a", "Alpha"), application("com.b", "Beta"))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `searches only when asked`() = runTest(dispatcher) {
        val viewModel = viewModel(loadedIndex())
        runCurrent()

        viewModel.updateFilter(SearchFilter(query = "alpha"))
        runCurrent()
        assertThat(viewModel.results.value).isNull()

        viewModel.search()
        advanceUntilIdle()
        assertThat(viewModel.results.value!!.map { it.activity.packageName })
            .containsExactly("com.a")
    }

    @Test
    fun `index and results are kept while the screen is open`() = runTest(dispatcher) {
        val index = loadedIndex()
        val viewModel = viewModel(index)
        val viewModelStore = ViewModelStore().apply { put("key", viewModel) }
        viewModel.search()
        advanceUntilIdle()

        index.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        index.onLowMemory()
        runCurrent()
        assertThat(index.state.value).isEqualTo(IndexState.Ready(3))
        assertThat(viewModel.results.value).hasSize(3)

        viewModelStore.clear()
        index.onLowMemory()
        assertThat(index.state.value)
            .isEqualTo(IndexState.NotLoaded(IndexState.Reason.LOW_MEMORY))
    }

    @Test
    fun `forgets the results when the index is rebuilt`() = runTest(dispatcher) {
        val viewModel = viewModel(loadedIndex())
        viewModel.search()
        advanceUntilIdle()
        assertThat(viewModel.results.value).hasSize(3)

        viewModel.loadIndex()
        runCurrent()

        assertThat(viewModel.results.value).isNull()
    }

    private fun viewModel(index: ActivitiesCache) =
        AdvancedSearchViewModel(index, mockk<ActivityLauncher>())

    private fun TestScope.loadedIndex(): ActivitiesCache {
        val index = ActivitiesCache(
            packageInfoProvider = packageInfoProvider,
            cacheRepository = cacheRepository,
            appScope = this,
            ioDispatcher = dispatcher,
        )
        index.load()
        advanceUntilIdle()
        return index
    }
}
