package com.sdex.activityrunner.commons.fastscroll

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sdex.activityrunner.R
import com.sdex.activityrunner.commons.AppComposeTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.roundToInt

/**
 * The Compose counterpart of `FastScrollRecyclerView`'s scroller: a track and a draggable thumb at
 * the end edge, which hide while the list is idle, and a bubble with [sectionName] while dragging.
 *
 * Put it over the list it scrolls, filling the same bounds:
 * ```
 * Box {
 *     LazyColumn(state = listState) { ... }
 *     FastScrollbar(state = listState, modifier = Modifier.matchParentSize())
 * }
 * ```
 * Only the thumb takes touches, so the list under it keeps working. If the list has a content
 * padding, pad the scrollbar the same way to keep the track off the system bars.
 *
 * @param sectionName the bubble text for the lazy list item at an index (headers included); the
 * bubble is not shown for an empty text or when this is null
 */
@Composable
fun FastScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    sectionName: ((index: Int) -> String)? = null,
    colors: FastScrollbarColors = FastScrollbarDefaults.colors(),
    autoHideDelayMillis: Long = FastScrollbarDefaults.AUTO_HIDE_DELAY_MILLIS,
) {
    val isScrollable by remember(state) {
        derivedStateOf { state.canScrollForward || state.canScrollBackward }
    }
    if (!isScrollable) return

    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val thumbHeightPx = with(density) { ThumbHeight.toPx() }
        val thumbRange = (constraints.maxHeight - thumbHeightPx).coerceAtLeast(1f)

        var isDragging by remember { mutableStateOf(false) }
        // where the thumb would be if it were not stopped by the track ends, so that it moves
        // again only when the finger comes back, like in `FastScroller`
        var dragThumbTop by remember { mutableFloatStateOf(0f) }
        var dragMetrics by remember { mutableStateOf<ScrollMetrics?>(null) }
        var dragTarget by remember { mutableStateOf<ScrollTarget?>(null) }
        var bubbleText by remember { mutableStateOf("") }
        val currentSectionName by rememberUpdatedState(sectionName)

        // read in the layout phase, so that scrolling does not recompose
        fun thumbTop(): Float = if (isDragging) {
            dragThumbTop.coerceIn(0f, thumbRange)
        } else {
            state.scrollProgress() * thumbRange
        }

        var isShown by remember { mutableStateOf(true) }
        LaunchedEffect(state, isDragging, autoHideDelayMillis) {
            if (isDragging) {
                isShown = true
                return@LaunchedEffect
            }
            snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
                .collectLatest {
                    isShown = true
                    delay(autoHideDelayMillis)
                    isShown = false
                }
        }
        val hideFraction by animateFloatAsState(
            targetValue = if (isShown) 0f else 1f,
            animationSpec = if (isShown) {
                tween(durationMillis = 150, easing = LinearOutSlowInEasing)
            } else {
                tween(durationMillis = 200, easing = FastOutLinearInEasing)
            },
            label = "fastScrollbarHide",
        )

        LaunchedEffect(state, isDragging) {
            if (!isDragging) return@LaunchedEffect
            snapshotFlow { dragTarget }
                .filterNotNull()
                .collectLatest { state.scrollToItem(it.index, it.offset) }
        }

        val draggableState = rememberDraggableState { delta ->
            val metrics = dragMetrics ?: return@rememberDraggableState
            dragThumbTop += delta
            var progress = dragThumbTop.coerceIn(0f, thumbRange) / thumbRange
            if (state.layoutInfo.reverseLayout) progress = 1f - progress
            val target = metrics.targetFor(progress)
            dragTarget = target
            bubbleText = currentSectionName?.invoke(target.index).orEmpty()
        }

        Box(
            Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(TouchWidth)
                .offset { IntOffset((hideFraction * BarWidth.toPx()).roundToInt(), 0) },
        ) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = (ThumbWidth - TrackWidth) / 2)
                    .width(TrackWidth)
                    .fillMaxHeight()
                    .background(colors.track, CircleShape),
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, thumbTop().roundToInt()) }
                    .size(TouchWidth, ThumbHeight)
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Vertical,
                        enabled = isShown,
                        onDragStarted = {
                            dragMetrics = state.layoutInfo.toScrollMetrics()
                            dragThumbTop = thumbTop()
                            dragTarget = null
                            isDragging = true
                        },
                        onDragStopped = {
                            isDragging = false
                            dragMetrics = null
                        },
                    ),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(ThumbWidth, ThumbHeight)
                        .background(
                            if (isDragging) colors.thumbActive else colors.thumbInactive,
                            CircleShape,
                        ),
                )
            }
        }

        AnimatedVisibility(
            visible = isDragging && bubbleText.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = BarWidth * 2)
                .offset {
                    val bubbleHeight = BubbleSize.toPx()
                    val edge = BarWidth.toPx()
                    val top = thumbTop() + thumbHeightPx / 2 - bubbleHeight
                    val maxTop = (constraints.maxHeight - edge - bubbleHeight).coerceAtLeast(edge)
                    IntOffset(0, top.coerceIn(edge, maxTop).roundToInt())
                },
            enter = fadeIn(tween(durationMillis = 200)),
            exit = fadeOut(tween(durationMillis = 150)),
        ) {
            Box(
                modifier = Modifier
                    .height(BubbleSize)
                    .widthIn(min = BubbleSize)
                    .background(colors.bubble, BubbleShape)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = bubbleText, color = colors.bubbleText, fontSize = 32.sp, maxLines = 1)
            }
        }
    }
}

