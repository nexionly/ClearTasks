package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppThemeStyle
import com.example.data.AttachmentEntity
import com.example.data.DataTransferManager
import com.example.data.ExportRequest
import com.example.data.ParsedImportBundle
import com.example.data.SwipeAction
import com.example.data.SwipeSettings
import com.example.data.TaskEntity
import com.example.data.ThemeMode
import com.example.widget.NotesWidgetUpdater
import com.example.widget.TasksWidgetUpdater
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppWorkspace {
    TASKS,
    NOTES
}

private data class CreateExportFileSpec(
    val fileName: String,
    val mimeType: String
)

private class CreateExportDocumentContract : ActivityResultContract<CreateExportFileSpec, Uri?>() {
    override fun createIntent(context: Context, input: CreateExportFileSpec): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.mimeType
            putExtra(Intent.EXTRA_TITLE, input.fileName)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}

@Composable
fun ClearTasksApp(
    viewModel: TasksViewModel,
    notesViewModel: NotesViewModel,
    dataTransferManager: DataTransferManager,
    themeMode: ThemeMode,
    themeStyle: AppThemeStyle,
    isDarkTheme: Boolean,
    swipeSettings: SwipeSettings,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectSwipeRight: (SwipeAction) -> Unit,
    onSelectSwipeLeft: (SwipeAction) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val notesUiState by notesViewModel.uiState.collectAsStateWithLifecycle()
    val openNotesWorkspacePending by notesViewModel.openNotesWorkspacePending.collectAsStateWithLifecycle()
    val taskAttachments by notesViewModel.taskAttachments.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var workspace by rememberSaveable { mutableStateOf(AppWorkspace.TASKS) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var showRenameListDialog by remember { mutableStateOf(false) }
    var showDeleteListDialog by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var exportSingleListId by remember { mutableStateOf<Long?>(null) }
    var exportSingleListName by remember { mutableStateOf<String?>(null) }
    var pendingSaveExportRequest by remember { mutableStateOf<ExportRequest?>(null) }
    var pendingImportBundle by remember { mutableStateOf<ParsedImportBundle?>(null) }
    var isTransferBusy by remember { mutableStateOf(false) }

    val taskCompletedMsg = stringResource(R.string.snackbar_task_completed)
    val taskDeletedMsg = stringResource(R.string.snackbar_task_deleted)
    val completedClearedMsg = stringResource(R.string.snackbar_completed_cleared)
    val noteArchivedMsg = stringResource(R.string.snackbar_note_archived)
    val noteDeletedMsg = stringResource(R.string.snackbar_note_deleted)
    val attachmentOpenErrorMsg = stringResource(R.string.snackbar_attachment_open_error)
    val undoLabel = stringResource(R.string.action_undo)
    val pinRequestedMsg = stringResource(R.string.snackbar_widget_pin_requested)
    val pinManualMsg = stringResource(R.string.snackbar_widget_pin_manual)
    val shareChooserTitle = stringResource(R.string.share_chooser_title)
    val exportFailedMsg = stringResource(R.string.snackbar_export_failed)

    val createExportFileLauncher = rememberLauncherForActivityResult(
        contract = CreateExportDocumentContract()
    ) { uri ->
        val req = pendingSaveExportRequest
        pendingSaveExportRequest = null
        if (uri != null && req != null) {
            isTransferBusy = true
            scope.launch {
                val res = dataTransferManager.exportToUri(uri, req)
                isTransferBusy = false
                showExportSheet = false
                val message = res.fold(
                    onSuccess = { stats ->
                        context.getString(R.string.snackbar_export_success, stats.fileName)
                    },
                    onFailure = { exportFailedMsg }
                )
                snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
            }
        }
    }

    val openImportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isTransferBusy = true
            scope.launch {
                val res = dataTransferManager.inspectImportUri(uri)
                isTransferBusy = false
                res.fold(
                    onSuccess = { bundle ->
                        pendingImportBundle = bundle
                    },
                    onFailure = { err ->
                        val reason = err.message ?: "Unsupported file"
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.snackbar_import_failed, reason),
                            duration = SnackbarDuration.Long
                        )
                    }
                )
            }
        }
    }

    val todayFormatted = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }

    LaunchedEffect(uiState.quickAddRequest, uiState.editingTask) {
        if (uiState.quickAddRequest != null || uiState.editingTask != null) {
            showGlobalSearch = false
            workspace = AppWorkspace.TASKS
        }
    }

    LaunchedEffect(openNotesWorkspacePending, notesUiState.editingNote) {
        if (openNotesWorkspacePending || notesUiState.editingNote != null) {
            showGlobalSearch = false
            workspace = AppWorkspace.NOTES
            if (openNotesWorkspacePending) {
                notesViewModel.consumeOpenNotesWorkspace()
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            when (message) {
                is SnackbarMessage.TaskCompleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = taskCompletedMsg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoTaskCompleted(message.taskId)
                    }
                }
                is SnackbarMessage.TaskDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = taskDeletedMsg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreDeletedTask(message.task)
                    }
                }
                SnackbarMessage.CompletedCleared -> {
                    snackbarHostState.showSnackbar(
                        message = completedClearedMsg,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    LaunchedEffect(notesViewModel) {
        notesViewModel.snackbarMessages.collect { message ->
            when (message) {
                is NoteSnackbarMessage.NoteArchived -> {
                    val result = snackbarHostState.showSnackbar(
                        message = noteArchivedMsg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        notesViewModel.undoArchive(message.noteId)
                    }
                }
                is NoteSnackbarMessage.NoteDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = noteDeletedMsg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        notesViewModel.restoreDeletedNote(message.details)
                    }
                }
                NoteSnackbarMessage.AttachmentOpenError -> {
                    snackbarHostState.showSnackbar(
                        message = attachmentOpenErrorMsg,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    fun deleteTaskWithCleanup(task: TaskEntity) {
        notesViewModel.deleteAttachmentsForTask(task.id)
        viewModel.deleteTask(task)
    }

    fun requestPinWidget() {
        val requested = TasksWidgetUpdater.requestPinWidget(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                message = if (requested) pinRequestedMsg else pinManualMsg,
                duration = SnackbarDuration.Long
            )
        }
    }

    fun requestPinNotesWidget() {
        val requested = NotesWidgetUpdater.requestPinWidget(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                message = if (requested) pinRequestedMsg else pinManualMsg,
                duration = SnackbarDuration.Long
            )
        }
    }

    val editingTask = uiState.editingTask
    if (editingTask != null) {
        TaskDetailScreen(
            task = editingTask,
            taskLists = uiState.taskLists,
            attachments = taskAttachments[editingTask.id].orEmpty(),
            onUpdateTask = viewModel::updateTask,
            onToggleComplete = viewModel::toggleTaskCompleted,
            onDeleteTask = ::deleteTaskWithCleanup,
            onAddAttachment = notesViewModel::addTaskAttachment,
            onRemoveAttachment = notesViewModel::removeAttachment,
            onAttachmentOpenFailed = notesViewModel::notifyAttachmentOpenFailed,
            onBack = viewModel::closeTaskDetail
        )
        return
    }

    val editingNote = notesUiState.editingNote
    if (editingNote != null) {
        NoteEditorScreen(
            noteDetails = editingNote,
            onSaveAndClose = notesViewModel::saveAndCloseNote,
            onSaveDraft = notesViewModel::saveNoteDraft,
            onArchiveToggle = notesViewModel::toggleNoteArchived,
            onDelete = notesViewModel::deleteNote,
            onAddAttachment = notesViewModel::addNoteAttachment,
            onRemoveAttachment = notesViewModel::removeAttachment,
            onAttachmentOpenFailed = notesViewModel::notifyAttachmentOpenFailed
        )
        return
    }

    if (showGlobalSearch) {
        GlobalSearchScreen(
            allTasks = uiState.allTasks,
            listNameById = uiState.listNameById,
            taskAttachments = taskAttachments,
            allNotes = notesUiState.allNotes,
            onOpenTask = { taskId ->
                showGlobalSearch = false
                workspace = AppWorkspace.TASKS
                viewModel.openTaskDetail(taskId)
            },
            onOpenNote = { noteId ->
                showGlobalSearch = false
                workspace = AppWorkspace.NOTES
                notesViewModel.openNote(noteId)
            },
            onClose = { showGlobalSearch = false }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    NavigationRailItem(
                        selected = workspace == AppWorkspace.TASKS,
                        onClick = { workspace = AppWorkspace.TASKS },
                        icon = {
                            Icon(
                                imageVector = if (workspace == AppWorkspace.TASKS) {
                                    Icons.Rounded.TaskAlt
                                } else {
                                    Icons.Outlined.TaskAlt
                                },
                                contentDescription = stringResource(R.string.workspace_tasks)
                            )
                        },
                        label = { Text(stringResource(R.string.workspace_tasks)) },
                        modifier = Modifier.testTag("nav_workspace_tasks")
                    )
                    NavigationRailItem(
                        selected = workspace == AppWorkspace.NOTES,
                        onClick = { workspace = AppWorkspace.NOTES },
                        icon = {
                            Icon(
                                imageVector = if (workspace == AppWorkspace.NOTES) {
                                    Icons.Rounded.StickyNote2
                                } else {
                                    Icons.Outlined.StickyNote2
                                },
                                contentDescription = stringResource(R.string.workspace_notes)
                            )
                        },
                        label = { Text(stringResource(R.string.workspace_notes)) },
                        modifier = Modifier.testTag("nav_workspace_notes")
                    )
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        // Editorial left-aligned header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = todayFormatted,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier.testTag("global_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.search_content_description),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            IconButton(
                                onClick = { showSettingsSheet = true },
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.settings_content_description),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Sculpted pill-based list switcher (Tasks workspace only)
                        if (workspace == AppWorkspace.TASKS && uiState.taskLists.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "pill_starred") {
                            val selected = uiState.selectedTab is SelectedTab.Starred
                            ListPillItem(
                                label = stringResource(R.string.starred_tab_title),
                                selected = selected,
                                isStarredPill = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (selected) {
                                            Icons.Rounded.Star
                                        } else {
                                            Icons.Rounded.StarOutline
                                        },
                                        contentDescription = null,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.onTertiary
                                        } else {
                                            MaterialTheme.colorScheme.tertiary
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = { viewModel.selectTab(SelectedTab.Starred) },
                                modifier = Modifier.testTag("tab_starred")
                            )
                        }

                        items(
                            items = uiState.taskLists,
                            key = { "pill_list_${it.id}" }
                        ) { list ->
                            val selected = (uiState.selectedTab as? SelectedTab.UserList)?.listId == list.id
                            ListPillItem(
                                label = list.name,
                                selected = selected,
                                isStarredPill = false,
                                leadingIcon = null,
                                onClick = { viewModel.selectTab(SelectedTab.UserList(list.id)) },
                                modifier = Modifier.testTag("tab_list_${list.id}")
                            )
                        }

                        item(key = "pill_new_list") {
                            Surface(
                                onClick = { showCreateListDialog = true },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tab_new_list")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.new_list_tab),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!useNavigationRail) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    NavigationBarItem(
                        selected = workspace == AppWorkspace.TASKS,
                        onClick = { workspace = AppWorkspace.TASKS },
                        icon = {
                            Icon(
                                imageVector = if (workspace == AppWorkspace.TASKS) {
                                    Icons.Rounded.TaskAlt
                                } else {
                                    Icons.Outlined.TaskAlt
                                },
                                contentDescription = stringResource(R.string.workspace_tasks)
                            )
                        },
                        label = { Text(stringResource(R.string.workspace_tasks)) },
                        modifier = Modifier.testTag("nav_workspace_tasks")
                    )
                    NavigationBarItem(
                        selected = workspace == AppWorkspace.NOTES,
                        onClick = { workspace = AppWorkspace.NOTES },
                        icon = {
                            Icon(
                                imageVector = if (workspace == AppWorkspace.NOTES) {
                                    Icons.Rounded.StickyNote2
                                } else {
                                    Icons.Outlined.StickyNote2
                                },
                                contentDescription = stringResource(R.string.workspace_notes)
                            )
                        },
                        label = { Text(stringResource(R.string.workspace_notes)) },
                        modifier = Modifier.testTag("nav_workspace_notes")
                    )
                }
            }
        },
        floatingActionButton = {
            if (workspace == AppWorkspace.TASKS) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.openQuickAdd() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(20.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add_task_content_description),
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.new_task_placeholder),
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    modifier = Modifier.testTag("add_task_fab")
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { notesViewModel.createAndOpenNote(isChecklist = true) },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_checklist_note_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckBox,
                            contentDescription = stringResource(R.string.new_checklist_cd),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    ExtendedFloatingActionButton(
                        onClick = { notesViewModel.createAndOpenNote(isChecklist = false) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(20.dp),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.new_note_label),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.new_note_label),
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("add_note_fab")
                    )
                }
            }
        }
    ) { innerPadding ->
        if (workspace == AppWorkspace.NOTES) {
            NotesWorkspaceContent(
                uiState = notesUiState,
                onSelectArchivedFilter = notesViewModel::setShowArchived,
                onOpenNote = notesViewModel::openNote,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 8.dp,
                        bottom = 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "list_section_header") {
                        ListSectionHeader(
                            title = if (uiState.selectedTab is SelectedTab.Starred) {
                                stringResource(R.string.starred_tab_title)
                            } else {
                                uiState.currentList?.name ?: stringResource(R.string.default_list_name)
                            },
                            activeCount = uiState.activeTasks.size,
                            isUserList = uiState.currentList != null,
                            onSortClick = { showSortSheet = true },
                            onMoreClick = { showOptionsSheet = true }
                        )
                    }

                    if (uiState.activeTasks.isEmpty()) {
                        item(key = "empty_tasks_card") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                EmptyTasksView(
                                    isStarredTab = uiState.selectedTab is SelectedTab.Starred,
                                    hasCompletedTasks = uiState.completedTasks.isNotEmpty()
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.activeTasks,
                            key = { "active_${it.id}" }
                        ) { task ->
                            SwipeableTaskRow(
                                task = task,
                                listLabel = if (uiState.selectedTab is SelectedTab.Starred) {
                                    uiState.listNameById[task.listId]
                                } else {
                                    null
                                },
                                swipeRightAction = swipeSettings.swipeRightAction,
                                swipeLeftAction = swipeSettings.swipeLeftAction,
                                onToggleComplete = { viewModel.toggleTaskCompleted(task) },
                                onToggleStar = { viewModel.toggleTaskStarred(task) },
                                onDelete = { deleteTaskWithCleanup(task) },
                                onClick = { viewModel.openTaskDetail(task.id) },
                                elevatedCard = true,
                                attachmentCount = taskAttachments[task.id]?.size ?: 0,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    if (uiState.completedTasks.isNotEmpty()) {
                        item(key = "completed_tasks_card") {
                            Spacer(modifier = Modifier.height(6.dp))
                            CompletedTasksCard(
                                completedTasks = uiState.completedTasks,
                                expanded = uiState.isCompletedExpanded,
                                listNameById = if (uiState.selectedTab is SelectedTab.Starred) {
                                    uiState.listNameById
                                } else {
                                    emptyMap()
                                },
                                taskAttachments = taskAttachments,
                                swipeSettings = swipeSettings,
                                onToggleExpand = viewModel::toggleCompletedSection,
                                onToggleComplete = viewModel::toggleTaskCompleted,
                                onDeleteTask = ::deleteTaskWithCleanup,
                                onTaskClick = { viewModel.openTaskDetail(it.id) }
                            )
                        }
                    }
                }
            }
        }
    }
        }
    }

    val quickAdd = uiState.quickAddRequest
    if (quickAdd != null) {
        QuickAddTaskSheet(
            taskLists = uiState.taskLists,
            request = quickAdd,
            onSave = { listId, title, details, dueDateMillis, isStarred ->
                viewModel.addTask(listId, title, details, dueDateMillis, isStarred)
            },
            onDismiss = viewModel::dismissQuickAdd
        )
    }

    if (showCreateListDialog) {
        CreateOrRenameListDialog(
            title = stringResource(R.string.dialog_create_list_title),
            initialName = "",
            onDismiss = { showCreateListDialog = false },
            onConfirm = { name ->
                viewModel.createList(name)
                showCreateListDialog = false
            }
        )
    }

    if (showRenameListDialog && uiState.currentList != null) {
        CreateOrRenameListDialog(
            title = stringResource(R.string.dialog_rename_list_title),
            initialName = uiState.currentList!!.name,
            onDismiss = { showRenameListDialog = false },
            onConfirm = { newName ->
                viewModel.renameCurrentList(newName)
                showRenameListDialog = false
            }
        )
    }

    if (showDeleteListDialog && uiState.currentList != null) {
        DeleteListConfirmDialog(
            listName = uiState.currentList!!.name,
            onDismiss = { showDeleteListDialog = false },
            onConfirm = {
                viewModel.deleteCurrentList()
                showDeleteListDialog = false
            }
        )
    }

    if (showSortSheet && uiState.currentList != null) {
        SortOrderBottomSheet(
            currentSortOrder = uiState.currentList!!.sortOrderEnum,
            onSelectSortOrder = { order ->
                viewModel.updateCurrentListSortOrder(order)
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showOptionsSheet && uiState.currentList != null) {
        val currentList = uiState.currentList!!
        ListOptionsBottomSheet(
            canDeleteList = uiState.canDeleteCurrentList,
            hasCompletedTasks = uiState.completedTasks.isNotEmpty(),
            onRenameList = {
                showOptionsSheet = false
                showRenameListDialog = true
            },
            onExportList = {
                showOptionsSheet = false
                exportSingleListId = currentList.id
                exportSingleListName = currentList.name
                showExportSheet = true
            },
            onDeleteList = {
                showOptionsSheet = false
                showDeleteListDialog = true
            },
            onDeleteCompleted = {
                showOptionsSheet = false
                viewModel.deleteCompletedInCurrentList()
            },
            onDismiss = { showOptionsSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            currentThemeMode = themeMode,
            currentThemeStyle = themeStyle,
            isDarkTheme = isDarkTheme,
            swipeSettings = swipeSettings,
            onSelectThemeMode = onSelectThemeMode,
            onSelectThemeStyle = onSelectThemeStyle,
            onSelectSwipeRight = onSelectSwipeRight,
            onSelectSwipeLeft = onSelectSwipeLeft,
            onExportDataClick = {
                showSettingsSheet = false
                exportSingleListId = null
                exportSingleListName = null
                showExportSheet = true
            },
            onImportDataClick = {
                showSettingsSheet = false
                openImportFileLauncher.launch(arrayOf("*/*"))
            },
            onAddWidgetClick = {
                showSettingsSheet = false
                requestPinWidget()
            },
            onAddNotesWidgetClick = {
                showSettingsSheet = false
                requestPinNotesWidget()
            },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showExportSheet) {
        val singleTasks = remember(exportSingleListId, uiState.allTasks) {
            exportSingleListId?.let { listId ->
                uiState.allTasks.filter { it.listId == listId }
            }.orEmpty()
        }
        val singleAttCount = remember(singleTasks, taskAttachments) {
            singleTasks.sumOf { taskAttachments[it.id]?.size ?: 0 }
        }
        ExportBottomSheet(
            singleListId = exportSingleListId,
            singleListName = exportSingleListName,
            singleListTaskCount = singleTasks.size,
            singleListAttachmentCount = singleAttCount,
            totalListCount = uiState.taskLists.size,
            totalTaskCount = uiState.allTasks.size,
            totalNoteCount = notesUiState.allNotes.size,
            isBusy = isTransferBusy,
            onSaveToFile = { request ->
                pendingSaveExportRequest = request
                val fileName = dataTransferManager.buildSuggestedFileName(request)
                createExportFileLauncher.launch(
                    CreateExportFileSpec(fileName = fileName, mimeType = request.format.mimeType)
                )
            },
            onShareFile = { request ->
                isTransferBusy = true
                scope.launch {
                    val res = dataTransferManager.exportToShareableFile(request)
                    isTransferBusy = false
                    showExportSheet = false
                    res.fold(
                        onSuccess = { (file, _) ->
                            val launched = dataTransferManager.launchShareIntent(
                                activityContext = context,
                                file = file,
                                mimeType = request.format.mimeType,
                                title = shareChooserTitle
                            )
                            if (!launched) {
                                snackbarHostState.showSnackbar(
                                    message = exportFailedMsg,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        onFailure = {
                            snackbarHostState.showSnackbar(
                                message = exportFailedMsg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    )
                }
            },
            onDismiss = { showExportSheet = false }
        )
    }

    val importBundle = pendingImportBundle
    if (importBundle != null) {
        ImportConfirmationSheet(
            bundle = importBundle,
            isBusy = isTransferBusy,
            onConfirmImport = { strategy, importTasks, importNotes ->
                isTransferBusy = true
                scope.launch {
                    val res = dataTransferManager.executeImport(
                        bundle = importBundle,
                        strategy = strategy,
                        importTasks = importTasks,
                        importNotes = importNotes
                    )
                    isTransferBusy = false
                    pendingImportBundle = null
                    val message = res.fold(
                        onSuccess = { summary ->
                            if (summary.skippedDuplicates > 0) {
                                context.getString(
                                    R.string.snackbar_import_success_with_skipped,
                                    summary.tasksImported,
                                    summary.notesImported,
                                    summary.skippedDuplicates
                                )
                            } else {
                                context.getString(
                                    R.string.snackbar_import_success,
                                    summary.tasksImported,
                                    summary.notesImported
                                )
                            }
                        },
                        onFailure = { err ->
                            context.getString(
                                R.string.snackbar_import_failed,
                                err.message ?: "Error"
                            )
                        }
                    )
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Long
                    )
                }
            },
            onDismiss = {
                dataTransferManager.cleanupBundle(importBundle)
                pendingImportBundle = null
            }
        )
    }
}

@Composable
private fun ListPillItem(
    label: String,
    selected: Boolean,
    isStarredPill: Boolean,
    leadingIcon: (@Composable () -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        selected && isStarredPill -> MaterialTheme.colorScheme.tertiary
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        selected && isStarredPill -> MaterialTheme.colorScheme.onTertiary
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = if (selected) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = border,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ListSectionHeader(
    title: String,
    activeCount: Int,
    isUserList: Boolean,
    onSortClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 0.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (activeCount > 0) {
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = activeCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
        if (isUserList) {
            IconButton(
                onClick = onSortClick,
                modifier = Modifier.testTag("sort_tasks_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.sort_tasks_content_description),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("list_options_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.list_options_content_description),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyTasksView(
    isStarredTab: Boolean,
    hasCompletedTasks: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(
                id = if (isStarredTab) {
                    R.drawable.img_starred_empty_amber_1797513444911
                } else {
                    R.drawable.img_tasks_empty_sage_1797513444784
                }
            ),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(210.dp)
                .height(158.dp)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = when {
                isStarredTab -> stringResource(R.string.empty_starred_title)
                hasCompletedTasks -> stringResource(R.string.empty_all_done_title)
                else -> stringResource(R.string.empty_list_title)
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                isStarredTab -> stringResource(R.string.empty_starred_subtitle)
                hasCompletedTasks -> stringResource(R.string.empty_all_done_subtitle)
                else -> stringResource(R.string.empty_list_subtitle)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompletedTasksCard(
    completedTasks: List<TaskEntity>,
    expanded: Boolean,
    listNameById: Map<Long, String>,
    taskAttachments: Map<Long, List<AttachmentEntity>>,
    swipeSettings: SwipeSettings,
    onToggleExpand: () -> Unit,
    onToggleComplete: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onTaskClick: (TaskEntity) -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "completed_chevron"
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("completed_section_header"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.completed_section_format, completedTasks.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    completedTasks.forEach { task ->
                        key(task.id) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            SwipeableTaskRow(
                                task = task,
                                listLabel = listNameById[task.listId],
                                swipeRightAction = swipeSettings.swipeRightAction,
                                swipeLeftAction = swipeSettings.swipeLeftAction,
                                onToggleComplete = { onToggleComplete(task) },
                                onToggleStar = {},
                                onDelete = { onDeleteTask(task) },
                                onClick = { onTaskClick(task) },
                                elevatedCard = false,
                                attachmentCount = taskAttachments[task.id]?.size ?: 0
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
