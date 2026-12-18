package com.example.widget

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.R
import com.example.data.ClearTasksDatabase
import com.example.data.TaskRepository
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import com.example.ui.QuickAddRequest
import com.example.ui.QuickAddTaskSheet
import com.example.ui.theme.ClearTasksTheme
import kotlinx.coroutines.launch

class QuickAddWidgetActivity : ComponentActivity() {

    private var isSaving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        val appContext = applicationContext
        val database = ClearTasksDatabase.getInstance(appContext)
        val repository = TaskRepository(appContext, database.taskDao())
        val requestedListId = intent.getLongExtra(EXTRA_LIST_ID, TasksWidgetPrefs.LIST_ID_UNSET)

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

            ClearTasksTheme(
                darkTheme = useDarkTheme,
                themeStyle = themeStyle
            ) {
                val taskLists by repository.taskLists.collectAsStateWithLifecycle(initialValue = emptyList())
                var resolvedDefaultListId by remember { mutableStateOf<Long?>(null) }

                LaunchedEffect(Unit) {
                    val fallbackId = repository.ensureDefaultListExists(
                        getString(R.string.default_list_name)
                    )
                    resolvedDefaultListId = if (requestedListId > 0L) {
                        requestedListId
                    } else {
                        fallbackId
                    }
                }

                val activeListId = resolvedDefaultListId
                if (activeListId != null && taskLists.isNotEmpty()) {
                    val matchedListId = if (taskLists.any { it.id == activeListId }) {
                        activeListId
                    } else {
                        taskLists.first().id
                    }

                    QuickAddTaskSheet(
                        taskLists = taskLists,
                        request = QuickAddRequest(
                            defaultListId = matchedListId,
                            defaultStarred = requestedListId == TasksWidgetPrefs.LIST_ID_STARRED
                        ),
                        onSave = { listId, title, details, dueDateMillis, isStarred ->
                            if (isSaving) return@QuickAddTaskSheet
                            isSaving = true
                            lifecycleScope.launch {
                                repository.addTask(
                                    listId = listId,
                                    title = title,
                                    details = details,
                                    dueDateMillis = dueDateMillis,
                                    isStarred = isStarred
                                )
                                TasksWidgetProvider.refreshAllWidgets(appContext)
                                finish()
                            }
                        },
                        onDismiss = {
                            if (!isSaving) {
                                finish()
                            }
                        }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_LIST_ID = "extra_widget_quick_add_list_id"
    }
}
