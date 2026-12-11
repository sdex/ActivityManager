package com.sdex.activityrunner.search.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.imageLoader
import com.sdex.activityrunner.R
import com.sdex.activityrunner.search.index.IndexedActivity

/** Looks like item_activity.xml (or item_activity_card.xml), plus the application it belongs to. */
@Composable
internal fun ActivityItem(
    item: IndexedActivity,
    imageLoader: ImageLoader,
    isCard: Boolean,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isCard) {
        Card(
            modifier = modifier.padding(
                horizontal = dimensionResource(R.dimen.app_item_card_margin_horizontal),
                vertical = dimensionResource(R.dimen.app_item_card_margin_vertical),
            ),
            shape = RoundedCornerShape(dimensionResource(R.dimen.default_card_corner_radius)),
        ) {
            ActivityItemContent(item, imageLoader, onClick, onMenuClick)
        }
    } else {
        ActivityItemContent(item, imageLoader, onClick, onMenuClick, modifier)
    }
}

@Composable
private fun ActivityItemContent(
    item: IndexedActivity,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = item.activity
    val application = item.application
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onMenuClick)
            .heightIn(min = 64.dp)
            .padding(vertical = dimensionResource(R.dimen.app_content_padding_vertical)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = remember(application.packageName) { PackageIcon(application.packageName) },
            contentDescription = null,
            imageLoader = imageLoader,
            // the previews don't load images
            placeholder = if (LocalInspectionMode.current) {
                painterResource(R.drawable.ic_app_market)
            } else {
                null
            },
            modifier = Modifier
                .padding(horizontal = dimensionResource(R.dimen.app_icon_margin_horizontal))
                .size(dimensionResource(R.dimen.app_icon_size)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (activity.exported) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
            val label = activity.label
            if (!label.isNullOrBlank() && label != application.name && label != activity.name) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = remember(activity) { activity.componentName.shortClassName },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OwnerText(application.name ?: application.packageName)
            OwnerText(application.packageName)
            if (!activity.enabled || activity.hasPermission) {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!activity.enabled) Tag(R.string.activity_disabled)
                    if (activity.hasPermission) PermissionTag()
                }
            }
        }
        IconButton(onClick = onMenuClick) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.advanced_search_options),
                tint = colorResource(R.color.icon_tint),
            )
        }
    }
}

@Composable
private fun OwnerText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun PermissionTag() {
    Tag(
        text = R.string.activity_permission,
        color = MaterialTheme.colorScheme.tertiary,
        borderColor = MaterialTheme.colorScheme.tertiary,
        icon = R.drawable.ic_lock,
    )
}

@Composable
private fun Tag(
    @StringRes text: Int,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    @DrawableRes icon: Int? = null,
) {
    Row(
        modifier = Modifier
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(start = if (icon != null) 6.dp else 8.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = color,
            )
        }
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = color,
        )
    }
}

@PreviewLightDark
@Composable
private fun ActivityItemPreview() {
    PreviewSurface {
        Column {
            PreviewData.results.forEach { item ->
                ActivityItem(
                    item = item,
                    imageLoader = LocalContext.current.imageLoader,
                    isCard = false,
                    onClick = {},
                    onMenuClick = {},
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ActivityItemCardPreview() {
    PreviewSurface {
        Column {
            PreviewData.results.forEach { item ->
                ActivityItem(
                    item = item,
                    imageLoader = LocalContext.current.imageLoader,
                    isCard = true,
                    onClick = {},
                    onMenuClick = {},
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun OwnerTextPreview() {
    PreviewSurface {
        Column(modifier = Modifier.width(200.dp)) {
            OwnerText(PreviewData.longNamedApplication.name!!)
            OwnerText(PreviewData.longNamedApplication.packageName)
        }
    }
}

@PreviewLightDark
@Composable
private fun TagPreview() {
    PreviewSurface {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Tag(R.string.activity_disabled)
            PermissionTag()
        }
    }
}
