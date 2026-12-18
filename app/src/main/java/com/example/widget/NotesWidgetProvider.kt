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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotesWidgetProvider : AppWidgetProvider() {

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
            NotesWidgetPrefs.clearWidget(context, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appContext = context.applicationContext

        when (intent.action) {
            ACTION_OPEN_NOTE -> {
                val noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1L)
                if (noteId > 0L) {
                    val openIntent = Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(MainActivity.EXTRA_OPEN_NOTES_WORKSPACE, true)
                        putExtra(MainActivity.EXTRA_NOTE_ID, noteId)
                    }
                    appContext.startActivity(openIntent)
                }
            }

            ACTION_TOGGLE_FILTER -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

                val pendingResult = goAsync()
                widgetScope.launch {
                    try {
                        val currentlyPinnedOnly = NotesWidgetPrefs.isPinnedOnly(appContext, appWidgetId)
                        NotesWidgetPrefs.setPinnedOnly(appContext, appWidgetId, !currentlyPinnedOnly)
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
        const val ACTION_OPEN_NOTE = "com.example.widget.ACTION_OPEN_NOTE"
        const val ACTION_TOGGLE_FILTER = "com.example.widget.ACTION_TOGGLE_NOTES_FILTER"
        const val EXTRA_NOTE_ID = "extra_widget_note_id"

        private const val REQUEST_CODE_OFFSET = 100_000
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

        private fun updateWidgetsNow(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            appWidgetIds.forEach { appWidgetId ->
                val pinnedOnly = NotesWidgetPrefs.isPinnedOnly(context, appWidgetId)
                val views = RemoteViews(context.packageName, R.layout.widget_notes)

                views.setTextViewText(
                    R.id.widget_notes_filter_button,
                    context.getString(
                        if (pinnedOnly) R.string.widget_notes_filter_pinned else R.string.widget_notes_filter_all
                    )
                )
                views.setTextViewText(
                    R.id.widget_notes_empty_view,
                    context.getString(
                        if (pinnedOnly) R.string.widget_notes_empty_pinned_text else R.string.widget_notes_empty_text
                    )
                )

                // Clicking the title opens ClearTasks directly in the Notes workspace
                val openNotesIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_OPEN_NOTES_WORKSPACE, true)
                }
                val openNotesPendingIntent = PendingIntent.getActivity(
                    context,
                    REQUEST_CODE_OFFSET + appWidgetId * 10 + 1,
                    openNotesIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_notes_title, openNotesPendingIntent)

                // Clicking '+' or the empty view creates and opens a new note
                val createNoteIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_OPEN_NOTES_WORKSPACE, true)
                    putExtra(MainActivity.EXTRA_CREATE_NOTE, true)
                }
                val createNotePendingIntent = PendingIntent.getActivity(
                    context,
                    REQUEST_CODE_OFFSET + appWidgetId * 10 + 2,
                    createNoteIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_notes_add_button, createNotePendingIntent)
                views.setOnClickPendingIntent(R.id.widget_notes_empty_view, createNotePendingIntent)

                // Clicking the filter chip toggles All vs. Pinned notes for this widget
                val toggleFilterIntent = Intent(context, NotesWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE_FILTER
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                val toggleFilterPendingIntent = PendingIntent.getBroadcast(
                    context,
                    REQUEST_CODE_OFFSET + appWidgetId * 10 + 3,
                    toggleFilterIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_notes_filter_button, toggleFilterPendingIntent)

                // Wire up RemoteViewsService for scrollable note cards
                val serviceIntent = Intent(context, NotesWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                views.setRemoteAdapter(R.id.widget_notes_list, serviceIntent)
                views.setEmptyView(R.id.widget_notes_list, R.id.widget_notes_empty_view)

                // Template PendingIntent for tapping any note card
                val itemTemplateIntent = Intent(context, NotesWidgetProvider::class.java).apply {
                    action = ACTION_OPEN_NOTE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }
                val itemTemplatePendingIntent = PendingIntent.getBroadcast(
                    context,
                    REQUEST_CODE_OFFSET + appWidgetId * 10 + 4,
                    itemTemplateIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
                )
                views.setPendingIntentTemplate(R.id.widget_notes_list, itemTemplatePendingIntent)

                appWidgetManager.updateAppWidget(appWidgetId, views)
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_notes_list)
            }
        }
    }
}