private fun LazyListState.scrollProgress(): Float {
    if (!canScrollBackward) return 0f
    if (!canScrollForward) return 1f
    val layoutInfo = layoutInfo
    val progress = layoutInfo.toScrollMetrics()
        ?.progressOf(firstVisibleItemIndex, firstVisibleItemScrollOffset)
        ?: 0f
    return if (layoutInfo.reverseLayout) 1f - progress else progress
}

@Immutable
data class FastScrollbarColors(
    val track: Color,
    val thumbActive: Color,
    val thumbInactive: Color,
    val bubble: Color,
    val bubbleText: Color,
)

object FastScrollbarDefaults {

    const val AUTO_HIDE_DELAY_MILLIS = 1500L

    /** The same colors as the `FastScrollRecyclerView` in the XML layouts. */
    @Composable
    fun colors(
        track: Color = colorResource(R.color.scrollbar_background),
        thumbActive: Color = MaterialTheme.colorScheme.primary,
        thumbInactive: Color = colorResource(R.color.scrollbar_inactive_thumb),
        bubble: Color = MaterialTheme.colorScheme.primary,
        bubbleText: Color = MaterialTheme.colorScheme.onPrimary,
    ) = FastScrollbarColors(track, thumbActive, thumbInactive, bubble, bubbleText)
}

// the sizes of `FastScroller` and `FastScrollPopup`
private val ThumbWidth = 8.dp
private val ThumbHeight = 52.dp
private val TrackWidth = 6.dp
private val BarWidth = maxOf(ThumbWidth, TrackWidth)
private val TouchWidth = 48.dp
private val BubbleSize = 62.dp

// a drop with its corner towards the thumb
private val BubbleShape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomEndPercent = 0,
    bottomStartPercent = 50,
)

@PreviewLightDark
@Composable
private fun FastScrollbarPreview() {
    val names = remember { ('A'..'Z').flatMap { letter -> List(4) { "$letter app ${it + 1}" } } }
    AppComposeTheme {
        Surface {
            Box(Modifier.fillMaxSize()) {
                val listState = rememberLazyListState()
                LazyColumn(state = listState) {
                    items(names) { Text(it, Modifier.padding(16.dp)) }
                }
                FastScrollbar(
                    state = listState,
                    modifier = Modifier.matchParentSize(),
                    sectionName = { names[it].take(1) },
                )
            }
        }
    }
}
