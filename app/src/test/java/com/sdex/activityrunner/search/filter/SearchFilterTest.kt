package com.sdex.activityrunner.search.filter

import com.google.common.truth.Truth.assertThat
import com.sdex.activityrunner.search.activity
import com.sdex.activityrunner.search.application
import com.sdex.activityrunner.search.index.IndexedActivity
import org.junit.Test

class SearchFilterTest {

    private val main = IndexedActivity(activity(label = "Home"), application())
    private val settings = IndexedActivity(
        activity(
            name = "SettingsActivity",
            packageName = "com.android.settings",
            exported = false,
            enabled = false,
            permission = "android.permission.WRITE_SETTINGS",
        ),
        application(packageName = "com.android.settings", name = "Config", system = true),
    )

    @Test
    fun `empty filter matches everything`() {
        assertThat(search(SearchFilter())).containsExactly(main, settings)
        assertThat(search(SearchFilter(query = "  "))).containsExactly(main, settings)
    }

    @Test
    fun `query matches a part of any field ignoring the case`() {
        assertThat(search(SearchFilter(query = "INACT"))).containsExactly(main)
        assertThat(search(SearchFilter(query = "home"))).containsExactly(main)
        assertThat(search(SearchFilter(query = "test app"))).containsExactly(main)
        assertThat(search(SearchFilter(query = "android.settings"))).containsExactly(settings)
        assertThat(search(SearchFilter(query = "write_"))).containsExactly(settings)
        assertThat(search(SearchFilter(query = "missing"))).isEmpty()
    }

    @Test
    fun `all terms have to match, each in any field`() {
        assertThat(search(SearchFilter(query = " config   activity "))).containsExactly(settings)
        assertThat(search(SearchFilter(query = "config home"))).isEmpty()
    }

    @Test
    fun `query is limited to the selected fields`() {
        fun search(field: SearchField, query: String) =
            search(SearchFilter(query = query, fields = setOf(field)))

        assertThat(search(SearchField.LABEL, "home")).containsExactly(main)
        assertThat(search(SearchField.ACTIVITY, "home")).isEmpty()
        assertThat(search(SearchField.APPLICATION, "config")).containsExactly(settings)
        assertThat(search(SearchField.LABEL, "config")).isEmpty()
        assertThat(search(SearchField.PERMISSION, "settings")).containsExactly(settings)
    }

    @Test
    fun `toggles narrow the search in both directions`() {
        assertThat(search(SearchFilter(exported = true))).containsExactly(main)
        assertThat(search(SearchFilter(exported = false))).containsExactly(settings)
        assertThat(search(SearchFilter(enabled = true))).containsExactly(main)
        assertThat(search(SearchFilter(enabled = false))).containsExactly(settings)
        assertThat(search(SearchFilter(systemApp = false))).containsExactly(main)
        assertThat(search(SearchFilter(systemApp = true))).containsExactly(settings)
        assertThat(search(SearchFilter(hasPermission = false))).containsExactly(main)
        assertThat(search(SearchFilter(hasPermission = true))).containsExactly(settings)
    }

    @Test
    fun `permission can be specified partially`() {
        val filter = SearchFilter(hasPermission = true)

        assertThat(search(filter.copy(permission = " write_set "))).containsExactly(settings)
        assertThat(search(filter.copy(permission = "CAMERA"))).isEmpty()
    }

    @Test
    fun `permission text is ignored unless a permission is required`() {
        val filter = SearchFilter(permission = "CAMERA")

        assertThat(search(filter)).containsExactly(main, settings)
        assertThat(search(filter.copy(hasPermission = false))).containsExactly(main)
    }

    @Test
    fun `query and toggles are combined`() {
        assertThat(search(SearchFilter(query = "activity", exported = true))).containsExactly(main)
        assertThat(search(SearchFilter(query = "home", exported = false))).isEmpty()
    }

    private fun search(filter: SearchFilter) = listOf(main, settings).filter(filter.toPredicate())
}
