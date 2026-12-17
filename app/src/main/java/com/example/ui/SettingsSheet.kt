package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SwipeAction
import com.example.data.SwipeSettings
import com.example.data.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    currentThemeMode: ThemeMode,
    swipeSettings: SwipeSettings,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectSwipeRight: (SwipeAction) -> Unit,
    onSelectSwipeLeft: (SwipeAction) -> Unit,
    onExportDataClick: () -> Unit,
    onImportDataClick: () -> Unit,
    onAddWidgetClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.settings_appearance_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeOptionTile(
                    icon = Icons.Rounded.BrightnessAuto,
                    label = stringResource(R.string.theme_system),
                    selected = currentThemeMode == ThemeMode.SYSTEM,
                    onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_option_system")
                )
                ThemeOptionTile(
                    icon = Icons.Rounded.LightMode,
                    label = stringResource(R.string.theme_light),
                    selected = currentThemeMode == ThemeMode.LIGHT,
                    onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_option_light")
                )
                ThemeOptionTile(
                    icon = Icons.Rounded.DarkMode,
                    label = stringResource(R.string.theme_dark),
                    selected = currentThemeMode == ThemeMode.DARK,
                    onClick = { onSelectThemeMode(ThemeMode.DARK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_option_dark")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.settings_swipe_section_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            SwipeDirectionSelector(
                label = stringResource(R.string.settings_swipe_right_label),
                directionIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                selectedAction = swipeSettings.swipeRightAction,
                tagPrefix = "swipe_right",
                onSelectAction = onSelectSwipeRight
            )

            Spacer(modifier = Modifier.height(14.dp))

            SwipeDirectionSelector(
                label = stringResource(R.string.settings_swipe_left_label),
                directionIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                selectedAction = swipeSettings.swipeLeftAction,
                tagPrefix = "swipe_left",
                onSelectAction = onSelectSwipeLeft
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.settings_backup_section_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingsActionCard(
                icon = Icons.Rounded.FileUpload,
                title = stringResource(R.string.action_export_data),
                subtitle = stringResource(R.string.action_export_data_subtitle),
                onClick = onExportDataClick,
                modifier = Modifier.testTag("settings_export_button")
            )

            Spacer(modifier = Modifier.height(8.dp))

            SettingsActionCard(
                icon = Icons.Rounded.FileDownload,
                title = stringResource(R.string.action_import_data),
                subtitle = stringResource(R.string.action_import_data_subtitle),
                onClick = onImportDataClick,
                modifier = Modifier.testTag("settings_import_button")
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.settings_widget_section_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingsActionCard(
                icon = Icons.Rounded.Widgets,
                title = stringResource(R.string.action_add_widget),
                subtitle = stringResource(R.string.settings_widget_subtitle),
                onClick = onAddWidgetClick,
                modifier = Modifier.testTag("settings_add_widget_button")
            )
        }
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SwipeDirectionSelector(
    label: String,
    directionIcon: ImageVector,
    selectedAction: SwipeAction,
    tagPrefix: String,
    onSelectAction: (SwipeAction) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = directionIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SwipeActionChip(
                action = SwipeAction.STAR,
                icon = Icons.Rounded.StarOutline,
                label = stringResource(R.string.swipe_action_star),
                selected = selectedAction == SwipeAction.STAR,
                onClick = { onSelectAction(SwipeAction.STAR) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_star")
            )
            SwipeActionChip(
                action = SwipeAction.COMPLETE,
                icon = Icons.Rounded.CheckCircleOutline,
                label = stringResource(R.string.swipe_action_complete),
                selected = selectedAction == SwipeAction.COMPLETE,
                onClick = { onSelectAction(SwipeAction.COMPLETE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_complete")
            )
            SwipeActionChip(
                action = SwipeAction.DELETE,
                icon = Icons.Rounded.DeleteOutline,
                label = stringResource(R.string.action_delete),
                selected = selectedAction == SwipeAction.DELETE,
                onClick = { onSelectAction(SwipeAction.DELETE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_delete")
            )
        }
    }
}

@Composable
private fun SwipeActionChip(
    action: SwipeAction,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        !selected -> MaterialTheme.colorScheme.surfaceContainerLow
        action == SwipeAction.STAR -> MaterialTheme.colorScheme.tertiary
        action == SwipeAction.COMPLETE -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    val contentColor = when {
        !selected -> MaterialTheme.colorScheme.onSurface
        action == SwipeAction.STAR -> MaterialTheme.colorScheme.onTertiary
        action == SwipeAction.COMPLETE -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onError
    }
    val border = if (selected) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = border,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ThemeOptionTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (selected) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = border,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}
