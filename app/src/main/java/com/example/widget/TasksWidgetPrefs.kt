package com.example.widget

import android.content.Context

object TasksWidgetPrefs {
    private const val PREFS_NAME = "clear_tasks_widget_prefs"
    private const val KEY_LIST_ID_PREFIX = "widget_list_id_"

    const val LIST_ID_UNSET = 0L
    const val LIST_ID_STARRED = -1L

    fun getSelectedListId(context: Context, appWidgetId: Int): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong("$KEY_LIST_ID_PREFIX$appWidgetId", LIST_ID_UNSET)
    }

    fun setSelectedListId(context: Context, appWidgetId: Int, listId: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong("$KEY_LIST_ID_PREFIX$appWidgetId", listId).apply()
    }

    fun clearWidget(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_LIST_ID_PREFIX$appWidgetId").apply()
    }
}
