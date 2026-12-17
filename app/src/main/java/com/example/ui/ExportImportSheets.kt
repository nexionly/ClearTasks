package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PublishedWithChanges
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExportFormat
import com.example.data.ExportRequest
import com.example.data.ImportConflictStrategy
import com.example.data.ParsedImportBundle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
    singleListId: Long?,
    singleListName: String?,
    singleListTaskCount: Int,
    singleListAttachmentCount: Int,
    totalListCount: Int,
    totalTaskCount: Int,
    totalNoteCount: Int,
    isBusy: Boolean,
    onSaveToFile: (ExportRequest) -> Unit,
    onShareFile: (ExportRequest) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isSingleList = singleListId != null

    var includeTasks by remember(singleListId) { mutableStateOf(true) }
    var includeNotes by remember(singleListId) { mutableStateOf(!isSingleList) }
    var selectedFormat by remember(singleListId) {
        mutableStateOf(
            if (isSingleList && singleListAttachmentCount == 0) {
                ExportFormat.JSON
            } else {
                ExportFormat.ZIP
            }
        )
    }

    val canExport = !isBusy && (isSingleList || includeTasks || includeNotes)

    fun buildRequest(): ExportRequest = ExportRequest(
        format = selectedFormat,
        includeTasks = if (isSingleList) true else includeTasks,
        includeNotes = if (isSingleList) false else includeNotes,
        singleListId = singleListId,
        singleListName = singleListName
    )

    ModalBottomSheet(
        onDismissRequest = { if (!isBusy) onDismiss() },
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
                text = if (singleListName != null) {
                    stringResource(R.string.export_single_list_title, singleListName)
                } else {
                    stringResource(R.string.export_sheet_title)
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (isSingleList) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.export_single_list_summary,
                        singleListTaskCount,
                        singleListAttachmentCount
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.export_what_to_include),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExportScopeCard(
                        icon = Icons.Rounded.TaskAlt,
                        title = stringResource(R.string.workspace_tasks),
                        subtitle = stringResource(
                            R.string.export_include_tasks_count,
                            totalListCount,
                            totalTaskCount
                        ),
                        selected = includeTasks,
                        onClick = { includeTasks = !includeTasks },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_toggle_tasks")
                    )
                    ExportScopeCard(
                        icon = Icons.Rounded.StickyNote2,
                        title = stringResource(R.string.workspace_notes),
                        subtitle = stringResource(R.string.export_include_notes_count, totalNoteCount),
                        selected = includeNotes,
                        onClick = { includeNotes = !includeNotes },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_toggle_notes")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.export_format_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportFormatCard(
                    icon = Icons.Rounded.FolderZip,
                    title = stringResource(R.string.export_format_zip_title),
                    subtitle = stringResource(R.string.export_format_zip_subtitle),
                    badge = stringResource(R.string.export_format_zip_badge),
                    selected = selectedFormat == ExportFormat.ZIP,
                    onClick = { selectedFormat = ExportFormat.ZIP },
                    modifier = Modifier.testTag("export_format_zip")
                )
                ExportFormatCard(
                    icon = Icons.Rounded.Code,
                    title = stringResource(R.string.export_format_json_title),
                    subtitle = stringResource(R.string.export_format_json_subtitle),
                    badge = null,
                    selected = selectedFormat == ExportFormat.JSON,
                    onClick = { selectedFormat = ExportFormat.JSON },
                    modifier = Modifier.testTag("export_format_json")
                )
                ExportFormatCard(
                    icon = Icons.Rounded.Description,
                    title = stringResource(R.string.export_format_md_title),
                    subtitle = stringResource(R.string.export_format_md_subtitle),
                    badge = null,
                    selected = selectedFormat == ExportFormat.MARKDOWN,
                    onClick = { selectedFormat = ExportFormat.MARKDOWN },
                    modifier = Modifier.testTag("export_format_markdown")
                )
                ExportFormatCard(
                    icon = Icons.Rounded.TableChart,
                    title = stringResource(R.string.export_format_csv_title),
                    subtitle = stringResource(R.string.export_format_csv_subtitle),
                    badge = null,
                    selected = selectedFormat == ExportFormat.CSV,
                    onClick = { selectedFormat = ExportFormat.CSV },
                    modifier = Modifier.testTag("export_format_csv")
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onShareFile(buildRequest()) },
                    enabled = canExport,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("export_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_share_file))
                }
                Button(
                    onClick = { onSaveToFile(buildRequest()) },
                    enabled = canExport,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("export_save_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_save_file))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportConfirmationSheet(
    bundle: ParsedImportBundle,
    isBusy: Boolean,
    onConfirmImport: (
        strategy: ImportConflictStrategy,
        importTasks: Boolean,
        importNotes: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var importTasks by remember(bundle) { mutableStateOf(bundle.hasTasks) }
    var importNotes by remember(bundle) { mutableStateOf(bundle.hasNotes) }
    var selectedStrategy by remember(bundle) {
        mutableStateOf(ImportConflictStrategy.MERGE_SKIP_DUPLICATES)
    }

    val hasSelection = (bundle.hasTasks && importTasks) || (bundle.hasNotes && importNotes)

    ModalBottomSheet(
        onDismissRequest = { if (!isBusy) onDismiss() },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.import_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = bundle.detectedFormat.extension.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = bundle.sourceFileName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (bundle.hasTasks) {
                    ImportSummaryBadge(
                        icon = Icons.Rounded.TaskAlt,
                        label = stringResource(
                            R.string.import_preview_lists_tasks,
                            bundle.taskListCount,
                            bundle.taskCount
                        )
                    )
                }
                if (bundle.hasNotes) {
                    ImportSummaryBadge(
                        icon = Icons.Rounded.StickyNote2,
                        label = stringResource(R.string.import_preview_notes, bundle.noteCount)
                    )
                }
                if (bundle.attachmentCount > 0) {
                    ImportSummaryBadge(
                        icon = Icons.Rounded.AttachFile,
                        label = stringResource(
                            R.string.import_preview_attachments,
                            bundle.attachmentCount
                        )
                    )
                }
            }

            if (bundle.hasTasks && bundle.hasNotes) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.import_what_to_import),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = importTasks,
                        onClick = { importTasks = !importTasks },
                        label = { Text(stringResource(R.string.workspace_tasks)) },
                        leadingIcon = if (importTasks) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier.testTag("import_toggle_tasks")
                    )
                    FilterChip(
                        selected = importNotes,
                        onClick = { importNotes = !importNotes },
                        label = { Text(stringResource(R.string.workspace_notes)) },
                        leadingIcon = if (importNotes) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        modifier = Modifier.testTag("import_toggle_notes")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.import_how_to_handle),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ImportStrategyOptionCard(
                    icon = Icons.Rounded.MergeType,
                    title = stringResource(R.string.import_strategy_merge_title),
                    subtitle = stringResource(R.string.import_strategy_merge_subtitle),
                    selected = selectedStrategy == ImportConflictStrategy.MERGE_SKIP_DUPLICATES,
                    isDestructive = false,
                    onClick = { selectedStrategy = ImportConflictStrategy.MERGE_SKIP_DUPLICATES },
                    modifier = Modifier.testTag("import_strategy_merge")
                )
                ImportStrategyOptionCard(
                    icon = Icons.Rounded.AddCircleOutline,
                    title = stringResource(R.string.import_strategy_new_title),
                    subtitle = stringResource(R.string.import_strategy_new_subtitle),
                    selected = selectedStrategy == ImportConflictStrategy.IMPORT_AS_NEW,
                    isDestructive = false,
                    onClick = { selectedStrategy = ImportConflictStrategy.IMPORT_AS_NEW },
                    modifier = Modifier.testTag("import_strategy_new")
                )
                ImportStrategyOptionCard(
                    icon = Icons.Rounded.PublishedWithChanges,
                    title = stringResource(R.string.import_strategy_replace_title),
                    subtitle = stringResource(R.string.import_strategy_replace_subtitle),
                    selected = selectedStrategy == ImportConflictStrategy.REPLACE_EXISTING,
                    isDestructive = true,
                    onClick = { selectedStrategy = ImportConflictStrategy.REPLACE_EXISTING },
                    modifier = Modifier.testTag("import_strategy_replace")
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("import_cancel_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        onConfirmImport(
                            selectedStrategy,
                            bundle.hasTasks && importTasks,
                            bundle.hasNotes && importNotes
                        )
                    },
                    enabled = !isBusy && hasSelection,
                    colors = if (selectedStrategy == ImportConflictStrategy.REPLACE_EXISTING) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("import_confirm_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(stringResource(R.string.action_import_confirm))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportScopeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (selected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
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
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExportFormatCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (badge != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(
                selected = selected,
                onClick = null
            )
        }
    }
}

@Composable
private fun ImportSummaryBadge(
    icon: ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ImportStrategyOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    isDestructive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccent = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val activeBg = if (isDestructive) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) activeBg else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) {
            BorderStroke(1.5.dp, activeAccent)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected && isDestructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = activeAccent)
            )
        }
    }
}
