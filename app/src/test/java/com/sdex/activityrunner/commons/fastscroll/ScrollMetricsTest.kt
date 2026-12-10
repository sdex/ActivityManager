package com.sdex.activityrunner.commons.fastscroll

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.unit.IntSize
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ScrollMetricsTest {

    // 100 items of 50px in a 1000px viewport: 4000px to scroll
    private val metrics = ScrollMetrics(
        itemCount = 100,
        averageItemSize = 50f,
        viewportSize = 1000,
        beforeContentPadding = 0,
        afterContentPadding = 0,
    )

    @Test
    fun `progress is the scrolled part of the scrollable length`() {
        assertThat(metrics.progressOf(0, 0)).isEqualTo(0f)
        assertThat(metrics.progressOf(40, 0)).isEqualTo(0.5f)
        assertThat(metrics.progressOf(39, 25)).isWithin(1e-6f).of(1975f / 4000f)
        assertThat(metrics.progressOf(80, 0)).isEqualTo(1f)
    }

    @Test
    fun `progress stays within 0 and 1`() {
        assertThat(metrics.progressOf(99, 0)).isEqualTo(1f)
    }

    @Test
    fun `progress is 0 when the content fits`() {
        assertThat(metrics.copy(itemCount = 10).progressOf(0, 0)).isEqualTo(0f)
    }

    @Test
    fun `content padding adds to the scrollable length`() {
        val padded = metrics.copy(beforeContentPadding = 100, afterContentPadding = 100)
        assertThat(padded.progressOf(42, 0)).isEqualTo(0.5f)
    }

    @Test
    fun `target is the item and offset at the progress`() {
        assertThat(metrics.targetFor(0f)).isEqualTo(ScrollTarget(0, 0))
        assertThat(metrics.targetFor(0.5f)).isEqualTo(ScrollTarget(40, 0))
        assertThat(metrics.targetFor(0.5f + 25f / 4000f)).isEqualTo(ScrollTarget(40, 25))
        assertThat(metrics.targetFor(1f)).isEqualTo(ScrollTarget(80, 0))
    }

    @Test
    fun `target and progress agree`() {
        listOf(0f, 0.1f, 0.33f, 0.5f, 0.77f, 1f).forEach { progress ->
            val target = metrics.targetFor(progress)
            assertThat(metrics.progressOf(target.index, target.offset))
                .isWithin(1f / 4000f)
                .of(progress)
        }
    }

    @Test
    fun `target is clamped to the items`() {
        assertThat(metrics.targetFor(-1f)).isEqualTo(ScrollTarget(0, 0))
        assertThat(metrics.targetFor(2f)).isEqualTo(ScrollTarget(80, 0))
        assertThat(metrics.copy(itemCount = 0).targetFor(0.5f)).isEqualTo(ScrollTarget(0, 0))
    }

    @Test
    fun `layout info gives the average size of the visible items with the spacing`() {
        val layoutInfo = FakeLayoutInfo(
            items = listOf(Item(5, offset = -20, size = 40), Item(6, 28, 60), Item(7, 96, 50)),
            totalItemsCount = 30,
            viewportHeight = 140,
            spacing = 8,
            beforePadding = 16,
            afterPadding = 24,
        )

        assertThat(layoutInfo.toScrollMetrics()).isEqualTo(
            ScrollMetrics(
                itemCount = 30,
                averageItemSize = (166f + 8f) / 3,
                viewportSize = 140,
                beforeContentPadding = 16,
                afterContentPadding = 24,
            ),
        )
    }

    @Test
    fun `layout info without visible items gives no metrics`() {
        assertThat(FakeLayoutInfo(items = emptyList(), totalItemsCount = 0).toScrollMetrics())
            .isNull()
    }

    private data class Item(
        override val index: Int,
        override val offset: Int,
        override val size: Int,
    ) : LazyListItemInfo {
        override val key: Any = index
    }

    private class FakeLayoutInfo(
        items: List<LazyListItemInfo>,
        override val totalItemsCount: Int,
        viewportHeight: Int = 0,
        spacing: Int = 0,
        beforePadding: Int = 0,
        afterPadding: Int = 0,
    ) : LazyListLayoutInfo {
        override val visibleItemsInfo = items
        override val viewportStartOffset = -beforePadding
        override val viewportEndOffset = viewportHeight - beforePadding
        override val viewportSize = IntSize(100, viewportHeight)
        override val mainAxisItemSpacing = spacing
        override val beforeContentPadding = beforePadding
        override val afterContentPadding = afterPadding
    }
}
