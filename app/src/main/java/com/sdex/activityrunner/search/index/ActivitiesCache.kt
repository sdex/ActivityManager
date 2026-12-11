package com.sdex.activityrunner.search.index

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import com.sdex.activityrunner.db.cache.ApplicationModel
import com.sdex.activityrunner.db.cache.CacheRepository
import com.sdex.activityrunner.util.PackageInfoProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.measureTimedValue

/**
 * Activities of all installed applications, kept in memory for the advanced search.
 */
class ActivitiesCache(
    private val packageInfoProvider: PackageInfoProvider,
    private val cacheRepository: CacheRepository,
    private val appScope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
) : ComponentCallbacks2 {

    private val _state = MutableStateFlow<IndexState>(IndexState.NotLoaded())
    val state: StateFlow<IndexState> = _state.asStateFlow()

    @Volatile
    private var entries: List<IndexedActivity>? = null
    private var loadJob: Job? = null
    private val users = AtomicInteger()

    /** Keeps the index in memory until [release] is called. */
    fun acquire() {
        users.incrementAndGet()
    }

    fun release() {
        users.decrementAndGet()
    }

    /** Builds the index, or rebuilds it. Goes on even if the screen that asked for it is closed. */
    fun load() {
        if (loadJob?.isActive == true) return
        _state.value = IndexState.Loading(processed = 0, total = 0)
        loadJob = appScope.launch(ioDispatcher) {
            try {
                val (loaded, duration) = measureTimedValue { loadEntries() }
                Timber.d("Indexed ${loaded.size} activities in $duration")
                entries = loaded
                _state.value = IndexState.Ready(loaded.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to index activities")
                entries = null
                _state.value = IndexState.NotLoaded(IndexState.Reason.FAILED)
            }
        }
    }

    /** Returns `null` if there is no index, [state] tells why. */
    suspend fun search(predicate: (IndexedActivity) -> Boolean): List<IndexedActivity>? {
        val items = entries ?: return null
        return withContext(ioDispatcher) {
            val (found, duration) = measureTimedValue { items.filter(predicate) }
            Timber.d("Filtered ${items.size} activities in $duration, found ${found.size}")
            found
        }
    }

    private fun drop(signal: String) {
        val isInUse = users.get() > 0
        Timber.d("Low memory signal: $signal, the index is in use: $isInUse")
        if (isInUse) return
        entries = null
        _state.update {
            if (it is IndexState.Ready) {
                IndexState.NotLoaded(IndexState.Reason.LOW_MEMORY)
            } else {
                it
            }
        }
    }

    private suspend fun loadEntries(): List<IndexedActivity> = coroutineScope {
        val packages = packageInfoProvider.getInstalledPackages().distinct()
        val applications = cacheRepository.getApplications(null).associateBy { it.packageName }
        _state.value = IndexState.Loading(processed = 0, total = packages.size)
        val semaphore = Semaphore(PARALLELISM)
        packages
            .map { packageName ->
                async {
                    semaphore.withPermit {
                        loadPackage(packageName, applications[packageName])
                    }.also {
                        _state.update {
                            if (it is IndexState.Loading) it.copy(processed = it.processed + 1) else it
                        }
                    }
                }
            }
            .awaitAll()
            .flatten()
            .sortedWith(ORDER)
    }

    /** A package that can't be read is skipped, it must not fail the whole index. */
    private fun loadPackage(
        packageName: String,
        cachedApplication: ApplicationModel?,
    ): List<IndexedActivity> = try {
        val activities = packageInfoProvider.getAllActivities(packageName)
        val application = if (activities.isEmpty()) {
            null
        } else {
            cachedApplication ?: packageInfoProvider.getApplication(packageName)
        }
        if (application == null) {
            emptyList()
        } else {
            activities.map { IndexedActivity(it, application) }
        }
    } catch (e: Exception) {
        Timber.e(e, "Failed to index: $packageName")
        emptyList()
    }

    // The lower levels are too common to make the user build the index again: RUNNING_* arrive while
    // the app is being used, UI_HIDDEN and BACKGROUND just mean that the user has left it.
    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE) {
            drop("trim level $level")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        drop("onLowMemory")
    }

    override fun onConfigurationChanged(newConfig: Configuration) = Unit

    private companion object {

        const val PARALLELISM = 4

        val ORDER = compareBy<IndexedActivity, String>(String.CASE_INSENSITIVE_ORDER) {
            it.application.name ?: it.application.packageName
        }
            .thenBy { it.application.packageName }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.activity.name }
    }
}
