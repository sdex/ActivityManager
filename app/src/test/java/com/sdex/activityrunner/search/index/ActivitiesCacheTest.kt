package com.sdex.activityrunner.search.index

import android.content.ComponentCallbacks2
import com.google.common.truth.Truth.assertThat
import com.sdex.activityrunner.app.ActivityModel
import com.sdex.activityrunner.db.cache.CacheRepository
import com.sdex.activityrunner.search.activity
import com.sdex.activityrunner.search.application
import com.sdex.activityrunner.util.PackageInfoProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@Suppress("DEPRECATION")
@OptIn(ExperimentalCoroutinesApi::class)
class ActivitiesCacheTest {

    private val dispatcher = StandardTestDispatcher()
    private val packageInfoProvider = mockk<PackageInfoProvider>()
    private val cacheRepository = mockk<CacheRepository> {
        coEvery { getApplications(null as Set<String>?) } returns
            listOf(application("com.b", "beta"), application("com.a", "Alpha"))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        givenPackages(
            "com.b" to listOf(activity("Z", "com.b"), activity("a", "com.b")),
            "com.a" to listOf(activity("Main", "com.a")),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `nothing is loaded until asked`() = runTest(dispatcher) {
        val index = index()
        advanceUntilIdle()

        assertThat(index.state.value).isEqualTo(IndexState.NotLoaded())
        assertThat(index.search { true }).isNull()
        assertThat(index.state.value).isEqualTo(IndexState.NotLoaded())
    }

    @Test
    fun `activities are sorted by application and name`() = runTest(dispatcher) {
        val index = index()

        index.load()
        assertThat(index.state.value).isInstanceOf(IndexState.Loading::class.java)
        advanceUntilIdle()

        assertThat(index.state.value).isEqualTo(IndexState.Ready(3))
        val found = index.search { true }!!
        assertThat(found.map { it.application.name to it.activity.name })
            .containsExactly("Alpha" to "Main", "beta" to "a", "beta" to "Z")
            .inOrder()
    }

    @Test
    fun `application missing in the cache is read from the system`() = runTest(dispatcher) {
        givenPackages("com.new" to listOf(activity("Main", "com.new")))
        every { packageInfoProvider.getApplication("com.new") } returns
            application("com.new", "New")
        val index = index()

        index.load()
        advanceUntilIdle()

        assertThat(index.search { true }!!.single().application.name).isEqualTo("New")
    }

    @Test
    fun `broken package is skipped`() = runTest(dispatcher) {
        every { packageInfoProvider.getAllActivities("com.b") } throws RuntimeException()
        val index = index()

        index.load()
        advanceUntilIdle()

        assertThat(index.state.value).isEqualTo(IndexState.Ready(1))
    }

    @Test
    fun `failure is reported and can be retried`() = runTest(dispatcher) {
        every { packageInfoProvider.getInstalledPackages() } throws
            RuntimeException() andThen listOf("com.a")
        val index = index()

        index.load()
        advanceUntilIdle()
        assertThat(index.state.value)
            .isEqualTo(IndexState.NotLoaded(IndexState.Reason.FAILED))

        index.load()
        advanceUntilIdle()
        assertThat(index.state.value).isEqualTo(IndexState.Ready(1))
    }

    @Test
    fun `second load is ignored while the first is running`() = runTest(dispatcher) {
        val index = index()

        index.load()
        index.load()
        advanceUntilIdle()

        verify(exactly = 1) { packageInfoProvider.getInstalledPackages() }
    }

    @Test
    fun `common memory signals keep the index`() = runTest(dispatcher) {
        val index = loadedIndex()

        index.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
        index.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL)
        index.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        index.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND)

        assertThat(index.search { true }).hasSize(3)
    }

    @Test
    fun `memory pressure drops the index`() = runTest(dispatcher) {
        val signals = listOf<(ActivitiesCache) -> Unit>(
            { it.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_MODERATE) },
            { it.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE) },
            { it.onLowMemory() },
        )
        signals.forEach { signal ->
            val index = loadedIndex()

            signal(index)

            assertThat(index.state.value)
                .isEqualTo(IndexState.NotLoaded(IndexState.Reason.LOW_MEMORY))
            assertThat(index.search { true }).isNull()
        }
    }

    @Test
    fun `index in use survives memory pressure until released`() = runTest(dispatcher) {
        val index = loadedIndex()
        index.acquire()
        index.acquire()

        index.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        index.onLowMemory()
        index.release()
        index.onLowMemory()
        assertThat(index.state.value).isEqualTo(IndexState.Ready(3))

        index.release()
        index.onLowMemory()
        assertThat(index.state.value)
            .isEqualTo(IndexState.NotLoaded(IndexState.Reason.LOW_MEMORY))
    }

    private fun TestScope.loadedIndex(): ActivitiesCache {
        val index = index()
        index.load()
        advanceUntilIdle()
        return index
    }

    private fun TestScope.index() = ActivitiesCache(
        packageInfoProvider = packageInfoProvider,
        cacheRepository = cacheRepository,
        appScope = this,
        ioDispatcher = dispatcher,
    )

    private fun givenPackages(vararg packages: Pair<String, List<ActivityModel>>) {
        every { packageInfoProvider.getInstalledPackages() } returns packages.map { it.first }
        packages.forEach { (packageName, activities) ->
            every { packageInfoProvider.getAllActivities(packageName) } returns activities
        }
    }
}
