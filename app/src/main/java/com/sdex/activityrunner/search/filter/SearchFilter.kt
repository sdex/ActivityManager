package com.sdex.activityrunner.search.filter

import androidx.compose.runtime.Immutable
import com.sdex.activityrunner.search.index.IndexedActivity

/**
 * What to look for. A `null` toggle means "doesn't matter".
 */
@Immutable
data class SearchFilter(
    /** Whitespace separated terms; an activity has to match all of them, each in any field. */
    val query: String = "",
    /** An empty set searches everywhere. */
    val fields: Set<SearchField> = emptySet(),
    val exported: Boolean? = null,
    val enabled: Boolean? = null,
    val hasPermission: Boolean? = null,
    /** A permission or a part of it; used only if [hasPermission] is `true`. */
    val permission: String = "",
    val systemApp: Boolean? = null,
) {

    /** How many of the criteria, other than the query, narrow the search. */
    val activeCount: Int
        get() = listOfNotNull(exported, enabled, hasPermission, systemApp).size +
            if (fields.isEmpty()) 0 else 1

    /** Prepares the filter once, so that it can be applied to thousands of activities. */
    fun toPredicate(): (IndexedActivity) -> Boolean {
        val terms = query.split(WHITESPACE).filter { it.isNotEmpty() }
        val searchFields = fields.ifEmpty { SearchField.entries }.toList()
        val permissionPart = permission.trim()
        // the toggles go first, they are much cheaper than the text search
        return { item ->
            exported.accepts(item.activity.exported) &&
                enabled.accepts(item.activity.enabled) &&
                hasPermission.accepts(item.activity.hasPermission) &&
                systemApp.accepts(item.application.system) &&
                (hasPermission != true || item.activity.permission.has(permissionPart)) &&
                terms.all { term -> searchFields.any { field -> item.matches(field, term) } }
        }
    }

    private fun IndexedActivity.matches(field: SearchField, term: String): Boolean = when (field) {
        SearchField.ACTIVITY -> activity.className.has(term)
        SearchField.LABEL -> activity.label.has(term)
        SearchField.APPLICATION -> application.name.has(term) || application.packageName.has(term)
        SearchField.PERMISSION -> activity.permission.has(term)
    }

    private fun String?.has(text: String) = this != null && contains(text, ignoreCase = true)

    private fun Boolean?.accepts(value: Boolean) = this == null || this == value

    private companion object {

        val WHITESPACE = Regex("\\s+")
    }
}
