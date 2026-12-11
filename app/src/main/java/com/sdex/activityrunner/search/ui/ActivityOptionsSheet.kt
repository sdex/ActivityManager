package com.sdex.activityrunner.search.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.sdex.activityrunner.R
import com.sdex.activityrunner.app.ActivityModel

/** Looks like dialog_activity_menu.xml. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActivityOptionsSheet(
    activity: ActivityModel,
    onCreateShortcutClick: () -> Unit,
    onLaunchWithParamsClick: () -> Unit,
    onLaunchWithRootClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        ActivityOptions(
            activity = activity,
            onCreateShortcutClick = {
                onDismiss()
                onCreateShortcutClick()
            },
            onLaunchWithParamsClick = {
                onDismiss()
                onLaunchWithParamsClick()
            },
            onLaunchWithRootClick = {
                onDismiss()
                onLaunchWithRootClick()
            },
        )
    }
}

/** The content of [ActivityOptionsSheet]; the sheet itself is a window, previews can't show it. */
@Composable
private fun ActivityOptions(
    activity: ActivityModel,
    onCreateShortcutClick: () -> Unit,
    onLaunchWithParamsClick: () -> Unit,
    onLaunchWithRootClick: () -> Unit,
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(
            text = activity.name,
            modifier = Modifier.padding(start = 50.dp, end = 50.dp, bottom = 16.dp),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        activity.permission?.let { permission ->
            SelectionContainer {
                Text(
                    text = permission,
                    modifier = Modifier.padding(start = 50.dp, end = 10.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = colorResource(R.color.list_divider))
        SheetOption(
            icon = R.drawable.bookmark_add_24px,
            text = R.string.activity_option_create_shortcut,
            onClick = onCreateShortcutClick,
        )
        SheetOption(
            icon = R.drawable.ic_exit_to_app,
            text = R.string.activity_option_launch_params,
            onClick = onLaunchWithParamsClick,
        )
        SheetOption(
            icon = R.drawable.ic_activity_launch_root,
            text = R.string.activity_option_launch_root,
            onClick = onLaunchWithRootClick,
        )
    }
}

@Composable
private fun SheetOption(
    @DrawableRes icon: Int,
    @StringRes text: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.padding(horizontal = 13.dp),
            tint = colorResource(R.color.icon_tint),
        )
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@PreviewLightDark
@Composable
private fun ActivityOptionsPreview() {
    PreviewSurface {
        ActivityOptions(
            activity = PreviewData.restrictedActivity,
            onCreateShortcutClick = {},
            onLaunchWithParamsClick = {},
            onLaunchWithRootClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ActivityOptionsWithoutPermissionPreview() {
    PreviewSurface {
        ActivityOptions(
            activity = PreviewData.activity,
            onCreateShortcutClick = {},
            onLaunchWithParamsClick = {},
            onLaunchWithRootClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SheetOptionPreview() {
    PreviewSurface {
        SheetOption(
            icon = R.drawable.ic_exit_to_app,
            text = R.string.activity_option_launch_params,
            onClick = {},
        )
    }
}
