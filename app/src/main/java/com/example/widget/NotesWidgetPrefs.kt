package com.example.widget

import android.content.Context

enum class NotesWidgetMode {
    SINGLE_NOTE,
    ALL_NOTES,
    PINNED_NOTES
}

data class NotesWidgetConfig(
    val mode: NotesWidgetMode = NotesWidgetMode.ALL_NOTES,
    val noteId: Long = NotesWidgetPrefs.NOTE_ID_NONE
)

object NotesWidgetPrefs {
    private const val PREFS_NAME = "clear_tasks_notes_widget_prefs"
    private const val KEY_MODE_PREFIX = "notes_widget_mode_"
    private const val KEY_NOTE_ID_PREFIX = "notes_widget_note_id_"
    private const val KEY_PINNED_ONLY_LEGACY_PREFIX = "notes_widget_pinned_only_"

    const val NOTE_ID_NONE = -1L

    fun getConfig(context: Context, appWidgetId: Int): NotesWidgetConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawMode = prefs.getString("$KEY_MODE_PREFIX$appWidgetId", null)
        val mode = if (rawMode != null) {
            NotesWidgetMode.entries.firstOrNull { it.name == rawMode } ?: NotesWidgetMode.ALL_NOTES
        } else {
            val legacyPinned = prefs.getBoolean("$KEY_PINNED_ONLY_LEGACY_PREFIX$appWidgetId", false)
            if (legacyPinned) NotesWidgetMode.PINNED_NOTES else NotesWidgetMode.ALL_NOTES
        }
        val noteId = prefs.getLong("$KEY_NOTE_ID_PREFIX$appWidgetId", NOTE_ID_NONE)
        return if (mode == NotesWidgetMode.SINGLE_NOTE && noteId <= 0L) {
            NotesWidgetConfig(mode = NotesWidgetMode.ALL_NOTES, noteId = NOTE_ID_NONE)
        } else {
            NotesWidgetConfig(mode = mode, noteId = noteId)
        }
    }

    fun setSingleNote(context: Context, appWidgetId: Int, noteId: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("$KEY_MODE_PREFIX$appWidgetId", NotesWidgetMode.SINGLE_NOTE.name)
            .putLong("$KEY_NOTE_ID_PREFIX$appWidgetId", noteId)
            .remove("$KEY_PINNED_ONLY_LEGACY_PREFIX$appWidgetId")
            .apply()
    }

    fun setListMode(context: Context, appWidgetId: Int, pinnedOnly: Boolean) {
        val mode = if (pinnedOnly) NotesWidgetMode.PINNED_NOTES else NotesWidgetMode.ALL_NOTES
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("$KEY_MODE_PREFIX$appWidgetId", mode.name)
            .remove("$KEY_NOTE_ID_PREFIX$appWidgetId")
            .remove("$KEY_PINNED_ONLY_LEGACY_PREFIX$appWidgetId")
            .apply()
    }

    fun clearWidget(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove("$KEY_MODE_PREFIX$appWidgetId")
            .remove("$KEY_NOTE_ID_PREFIX$appWidgetId")
            .remove("$KEY_PINNED_ONLY_LEGACY_PREFIX$appWidgetId")
            .apply()
    }
}
