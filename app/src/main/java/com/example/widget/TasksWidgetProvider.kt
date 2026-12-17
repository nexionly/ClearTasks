package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.ClearTasksDatabase
import com.example.data.TaskListEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TasksWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                updateWidgetsNow(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            TasksWidgetPrefs.clearWidget(context, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appContext = context.applicationContext

        when (intent.action) {
            ACTION_WIDGET_ITEM_CLICK -> {
                val itemAction = intent.getStringExtra(EXTRA_ITEM_ACTION)
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val listId = intent.getLongExtra(EXTRA_LIST_ID, TasksWidgetPrefs.LIST_ID_UNSET)

                if (itemAction == ITEM_ACTION_CHECK && taskId > 0L) {
                    val pendingResult = goAsync()
                    widgetScope.launch {
                        try {
                            val dao = ClearTasksDatabase.getInstance(appContext).taskDao()
                            dao.setTaskCompleted(
                                taskId = taskId,
                                completed = true,
                                completedAt = System.currentTimeMillis()
                            )
                            val manager = AppWidgetManager.getInstance(appContext)
                            val ids = manager.getAppWidgetIds(
                                android.content.ComponentName(appContext, TasksWidgetProvider::class.java)
                            )
                            updateWidgetsNow(appContext, manager, ids)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else if (itemAction == ITEM_ACTION_OPEN && taskId > 0L) {
                    val openIntent = Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(MainActivity.EXTRA_TASK_ID, taskId)
                        putExtra(MainActivity.EXTRA_LIST_ID, listId)
                    }
                    appContext.startActivity(openIntent)
                }
            }

            ACTION_SWITCH_LIST -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

                val pendingResult = goAsync()
                widgetScope.launch {
                    try {
                        val dao = ClearTasksDatabase.getInstance(appContext).taskDao()
                        var lists = dao.getTaskListsBlocking()
                        if (lists.isEmpty()) {
                            val id = dao.insertTaskList(
                                TaskListEntity(name = appContext.getString(R.string.default_list_name))
                            )
                            lists = listOf(
                                TaskListEntity(
                                    id = id,
                                    name = appContext.getString(R.string.default_list_name)
                                )
                            )
                        }

                        val cycleOrder = lists.map { it.id } + TasksWidgetPrefs.LIST_ID_STARRED
                        val currentId = TasksWidgetPrefs.getSelectedListId(appContext, appWidgetId)
                        val currentIdx = cycleOrder.indexOf(currentId)
                        val nextId = if (currentIdx < 0) {
                            cycleOrder.first()
                        } else {
                            cycleOrder[(currentIdx + 1) % cycleOrder.size]
                        }

                        TasksWidgetPrefs.setSelectedListId(appContext, appWidgetId, nextId)
                        val manager = AppWidgetManager.getInstance(appContext)
                        updateWidgetsNow(appContext, manager, intArrayOf(appWidgetId))
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_ITEM_CLICK = "com.example.widget.ACTION_WIDGET_ITEM_CLICK"
        const val ACTION_SWITCH_LIST = "com.example.widget.ACTION_SWITCH_LIST"
        const val EXTRA_ITEM_ACTION = "extra_item_action"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_LIST_ID = "extra_list_id"
        const val ITEM_ACTION_CHECK = "check"
        const val ITEM_ACTION_OPEN = "open"

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun updateWidgetsAsync(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            widgetScope.launch {
                updateWidgetsNow(context.applicationContext, appWidgetManager, appWidgetIds)
            }
        }

        suspend fun refreshAllWidgets(context: Context) {
            val appContext = context.applicationContext
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                val manager = AppWidgetManager.getInstance(appContext)
                val component = android.content.ComponentName(appContext, TasksWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    updateWidgetsNow(appContext, manager, ids)
                }
            }
        }

        private fun updateWidgetsNow(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val dao = ClearTasksDatabase.getInstance(context).taskDao()
            val lists = dao.getTaskListsBlocking()

            appWidgetIds.forEach { appWidgetId ->
                val storedListId = TasksWidgetPrefs.getSelectedListId(context, appWidgetId)
                val resolvedListId: Long
                val headerTitle: String

                if (storedListId == TasksWidgetPrefs.LIST_ID_STARRED) {
                    resolvedListId = TasksWidgetPrefs.LIST_ID_STARRED
                    headerTitle = context.getString(R.string.starred_tab_title)
                } else {
                    val matched = lists.firstOrNull { it.id == storedListId } ?: lists.firstOrNull()
                    if (matched != null) {
                        resolvedListId = matched.id
                        headerTitle = matched.name
                        if (storedListId != matched.id) {
                            TasksWidgetPrefs.setSelectedListId(context, appWidgetId, matched.id)
                        }
                    } else {
                        resolvedListId = TasksWidgetPrefs.LIST_ID_UNSET
                        headerTitle = context.getString(R.string.default_list_name)
                    }
                }

                val views = RemoteViews(context.packageName, R.layout.widget_tasks)
                views.setTextViewText(R.id.widget_list_title, headerTitle)

                // Clicking the title opens ClearTasks to the displayed list
                val openListIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_LIST_ID, resolvedListId)
                }
                val openListPendingIntent = PendingIntent.getActivity(
                    context,
                    appWidgetId * 10 + 1,
                    openListIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_list_title, openListPendingIntent)

                // Clicking '+' opens the floating translucent Quick-Add overlay without opening the full app
                val addTaskIntent = Intent(context, QuickAddWidgetActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    putExtra(QuickAddWidgetActivity.EXTRA_LIST_ID, resolvedListId)
                }
                val addTaskPendingIntent = PendingIntent.getActivity(
                    context,
                    appWidgetId * 10 + 2,
                    addTaskIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_add_button, addTaskPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_empty_view, addTaskPendingIntent)

                // Clicking the switch icon cycles lists on this widget
                val switchListIntent = Intent(context, TasksWidgetProvider::class.java).apply {
                    action = ACTION_SWITCH_LIST
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                val switchListPendingIntent = PendingIntent.getBroadcast(
                    context,
                    appWidgetId * 10 + 3,
                    switchListIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_switch_list_button, switchListPendingIntent)

                // Wire up RemoteViewsService for scrollable task items
                val serviceIntent = Intent(context, TasksWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                views.setRemoteAdapter(R.id.widget_task_list, serviceIntent)
                views.setEmptyView(R.id.widget_task_list, R.id.widget_empty_view)

                // Template PendingIntent for row check-off and open actions (explicit + mutable)
                val itemTemplateIntent = Intent(context, TasksWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_ITEM_CLICK
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }
                val itemTemplatePendingIntent = PendingIntent.getBroadcast(
                    context,
                    appWidgetId * 10 + 4,
                    itemTemplateIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
                )
                views.setPendingIntentTemplate(R.id.widget_task_list, itemTemplatePendingIntent)

                appWidgetManager.updateAppWidget(appWidgetId, views)
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_task_list)
            }
        }
    }
}
