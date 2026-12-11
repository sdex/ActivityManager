package com.sdex.activityrunner.search.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import coil.imageLoader
import com.sdex.activityrunner.R
import com.sdex.activityrunner.app.ActivityModel
import com.sdex.activityrunner.commons.AppComposeTheme
import com.sdex.activityrunner.commons.fastscroll.FastScrollbar
import com.sdex.activityrunner.search.filter.SearchFilter
import com.sdex.activityrunner.search.index.IndexState
import com.sdex.activityrunner.search.index.IndexedActivity

@Composable
fun AdvancedSearchScreen(
    viewModel: AdvancedSearchViewModel,
    imageLoader: ImageLoader,
    isCardLayoutEnabled: Boolean,
    onBackClick: () -> Unit,
    onCreateShortcutClick: (ActivityModel) -> Unit,
    onLaunchWithParamsClick: (ActivityModel) -> Unit,
) {
    val indexState by viewModel.indexState.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    var selectedActivity by remember { mutableStateOf<ActivityModel?>(null) }

    AdvancedSearchContent(
        indexState = indexState,
        filter = viewModel.filter,
        results = results,
        imageLoader = imageLoader,
        isCardLayoutEnabled = isCardLayoutEnabled,
        onBackClick = onBackClick,
        onLoadIndexClick = viewModel::loadIndex,
        onFilterChange = viewModel::updateFilter,
        onSearchClick = viewModel::search,
        onItemClick = viewModel::launchActivity,
        onItemMenuClick = { selectedActivity = it },
    )

    selectedActivity?.let { activity ->
        ActivityOptionsSheet(
            activity = activity,
            onCreateShortcutClick = { onCreateShortcutClick(activity) },
            onLaunchWithParamsClick = { onLaunchWithParamsClick(activity) },
            onLaunchWithRootClick = { viewModel.launchActivityWithRoot(activity) },
            onDismiss = { selectedActivity = null },
        )
    }
}

@Composable
private fun AdvancedSearchContent(
    indexState: IndexState,
    filter: SearchFilter,
    results: List<IndexedActivity>?,
    imageLoader: ImageLoader,
    isCardLayoutEnabled: Boolean,
    onBackClick: () -> Unit,
    onLoadIndexClick: () -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onSearchClick: () -> Unit,
    onItemClick: (ActivityModel) -> Unit,
    onItemMenuClick: (ActivityModel) -> Unit,
) {
    Scaffold(
        topBar = {
            SearchTopBar(
                indexState = indexState,
                onBackClick = onBackClick,
                onReloadClick = onLoadIndexClick,
            )
        },
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.ime),
    ) { contentPadding ->
        when (indexState) {
            is IndexState.NotLoaded -> IndexPrompt(
                reason = indexState.reason,
                onLoadClick = onLoadIndexClick,
                modifier = Modifier.padding(contentPadding),
            )

            is IndexState.Loading -> IndexProgress(
                state = indexState,
                modifier = Modifier.padding(contentPadding),
            )

            is IndexState.Ready -> SearchAndResults(
                filter = filter,
                results = results,
                imageLoader = imageLoader,
                isCardLayoutEnabled = isCardLayoutEnabled,
                contentPadding = contentPadding,
                onFilterChange = onFilterChange,
                onSearchClick = onSearchClick,
                onItemClick = onItemClick,
                onItemMenuClick = onItemMenuClick,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(
    indexState: IndexState,
    onBackClick: () -> Unit,
    onReloadClick: () -> Unit,
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = stringResource(R.string.advanced_search_title),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (indexState is IndexState.Ready) {
                    Text(
                        text = activitiesCountText(indexState.activitiesCount),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.advanced_search_back),
                )
            }
        },
        actions = {
            if (indexState is IndexState.Ready) {
                IconButton(onClick = onReloadClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.advanced_search_reindex),
                    )
                }
            }
        },
        // the same as ToolbarStyle: white on the primary color in both themes
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White,
        ),
    )
}

@Composable
private fun IndexPrompt(
    reason: IndexState.Reason,
    onLoadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = when (reason) {
        IndexState.Reason.INITIAL -> R.string.advanced_search_index_message
        IndexState.Reason.LOW_MEMORY -> R.string.advanced_search_index_low_memory
        IndexState.Reason.FAILED -> R.string.advanced_search_index_failed
    }
    CenteredColumn(modifier) {
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onLoadClick) {
            Text(text = stringResource(R.string.advanced_search_index_action))
        }
    }
}

