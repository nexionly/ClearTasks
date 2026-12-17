package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttachmentEntity
import com.example.data.NoteChecklistItemEntity
import com.example.data.NoteColor
import com.example.data.NoteEntity
import com.example.data.NoteWithDetails
import com.example.ui.theme.noteTintColor

private data class EditableChecklistRow(
    val localKey: Long,
    val text: String,
    val isChecked: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteDetails: NoteWithDetails,
    onSaveAndClose: (NoteEntity, List<NoteChecklistItemEntity>, Boolean) -> Unit,
    onSaveDraft: (NoteEntity, List<NoteChecklistItemEntity>) -> Unit,
    onArchiveToggle: (Long, Boolean) -> Unit,
    onDelete: (NoteWithDetails) -> Unit,
    onAddAttachment: (Long, Uri) -> Unit,
    onRemoveAttachment: (AttachmentEntity) -> Unit,
    onAttachmentOpenFailed: () -> Unit
) {
    val note = noteDetails.note
    var title by remember(note.id) { mutableStateOf(note.title) }
    var content by remember(note.id) { mutableStateOf(note.content) }
    var isChecklist by remember(note.id) { mutableStateOf(note.isChecklist) }
    var selectedColor by remember(note.id) { mutableStateOf(note.noteColor) }
    var isPinned by remember(note.id) { mutableStateOf(note.isPinned) }
    var showColorPalette by remember { mutableStateOf(false) }

    var nextRowKey by remember(note.id) { mutableStateOf(1000L) }
    val checklistRows = remember(note.id) {
        mutableStateListOf<EditableChecklistRow>().apply {
            if (noteDetails.checklistItems.isNotEmpty()) {
                noteDetails.checklistItems.forEachIndexed { idx, item ->
                    add(
                        EditableChecklistRow(
                            localKey = item.id.takeIf { it > 0L } ?: idx.toLong(),
                            text = item.text,
                            isChecked = item.isChecked
                        )
                    )
                }
            } else if (note.isChecklist) {
                add(EditableChecklistRow(localKey = 1L, text = "", isChecked = false))
            }
        }
    }

    fun buildCurrentNote(): NoteEntity = note.copy(
        title = title,
        content = content,
        isChecklist = isChecklist,
        colorKey = selectedColor.name,
        isPinned = isPinned
    )

    fun buildChecklistEntities(): List<NoteChecklistItemEntity> =
        checklistRows.mapIndexed { idx, row ->
            NoteChecklistItemEntity(
                noteId = note.id,
                text = row.text,
                isChecked = row.isChecked,
                position = idx
            )
        }

    fun toggleChecklistMode() {
        if (!isChecklist) {
            val lines = content.lines().filter { it.isNotBlank() }
            checklistRows.clear()
            if (lines.isEmpty()) {
                checklistRows.add(EditableChecklistRow(nextRowKey++, "", false))
            } else {
                lines.forEach { line ->
                    checklistRows.add(EditableChecklistRow(nextRowKey++, line.trim(), false))
                }
            }
            content = ""
            isChecklist = true
        } else {
            content = checklistRows
                .map { it.text.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
            checklistRows.clear()
            isChecklist = false
        }
        onSaveDraft(buildCurrentNote(), buildChecklistEntities())
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSaveDraft(buildCurrentNote(), buildChecklistEntities())
            onAddAttachment(note.id, uri)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSaveDraft(buildCurrentNote(), buildChecklistEntities())
            onAddAttachment(note.id, uri)
        }
    }

    BackHandler {
        onSaveAndClose(
            buildCurrentNote(),
            buildChecklistEntities(),
            noteDetails.attachments.isNotEmpty()
        )
    }

    val animatedBgColor by animateColorAsState(
        targetValue = noteTintColor(selectedColor),
        label = "note_editor_bg"
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = animatedBgColor,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = animatedBgColor
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onSaveAndClose(
                                buildCurrentNote(),
                                buildChecklistEntities(),
                                noteDetails.attachments.isNotEmpty()
                            )
                        },
                        modifier = Modifier.testTag("note_editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back_content_description)
                        )
                    }
                },
                title = {},
                actions = {
                    if (!note.isArchived) {
                        IconButton(
                            onClick = {
                                isPinned = !isPinned
                                onSaveDraft(buildCurrentNote(), buildChecklistEntities())
                            },
                            modifier = Modifier.testTag("note_editor_pin_button")
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = stringResource(R.string.note_pin_cd),
                                tint = if (isPinned) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onSaveDraft(buildCurrentNote(), buildChecklistEntities())
                            onArchiveToggle(note.id, !note.isArchived)
                        },
                        modifier = Modifier.testTag("note_editor_archive_button")
                    ) {
                        Icon(
                            imageVector = if (note.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (note.isArchived) {
                                stringResource(R.string.note_unarchive_cd)
                            } else {
                                stringResource(R.string.note_archive_cd)
                            },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onDelete(noteDetails) },
                        modifier = Modifier.testTag("note_editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.note_delete_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = animatedBgColor,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    AnimatedVisibility(visible = showColorPalette) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NoteColor.entries.forEach { color ->
                                val swatchColor = noteTintColor(color)
                                val isSelected = selectedColor == color
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.2.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            selectedColor = color
                                            onSaveDraft(buildCurrentNote(), buildChecklistEntities())
                                        }
                                        .testTag("note_color_${color.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("note_add_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = stringResource(R.string.action_add_photo),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.testTag("note_add_file_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = stringResource(R.string.action_attach_file),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { toggleChecklistMode() },
                            modifier = Modifier.testTag("note_toggle_checklist_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckBox,
                                contentDescription = stringResource(R.string.note_toggle_checklist_cd),
                                tint = if (isChecklist) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        IconButton(
                            onClick = { showColorPalette = !showColorPalette },
                            modifier = Modifier.testTag("note_palette_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = stringResource(R.string.note_color_cd),
                                tint = if (showColorPalette) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (noteDetails.attachments.isNotEmpty()) {
                    AttachmentsSection(
                        attachments = noteDetails.attachments,
                        onRemoveAttachment = onRemoveAttachment,
                        onOpenFailed = onAttachmentOpenFailed,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.note_title_placeholder),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    textStyle = MaterialTheme.typography.headlineSmall,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )

                if (!isChecklist) {
                    TextField(
                        value = content,
                        onValueChange = { content = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.note_body_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_body_input")
                    )
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    checklistRows.forEachIndexed { index, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    checklistRows[index] = row.copy(isChecked = !row.isChecked)
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (row.isChecked) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .border(
                                            width = 1.6.dp,
                                            color = if (row.isChecked) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (row.isChecked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            TextField(
                                value = row.text,
                                onValueChange = { newText ->
                                    checklistRows[index] = row.copy(text = newText)
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.note_checklist_item_placeholder),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    textDecoration = if (row.isChecked) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    },
                                    color = if (row.isChecked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                ),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences
                                ),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = {
                                    if (checklistRows.size > 1) {
                                        checklistRows.removeAt(index)
                                    } else {
                                        checklistRows[0] = row.copy(text = "", isChecked = false)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            checklistRows.add(
                                EditableChecklistRow(
                                    localKey = nextRowKey++,
                                    text = "",
                                    isChecked = false
                                )
                            )
                        },
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .testTag("note_add_checklist_item_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.note_add_list_item))
                    }
                }
            }
        }
    }
}
