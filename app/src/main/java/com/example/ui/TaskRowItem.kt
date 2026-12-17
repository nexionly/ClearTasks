package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SwipeAction
import com.example.data.TaskDateUtils
import com.example.data.TaskEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTaskRow(
    task: TaskEntity,
    listLabel: String?,
    swipeRightAction: SwipeAction,
    swipeLeftAction: SwipeAction,
    onToggleComplete: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    elevatedCard: Boolean = true,
    attachmentCount: Int = 0
) {
    val haptics = LocalHapticFeedback.current
    val currentRightAction by rememberUpdatedState(swipeRightAction)
    val currentLeftAction by rememberUpdatedState(swipeLeftAction)
    val currentOnToggleComplete by rememberUpdatedState(onToggleComplete)
    val currentOnToggleStar by rememberUpdatedState(onToggleStar)
    val currentOnDelete by rememberUpdatedState(onDelete)
    val isCompleted by rememberUpdatedState(task.isCompleted)

    val enableStartToEnd = !(isCompleted && swipeRightAction == SwipeAction.STAR)
    val enableEndToStart = !(isCompleted && swipeLeftAction == SwipeAction.STAR)

    fun handleSwipeAction(action: SwipeAction): Boolean {
        return when (action) {
            SwipeAction.STAR -> {
                if (!isCompleted) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentOnToggleStar()
                }
                // Snap card back to center after toggling star
                false
            }
            SwipeAction.COMPLETE -> {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnToggleComplete()
                true
            }
            SwipeAction.DELETE -> {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnDelete()
                true
            }
        }
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { targetValue ->
            when (targetValue) {
                SwipeToDismissBoxValue.StartToEnd -> handleSwipeAction(currentRightAction)
                SwipeToDismissBoxValue.EndToStart -> handleSwipeAction(currentLeftAction)
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    val clipShape = if (elevatedCard) MaterialTheme.shapes.medium else RectangleShape

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = enableStartToEnd,
        enableDismissFromEndToStart = enableEndToStart,
        modifier = modifier
            .fillMaxWidth()
            .testTag("swipeable_task_${task.id}"),
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val activeAction = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> swipeRightAction
                SwipeToDismissBoxValue.EndToStart -> swipeLeftAction
                SwipeToDismissBoxValue.Settled -> null
            }
            val isTriggered = dismissState.targetValue != SwipeToDismissBoxValue.Settled

            val backgroundColor by animateColorAsState(
                targetValue = when (activeAction) {
                    SwipeAction.STAR -> if (isTriggered) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                    SwipeAction.COMPLETE -> if (isTriggered) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                    SwipeAction.DELETE -> if (isTriggered) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                    null -> Color.Transparent
                },
                label = "swipe_bg_color"
            )

            val contentColor by animateColorAsState(
                targetValue = when (activeAction) {
                    SwipeAction.STAR -> if (isTriggered) {
                        MaterialTheme.colorScheme.onTertiary
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    }
                    SwipeAction.COMPLETE -> if (isTriggered) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    SwipeAction.DELETE -> if (isTriggered) {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                    null -> Color.Transparent
                },
                label = "swipe_content_color"
            )

            val iconScale by animateFloatAsState(
                targetValue = if (isTriggered) 1.15f else 0.92f,
                label = "swipe_icon_scale"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(clipShape)
                    .background(backgroundColor)
                    .padding(horizontal = 22.dp),
                contentAlignment = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                    SwipeToDismissBoxValue.Settled -> Alignment.Center
                }
            ) {
                if (activeAction != null) {
                    val actionIcon = when (activeAction) {
                        SwipeAction.STAR -> if (task.isStarred) {
                            Icons.Rounded.StarOutline
                        } else {
                            Icons.Rounded.Star
                        }
                        SwipeAction.COMPLETE -> if (task.isCompleted) {
                            Icons.Rounded.Replay
                        } else {
                            Icons.Rounded.CheckCircleOutline
                        }
                        SwipeAction.DELETE -> Icons.Rounded.DeleteOutline
                    }
                    val actionLabel = when (activeAction) {
                        SwipeAction.STAR -> if (task.isStarred) {
                            stringResource(R.string.swipe_action_unstar)
                        } else {
                            stringResource(R.string.swipe_action_star)
                        }
                        SwipeAction.COMPLETE -> if (task.isCompleted) {
                            stringResource(R.string.swipe_action_restore)
                        } else {
                            stringResource(R.string.swipe_action_complete)
                        }
                        SwipeAction.DELETE -> stringResource(R.string.action_delete)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (direction == SwipeToDismissBoxValue.StartToEnd) {
                            Icon(
                                imageVector = actionIcon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(iconScale)
                            )
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor
                            )
                        } else {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor
                            )
                            Icon(
                                imageVector = actionIcon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(iconScale)
                            )
                        }
                    }
                }
            }
        }
    ) {
        TaskRowItem(
            task = task,
            listLabel = listLabel,
            onToggleComplete = onToggleComplete,
            onToggleStar = onToggleStar,
            onClick = onClick,
            elevatedCard = elevatedCard,
            attachmentCount = attachmentCount
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskRowItem(
    task: TaskEntity,
    listLabel: String?,
    onToggleComplete: () -> Unit,
    onToggleStar: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    elevatedCard: Boolean = true,
    attachmentCount: Int = 0
) {
    val isOverdue = !task.isCompleted && TaskDateUtils.isOverdue(task.dueDateMillis)
    val isToday = !task.isCompleted && TaskDateUtils.isToday(task.dueDateMillis)
    val checkDescription = if (task.isCompleted) {
        stringResource(R.string.uncheck_task_content_description)
    } else {
        stringResource(R.string.check_task_content_description)
    }

    val boxFill by animateColorAsState(
        targetValue = if (task.isCompleted) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        label = "checkbox_fill"
    )
    val boxBorder by animateColorAsState(
        targetValue = if (task.isCompleted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
        },
        label = "checkbox_border"
    )

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clickable(onClick = onClick)
                .testTag("task_row_${task.id}"),
            verticalAlignment = Alignment.Top
        ) {
            if (elevatedCard && task.isStarred && !task.isCompleted) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.tertiary)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Top
            ) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .testTag("task_check_${task.id}")
                        .semantics { contentDescription = checkDescription }
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(boxFill)
                            .border(
                                width = 1.8.dp,
                                color = boxBorder,
                                shape = RoundedCornerShape(7.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (task.isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 12.dp, bottom = 10.dp, end = 4.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            textDecoration = if (task.isCompleted) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            }
                        ),
                        color = if (task.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (task.details.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = task.details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (task.dueDateMillis != null || listLabel != null || attachmentCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (task.dueDateMillis != null) {
                                val chipColor = when {
                                    isOverdue -> MaterialTheme.colorScheme.error
                                    isToday -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val chipContainer = when {
                                    isOverdue -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = chipContainer,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isOverdue) {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarToday,
                                            contentDescription = null,
                                            tint = chipColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = TaskDateUtils.formatDueDate(task.dueDateMillis),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = chipColor
                                        )
                                    }
                                }
                            }

                            if (listLabel != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                ) {
                                    Text(
                                        text = listLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (attachmentCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AttachFile,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = attachmentCount.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!task.isCompleted) {
                    IconButton(
                        onClick = onToggleStar,
                        modifier = Modifier.testTag("task_star_${task.id}")
                    ) {
                        Icon(
                            imageVector = if (task.isStarred) {
                                Icons.Rounded.Star
                            } else {
                                Icons.Rounded.StarOutline
                            },
                            contentDescription = stringResource(R.string.detail_star_content_description),
                            tint = if (task.isStarred) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    if (elevatedCard) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier.fillMaxWidth()
        ) {
            rowContent()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            rowContent()
        }
    }
}
