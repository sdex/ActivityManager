package com.sdex.activityrunner.search.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.sdex.activityrunner.R
import com.sdex.activityrunner.search.filter.SearchField
import com.sdex.activityrunner.search.filter.SearchFilter

@Composable
internal fun SearchForm(
    filter: SearchFilter,
    areFiltersExpanded: Boolean,
    onFiltersExpandedChange: (Boolean) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val search = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onSearchClick()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = dimensionResource(R.dimen.dialog_preferences_padding_horizontal),
                vertical = 8.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchTextField(
            value = filter.query,
            onValueChange = { onFilterChange(filter.copy(query = it)) },
            hint = R.string.advanced_search_query_hint,
            onSearch = search,
        )

        ElevatedCard(
            shape = RoundedCornerShape(dimensionResource(R.dimen.default_card_corner_radius)),
        ) {
            FiltersHeader(
                activeCount = filter.activeCount,
                isExpanded = areFiltersExpanded,
                onClick = { onFiltersExpandedChange(!areFiltersExpanded) },
            )
            if (areFiltersExpanded) {
                Filters(
                    filter = filter,
                    onFilterChange = onFilterChange,
                    onSearch = search,
                )
            }
        }

        Button(
            onClick = search,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.action_search))
        }
    }
}

@Composable
private fun FiltersHeader(
    activeCount: Int,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (activeCount == 0) {
                stringResource(R.string.filter)
            } else {
                stringResource(
                    R.string.analyzer_section_count,
                    stringResource(R.string.filter),
                    activeCount,
                )
            },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Icon(
            painter = painterResource(R.drawable.ic_expand_more),
            contentDescription = null,
            modifier = Modifier.rotate(if (isExpanded) 180f else 0f),
        )
    }
}

@Composable
private fun Filters(
    filter: SearchFilter,
    onFilterChange: (SearchFilter) -> Unit,
    onSearch: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.advanced_search_fields),
            style = MaterialTheme.typography.bodyLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SearchField.entries.forEach { field ->
                Chip(
                    text = stringResource(field.title),
                    isSelected = field in filter.fields,
                    onClick = {
                        val fields = if (field in filter.fields) {
                            filter.fields - field
                        } else {
                            filter.fields + field
                        }
                        onFilterChange(filter.copy(fields = fields))
                    },
                )
            }
        }

        ToggleRow(
            title = R.string.advanced_search_exported,
            value = filter.exported,
            onValueChange = { onFilterChange(filter.copy(exported = it)) },
        )
        ToggleRow(
            title = R.string.advanced_search_enabled,
            value = filter.enabled,
            onValueChange = { onFilterChange(filter.copy(enabled = it)) },
        )
        ToggleRow(
            title = R.string.advanced_search_system_app,
            value = filter.systemApp,
            onValueChange = { onFilterChange(filter.copy(systemApp = it)) },
        )
        ToggleRow(
            title = R.string.advanced_search_has_permission,
            value = filter.hasPermission,
            onValueChange = { onFilterChange(filter.copy(hasPermission = it)) },
        )
        if (filter.hasPermission == true) {
            SearchTextField(
                value = filter.permission,
                onValueChange = { onFilterChange(filter.copy(permission = it)) },
                hint = R.string.advanced_search_permission_hint,
                onSearch = onSearch,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }
}

/** "Yes" and "No" chips; neither is selected if [value] is `null`. */
@Composable
private fun ToggleRow(
    @StringRes title: Int,
    value: Boolean?,
    onValueChange: (Boolean?) -> Unit,
) {
    val titleText = stringResource(title)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = titleText,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        listOf(true to R.string.yes, false to R.string.no).forEach { (option, label) ->
            val text = stringResource(label)
            Chip(
                text = text,
                isSelected = value == option,
                onClick = { onValueChange(if (value == option) null else option) },
                modifier = Modifier.semantics { contentDescription = "$titleText: $text" },
            )
        }
    }
}

@Composable
private fun Chip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(text = text) },
        modifier = modifier,
        leadingIcon = if (isSelected) {
            {
                Icon(
                    painter = painterResource(R.drawable.ic_done),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
    )
}

@Composable
private fun SearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes hint: Int,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(text = stringResource(hint)) },
        trailingIcon = if (value.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.advanced_search_clear),
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
    )
}

@get:StringRes
private val SearchField.title: Int
    get() = when (this) {
        SearchField.ACTIVITY -> R.string.advanced_search_field_activity
        SearchField.LABEL -> R.string.advanced_search_field_label
        SearchField.APPLICATION -> R.string.advanced_search_field_application
        SearchField.PERMISSION -> R.string.activity_permission
    }

@PreviewLightDark
@Composable
private fun SearchFormPreview() {
    PreviewSurface {
        SearchForm(
            filter = SearchFilter(
                query = "main",
                fields = setOf(SearchField.ACTIVITY, SearchField.LABEL),
                exported = false,
                hasPermission = true,
                permission = "DEBUG",
            ),
            areFiltersExpanded = true,
            onFiltersExpandedChange = {},
            onFilterChange = {},
            onSearchClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SearchFormCollapsedPreview() {
    PreviewSurface {
        SearchForm(
            filter = SearchFilter(),
            areFiltersExpanded = false,
            onFiltersExpandedChange = {},
            onFilterChange = {},
            onSearchClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun FiltersHeaderPreview() {
    PreviewSurface {
        FiltersHeader(activeCount = 2, isExpanded = true, onClick = {})
    }
}

@PreviewLightDark
@Composable
private fun FiltersPreview() {
    PreviewSurface {
        Filters(
            filter = SearchFilter(enabled = true, hasPermission = false),
            onFilterChange = {},
            onSearch = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ToggleRowPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(horizontal = 12.dp)) {
            listOf(null, true, false).forEach { value ->
                ToggleRow(
                    title = R.string.advanced_search_exported,
                    value = value,
                    onValueChange = {},
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ChipPreview() {
    PreviewSurface {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip(text = "Selected", isSelected = true, onClick = {})
            Chip(text = "Not selected", isSelected = false, onClick = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun SearchTextFieldPreview() {
    PreviewSurface {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchTextField(
                value = "",
                onValueChange = {},
                hint = R.string.advanced_search_query_hint,
                onSearch = {},
            )
            SearchTextField(
                value = "android.permission",
                onValueChange = {},
                hint = R.string.advanced_search_permission_hint,
                onSearch = {},
            )
        }
    }
}
