package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.MainActivity
import com.example.R
import com.example.data.ClearTasksDatabase
import com.example.data.NoteRepository
import com.example.data.NoteWithDetails
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import com.example.ui.theme.ClearTasksTheme
import com.example.ui.theme.noteTintColor
import kotlinx.coroutines.launch

class NotesWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isCommitting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge()

        val appContext = applicationContext
        val database = ClearTasksDatabase.getInstance(appContext)
        val noteRepository = NoteRepository(
            context = appContext,
            noteDao = database.noteDao(),
            attachmentDao = database.attachmentDao()
        )
        val initialConfig = NotesWidgetPrefs.getConfig(appContext, appWidgetId)

        setContent {
            val themeMode by ThemePreferences
                .observeThemeMode(appContext)
                .collectAsStateWithLifecycle()
            val themeStyle by ThemePreferences
                .observeThemeStyle(appContext)
                .collectAsStateWithLifecycle()
            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(useDarkTheme) {
                val barStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            ClearTasksTheme(
                darkTheme = useDarkTheme,
                themeStyle = themeStyle
            ) {
                val allNotes by noteRepository.allNotesWithDetails.collectAsStateWithLifecycle(
                    initialValue = emptyList()
                )
                val activeNotes = remember(allNotes) {
                    allNotes.filter { !it.note.isArchived }
                }

                NotesWidgetPickerScreen(
                    activeNotes = activeNotes,
                    currentConfig = initialConfig,
                    onSelectNote = { noteId ->
                        commitSelection(openCreatedNoteId = null) {
                            NotesWidgetPrefs.setSingleNote(appContext, appWidgetId, noteId)
                        }
                    },
                    onSelectListMode = { pinnedOnly ->
                        commitSelection(openCreatedNoteId = null) {
                            NotesWidgetPrefs.setListMode(appContext, appWidgetId, pinnedOnly)
                        }
                    },
                    onCreateAndSelectNote = {
                        if (isCommitting) return@NotesWidgetPickerScreen
                        isCommitting = true
                        lifecycleScope.launch {
                            val newNoteId = noteRepository.createNote(isChecklist = false)
                            NotesWidgetPrefs.setSingleNote(appContext, appWidgetId, newNoteId)
                            NotesWidgetProvider.refreshWidgetNow(appContext, appWidgetId)
                            setResult(
                                RESULT_OK,
                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            )
                            val openIntent = Intent(appContext, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(MainActivity.EXTRA_OPEN_NOTES_WORKSPACE, true)
                                putExtra(MainActivity.EXTRA_NOTE_ID, newNoteId)
                            }
                            startActivity(openIntent)
                            finish()
                        }
                    },
                    onClose = { finish() }
                )
            }
        }
    }

    private fun commitSelection(
        openCreatedNoteId: Long?,
        saveAction: () -> Unit
    ) {
        if (isCommitting) return
        isCommitting = true
        val appContext = applicationContext
        lifecycleScope.launch {
            saveAction()
            NotesWidgetProvider.refreshWidgetNow(appContext, appWidgetId)
            val resultIntent = Intent().apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            setResult(RESULT_OK, resultIntent)
            if (openCreatedNoteId != null) {
                val openIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_OPEN_NOTES_WORKSPACE, true)
                    putExtra(MainActivity.EXTRA_NOTE_ID, openCreatedNoteId)
                }
                startActivity(openIntent)
            }
            finish()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotesWidgetPickerScreen(
    activeNotes: List<NoteWithDetails>,
    currentConfig: NotesWidgetConfig,
    onSelectNote: (Long) -> Unit,
    onSelectListMode: (Boolean) -> Unit,
    onCreateAndSelectNote: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val filteredNotes = remember(activeNotes, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            activeNotes
        } else {
            activeNotes.filter { details ->
                details.note.title.contains(trimmed, ignoreCase = true) ||
                    details.note.content.contains(trimmed, ignoreCase = true) ||
                    details.checklistItems.any { it.text.contains(trimmed, ignoreCase = true) }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.widget_notes_configure_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("notes_widget_config_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 4.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "subtitle") {
                    Text(
                        text = stringResource(R.string.widget_notes_configure_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (activeNotes.size >= 4) {
                    item(key = "search_bar") {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            placeholder = {
                                Text(text = stringResource(R.string.widget_notes_search_hint))
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.action_clear_date),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notes_widget_config_search")
                        )
                    }
                }

                item(key = "section_single") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.widget_notes_section_single),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (activeNotes.isEmpty()) {
                    item(key = "empty_notes_card") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.widget_notes_no_notes_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.widget_notes_no_notes_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onCreateAndSelectNote,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("notes_widget_create_note_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.widget_notes_create_and_select))
                                }
                            }
                        }
                    }
                } else if (filteredNotes.isEmpty()) {
                    item(key = "no_search_matches") {
                        Text(
                            text = stringResource(R.string.search_empty_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(
                        items = filteredNotes,
                        key = { "pick_note_${it.note.id}" }
                    ) { details ->
                        val isSelected = currentConfig.mode == NotesWidgetMode.SINGLE_NOTE &&
                            currentConfig.noteId == details.note.id
                        SelectableNoteCard(
                            details = details,
                            selected = isSelected,
                            onClick = { onSelectNote(details.note.id) },
                            modifier = Modifier.testTag("notes_widget_pick_note_${details.note.id}")
                        )
                    }
                }

                item(key = "section_collections") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.widget_notes_section_list),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item(key = "mode_all") {
                    CollectionOptionCard(
                        icon = Icons.Rounded.StickyNote2,
                        title = stringResource(R.string.widget_notes_mode_all_title),
                        subtitle = stringResource(R.string.widget_notes_mode_all_subtitle),
                        selected = currentConfig.mode == NotesWidgetMode.ALL_NOTES,
                        onClick = { onSelectListMode(false) },
                        modifier = Modifier.testTag("notes_widget_mode_all")
                    )
                }

                item(key = "mode_pinned") {
                    CollectionOptionCard(
                        icon = Icons.Rounded.PushPin,
                        title = stringResource(R.string.widget_notes_mode_pinned_title),
                        subtitle = stringResource(R.string.widget_notes_mode_pinned_subtitle),
                        selected = currentConfig.mode == NotesWidgetMode.PINNED_NOTES,
                        onClick = { onSelectListMode(true) },
                        modifier = Modifier.testTag("notes_widget_mode_pinned")
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableNoteCard(
    details: NoteWithDetails,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val note = details.note
    val cardColor = noteTintColor(note.noteColor)
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val titleText = note.title.ifBlank {
        if (note.isChecklist) {
            details.checklistItems.firstOrNull()?.text
                ?: stringResource(R.string.widget_single_untitled)
        } else {
            note.content.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }
                ?: details.attachments.firstOrNull()?.displayName
                ?: stringResource(R.string.widget_single_untitled)
        }
    }

    val previewText = remember(details) {
        if (note.isChecklist) {
            details.checklistItems.take(3).joinToString("  •  ") { item ->
                val mark = if (item.isChecked) "\u2611" else "\u2610"
                "$mark ${item.text}"
            }
        } else {
            note.content.trim()
        }
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = cardColor,
        border = border,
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
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                if (previewText.isNotBlank() && previewText != titleText) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val hasChecklistMeta = note.isChecklist && details.checklistItems.isNotEmpty()
                val hasAttachments = details.attachments.isNotEmpty()
                if (hasChecklistMeta || hasAttachments) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (hasChecklistMeta) {
                            val checkedCount = details.checklistItems.count { it.isChecked }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckBox,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.widget_notes_checklist_count_format,
                                        checkedCount,
                                        details.checklistItems.size
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (hasAttachments) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.widget_note_attachments_format,
                                        details.attachments.size
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (selected) {
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = border,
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
                        .size(20.dp)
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
            if (selected) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
