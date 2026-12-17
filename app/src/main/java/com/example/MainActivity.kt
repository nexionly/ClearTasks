package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.ClearTasksDatabase
import com.example.data.TaskRepository
import com.example.ui.ClearTasksApp
import com.example.ui.TasksViewModel
import com.example.ui.theme.ClearTasksTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TasksViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = ClearTasksDatabase.getInstance(applicationContext)
        val repository = TaskRepository(applicationContext, database.taskDao())
        viewModel = ViewModelProvider(
            this,
            TasksViewModel.Factory(repository)
        )[TasksViewModel::class.java]

        if (savedInstanceState == null) {
            dispatchWidgetIntent(intent)
        }

        setContent {
            ClearTasksTheme {
                ClearTasksApp(viewModel = viewModel)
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
        val openQuickAdd = intent.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false)
        val hasListId = intent.hasExtra(EXTRA_LIST_ID)
        val listId = if (hasListId) intent.getLongExtra(EXTRA_LIST_ID, 0L) else null
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L).takeIf { it > 0L }

        if (openQuickAdd || hasListId || taskId != null) {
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
    }
}
