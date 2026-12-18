package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ClearTasksDatabase
import com.example.data.DataTransferManager
import com.example.data.NoteRepository
import com.example.data.TaskRepository
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import com.example.ui.ClearTasksApp
import com.example.ui.NotesViewModel
import com.example.ui.TasksViewModel
import com.example.ui.theme.ClearTasksTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TasksViewModel
    private lateinit var notesViewModel: NotesViewModel
    private lateinit var dataTransferManager: DataTransferManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = ClearTasksDatabase.getInstance(applicationContext)
        dataTransferManager = DataTransferManager(applicationContext, database)
        val repository = TaskRepository(applicationContext, database.taskDao())
        val noteRepository = NoteRepository(
            context = applicationContext,
            noteDao = database.noteDao(),
            attachmentDao = database.attachmentDao()
        )
        viewModel = ViewModelProvider(
            this,
            TasksViewModel.Factory(repository)
        )[TasksViewModel::class.java]
        notesViewModel = ViewModelProvider(
            this,
            NotesViewModel.Factory(noteRepository)
        )[NotesViewModel::class.java]

        if (savedInstanceState == null) {
            dispatchWidgetIntent(intent)
        }

        setContent {
            val themeMode by ThemePreferences
                .observeThemeMode(applicationContext)
                .collectAsStateWithLifecycle()
            val themeStyle by ThemePreferences
                .observeThemeStyle(applicationContext)
                .collectAsStateWithLifecycle()
            val swipeSettings by ThemePreferences
                .observeSwipeSettings(applicationContext)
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
                ClearTasksApp(
                    viewModel = viewModel,
                    notesViewModel = notesViewModel,
                    dataTransferManager = dataTransferManager,
                    themeMode = themeMode,
                    themeStyle = themeStyle,
                    isDarkTheme = useDarkTheme,
                    swipeSettings = swipeSettings,
                    onSelectThemeMode = { mode ->
                        ThemePreferences.setThemeMode(applicationContext, mode)
                    },
                    onSelectThemeStyle = { style ->
                        ThemePreferences.setThemeStyle(applicationContext, style)
                    },
                    onSelectSwipeRight = { action ->
                        ThemePreferences.setSwipeRightAction(applicationContext, action)
                    },
                    onSelectSwipeLeft = { action ->
                        ThemePreferences.setSwipeLeftAction(applicationContext, action)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchWidgetIntent(intent)
    }

    private fun dispatchWidgetIntent(intent: Intent?) {
        if (intent == null) return

        val openNotesWorkspace = intent.getBooleanExtra(EXTRA_OPEN_NOTES_WORKSPACE, false)
        val createNote = intent.getBooleanExtra(EXTRA_CREATE_NOTE, false)
        val noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1L).takeIf { it > 0L }

        if (openNotesWorkspace || createNote || noteId != null) {
            viewModel.closeTaskDetail()
            viewModel.dismissQuickAdd()
            notesViewModel.handleWidgetLaunch(
                openNotesWorkspace = openNotesWorkspace,
                createNote = createNote,
                noteId = noteId
            )
            return
        }

        val openQuickAdd = intent.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false)
        val hasListId = intent.hasExtra(EXTRA_LIST_ID)
        val listId = if (hasListId) intent.getLongExtra(EXTRA_LIST_ID, 0L) else null
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L).takeIf { it > 0L }

        if (openQuickAdd || hasListId || taskId != null) {
            notesViewModel.closeNoteEditor()
            viewModel.handleWidgetLaunch(
                openQuickAdd = openQuickAdd,
                listId = listId,
                taskId = taskId
            )
        }
    }

    companion object {
        const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"
        const val EXTRA_LIST_ID = "extra_list_id"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_OPEN_NOTES_WORKSPACE = "extra_open_notes_workspace"
        const val EXTRA_CREATE_NOTE = "extra_create_note"
        const val EXTRA_NOTE_ID = "extra_note_id"
    }
}
