package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ClearTasksDatabase
import com.example.data.TaskDateUtils
import com.example.data.TaskEntity
import com.example.data.TaskSortOrder

class TasksWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return TasksRemoteViewsFactory(applicationContext, appWidgetId)
    }
}

private class TasksRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<TaskEntity> = emptyList()

    override fun onCreate() {
        // Initial load happens in onDataSetChanged
    }

    override fun onDataSetChanged() {
        val dao = ClearTasksDatabase.getInstance(context).taskDao()
        val selectedListId = TasksWidgetPrefs.getSelectedListId(context, appWidgetId)

        tasks = if (selectedListId == TasksWidgetPrefs.LIST_ID_STARRED) {
            dao.getActiveStarredTasksBlocking()
        } else {
            val lists = dao.getTaskListsBlocking()
            val targetList = lists.firstOrNull { it.id == selectedListId } ?: lists.firstOrNull()
            if (targetList == null) {
                emptyList()
            } else {
                val raw = dao.getActiveTasksForListBlocking(targetList.id)
                when (targetList.sortOrderEnum) {
                    TaskSortOrder.MY_ORDER -> raw.sortedByDescending { it.createdAt }
                    TaskSortOrder.DATE -> raw.sortedWith(
                        compareBy<TaskEntity> { it.dueDateMillis == null }
                            .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                            .thenByDescending { it.createdAt }
                    )
                    TaskSortOrder.STARRED -> raw.sortedWith(
                        compareByDescending<TaskEntity> { it.isStarred }
                            .thenByDescending { it.starredAt ?: 0L }
                            .thenByDescending { it.createdAt }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        tasks = emptyList()
    }

    override fun getCount(): Int = tasks.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_task_item)
        if (position !in tasks.indices) return views

        val task = tasks[position]
        views.setTextViewText(R.id.widget_item_title, task.title)

        val dueDate = task.dueDateMillis
        if (dueDate != null) {
            views.setViewVisibility(R.id.widget_item_due_date, View.VISIBLE)
            views.setTextViewText(R.id.widget_item_due_date, TaskDateUtils.formatDueDate(dueDate))
            val colorRes = when {
                TaskDateUtils.isOverdue(dueDate) -> R.color.widget_overdue
                TaskDateUtils.isToday(dueDate) -> R.color.widget_primary
                else -> R.color.widget_text_secondary
            }
            views.setTextColor(
                R.id.widget_item_due_date,
                ContextCompat.getColor(context, colorRes)
            )
        } else {
            views.setViewVisibility(R.id.widget_item_due_date, View.GONE)
        }

        // Fill-in intent to check off the task directly from the widget
        val checkFillIn = Intent().apply {
            putExtra(TasksWidgetProvider.EXTRA_ITEM_ACTION, TasksWidgetProvider.ITEM_ACTION_CHECK)
            putExtra(TasksWidgetProvider.EXTRA_TASK_ID, task.id)
            putExtra(TasksWidgetProvider.EXTRA_LIST_ID, task.listId)
        }
        views.setOnClickFillInIntent(R.id.widget_item_check, checkFillIn)

        // Fill-in intent to open the task detail view in the app
        val openFillIn = Intent().apply {
            putExtra(TasksWidgetProvider.EXTRA_ITEM_ACTION, TasksWidgetProvider.ITEM_ACTION_OPEN)
            putExtra(TasksWidgetProvider.EXTRA_TASK_ID, task.id)
            putExtra(TasksWidgetProvider.EXTRA_LIST_ID, task.listId)
        }
        views.setOnClickFillInIntent(R.id.widget_item_content, openFillIn)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = tasks.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
