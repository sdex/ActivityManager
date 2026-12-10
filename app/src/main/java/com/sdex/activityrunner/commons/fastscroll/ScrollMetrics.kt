package com.sdex.activityrunner.commons.fastscroll

import androidx.compose.foundation.lazy.LazyListLayoutInfo
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * An estimate of the full size of a lazy list, built from the items laid out at the moment.
 *
 * Like `FastScrollRecyclerView`, it treats every item as having the average size of the visible
 * ones, so the thumb moves in steps when items differ a lot in size.
 */
internal data class ScrollMetrics(
    val itemCount: Int,
    val averageItemSize: Float,
    val viewportSize: Int,
    val beforeContentPadding: Int,
    val afterContentPadding: Int,
) {

    private val maxScroll: Float =
        (averageItemSize * itemCount + beforeContentPadding + afterContentPadding - viewportSize)
            .coerceAtLeast(0f)

    /** The part of the list scrolled past, from 0 (top) to 1 (end). */
    fun progressOf(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int): Float {
        if (maxScroll == 0f) return 0f
        val scrolled = firstVisibleItemIndex * averageItemSize + firstVisibleItemScrollOffset
        return (scrolled / maxScroll).coerceIn(0f, 1f)
    }

    /** The position to scroll to so that the list shows [progress] of its content. */
    fun targetFor(progress: Float): ScrollTarget {
        if (itemCount == 0 || averageItemSize <= 0f) return ScrollTarget(0, 0)
        val scrolled = progress.coerceIn(0f, 1f) * maxScroll
        val index = floor(scrolled / averageItemSize).toInt().coerceIn(0, itemCount - 1)
        val offset = (scrolled - index * averageItemSize).roundToInt().coerceAtLeast(0)
        return ScrollTarget(index, offset)
    }
}

/** Arguments for `LazyListState.scrollToItem`. */
internal data class ScrollTarget(val index: Int, val offset: Int)

/** Returns null while nothing is laid out. */
internal fun LazyListLayoutInfo.toScrollMetrics(): ScrollMetrics? {
    val first = visibleItemsInfo.firstOrNull() ?: return null
    val last = visibleItemsInfo.last()
    val count = visibleItemsInfo.size
    // the spacing after the last item is not laid out, but every item takes it on average
    val span = last.offset + last.size - first.offset + mainAxisItemSpacing
    return ScrollMetrics(
        itemCount = totalItemsCount,
        averageItemSize = span.toFloat() / count,
        viewportSize = viewportSize.height,
        beforeContentPadding = beforeContentPadding,
        afterContentPadding = afterContentPadding,
    )
}
