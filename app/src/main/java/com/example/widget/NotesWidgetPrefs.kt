package com.example.widget

import android.content.Context

object NotesWidgetPrefs {
    private const val PREFS_NAME = "clear_tasks_notes_widget_prefs"
    private const val KEY_PINNED_ONLY_PREFIX = "notes_widget_pinned_only_"

    fun isPinnedOnly(context: Context, appWidgetId: Int): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean("$KEY_PINNED_ONLY_PREFIX$appWidgetId", false)
    }

    fun setPinnedOnly(context: Context, appWidgetId: Int, pinnedOnly: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("$KEY_PINNED_ONLY_PREFIX$appWidgetId", pinnedOnly).apply()
    }

    fun clearWidget(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_PINNED_ONLY_PREFIX$appWidgetId").apply()
    }
}