@Composable
private fun IndexProgress(
    state: IndexState.Loading,
    modifier: Modifier = Modifier,
) {
    CenteredColumn(modifier) {
        Text(
            text = stringResource(R.string.advanced_search_indexing),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (state.total > 0) {
            LinearProgressIndicator(
                progress = { state.processed.toFloat() / state.total },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(
                    R.string.advanced_search_indexing_progress,
                    state.processed,
                    state.total,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun CenteredColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SearchAndResults(
    filter: SearchFilter,
    results: List<IndexedActivity>?,
    imageLoader: ImageLoader,
    isCardLayoutEnabled: Boolean,
    contentPadding: PaddingValues,
    onFilterChange: (SearchFilter) -> Unit,
    onSearchClick: () -> Unit,
    onItemClick: (ActivityModel) -> Unit,
    onItemMenuClick: (ActivityModel) -> Unit,
) {
    var areFiltersExpanded by rememberSaveable { mutableStateOf(true) }
    val listState = rememberLazyListState()
    // not saved, so that the position survives a rotation
    var shownResults by remember { mutableStateOf(results) }
    LaunchedEffect(results) {
        if (results !== shownResults) {
            shownResults = results
            listState.scrollToItem(0)
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = contentPadding,
        ) {
            item(key = "form", contentType = "form") {
                SearchForm(
                    filter = filter,
                    areFiltersExpanded = areFiltersExpanded,
                    onFiltersExpandedChange = { areFiltersExpanded = it },
                    onFilterChange = onFilterChange,
                    onSearchClick = {
                        // make room for the results
                        areFiltersExpanded = false
                        onSearchClick()
                    },
                )
            }
            if (results != null) {
                item(key = "count", contentType = "count") {
                    Text(
                        text = if (results.isEmpty()) {
                            stringResource(R.string.advanced_search_no_results)
                        } else {
                            activitiesCountText(results.size)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(
                    items = results,
                    key = { "${it.activity.packageName}/${it.activity.className}" },
                    contentType = { "activity" },
                ) { item ->
                    ActivityItem(
                        item = item,
                        imageLoader = imageLoader,
                        isCard = isCardLayoutEnabled,
                        onClick = { onItemClick(item.activity) },
                        onMenuClick = { onItemMenuClick(item.activity) },
                    )
                }
            }
        }
        FastScrollbar(
            state = listState,
            modifier = Modifier
                .matchParentSize()
                .padding(contentPadding),
            sectionName = { index ->
                results?.getOrNull(index - RESULTS_FIRST_INDEX)?.let(::sectionName).orEmpty()
            },
        )
    }
}

/** The lazy list index of the first result, after the form and the count. */
private const val RESULTS_FIRST_INDEX = 2

/** The first letter of the application name, which the results are sorted by. */
private fun sectionName(item: IndexedActivity): String {
    val name = item.application.name ?: item.application.packageName
    return name.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
}

@Composable
private fun activitiesCountText(count: Int): String =
    pluralStringResource(R.plurals.activities_count, count, count)

@PreviewLightDark
@Composable
private fun NotLoadedPreview() {
    ContentPreview(IndexState.NotLoaded(), results = null)
}

@PreviewLightDark
@Composable
private fun LoadingPreview() {
    ContentPreview(IndexState.Loading(processed = 120, total = 430), results = null)
}

@PreviewLightDark
@Composable
private fun ResultsPreview() {
    ContentPreview(IndexState.Ready(12_345), results = PreviewData.results)
}

@Composable
private fun ContentPreview(indexState: IndexState, results: List<IndexedActivity>?) {
    AppComposeTheme {
        AdvancedSearchContent(
            indexState = indexState,
            filter = SearchFilter(query = "activity", hasPermission = true),
            results = results,
            imageLoader = LocalContext.current.imageLoader,
            isCardLayoutEnabled = false,
            onBackClick = {},
            onLoadIndexClick = {},
            onFilterChange = {},
            onSearchClick = {},
            onItemClick = {},
            onItemMenuClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SearchTopBarPreview() {
    PreviewSurface {
        SearchTopBar(
            indexState = IndexState.Ready(12_345),
            onBackClick = {},
            onReloadClick = {},
        )
    }
}

private class ReasonProvider : PreviewParameterProvider<IndexState.Reason> {
    override val values = IndexState.Reason.entries.asSequence()
}

@PreviewLightDark
@Composable
private fun IndexPromptPreview(
    @PreviewParameter(ReasonProvider::class) reason: IndexState.Reason,
) {
    PreviewSurface {
        IndexPrompt(reason = reason, onLoadClick = {})
    }
}

@PreviewLightDark
@Composable
private fun IndexProgressPreview() {
    PreviewSurface {
        IndexProgress(state = IndexState.Loading(processed = 0, total = 0))
    }
}

@PreviewLightDark
@Composable
private fun CenteredColumnPreview() {
    PreviewSurface {
        CenteredColumn {
            Text(text = "First")
            Text(text = "Second")
        }
    }
}

@PreviewLightDark
@Composable
private fun SearchAndResultsPreview() {
    PreviewSurface {
        SearchAndResults(
            filter = SearchFilter(query = "missing"),
            results = emptyList(),
            imageLoader = LocalContext.current.imageLoader,
            isCardLayoutEnabled = false,
            contentPadding = PaddingValues(),
            onFilterChange = {},
            onSearchClick = {},
            onItemClick = {},
            onItemMenuClick = {},
        )
    }
}
