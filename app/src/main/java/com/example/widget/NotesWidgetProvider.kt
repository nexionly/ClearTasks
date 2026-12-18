package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AttachmentOwnerType
import com.example.data.ClearTasksDatabase
import com.example.data.NoteColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            ACTION_WIDGET_ITEM_CLICK -> {
                val itemAction = intent.getStringExtra(EXTRA_ITEM_ACTION) ?: ITEM_ACTION_OPEN_NOTE
                when (itemAction) {
                    ITEM_ACTION_TOGGLE_CHECKLIST -> {
                        val itemId = intent.getLongExtra(EXTRA_CHECKLIST_ITEM_ID, -1L)
                        val newChecked = intent.getBooleanExtra(EXTRA_CHECKLIST_NEW_CHECKED, false)
                        if (itemId > 0L) {
                            val pendingResult = goAsync()
                            widgetScope.launch {
                                try {
                                    val dao = ClearTasksDatabase.getInstance(appContext).noteDao()
                                    dao.setChecklistItemChecked(itemId, newChecked)
                                    val manager = AppWidgetManager.getInstance(appContext)
                                    val ids = manager.getAppWidgetIds(
                                        ComponentName(appContext, NotesWidgetProvider::class.java)
                                    )
                                    updateWidgetsNow(appContext, manager, ids)
                                } finally {
                                    pendingResult.finish()
                                }
                            }
                        }
                    }

                    ITEM_ACTION_OPEN_NOTE -> {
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
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_ITEM_CLICK = "com.example.widget.ACTION_NOTES_WIDGET_ITEM_CLICK"
        const val EXTRA_ITEM_ACTION = "extra_notes_item_action"
        const val EXTRA_NOTE_ID = "extra_widget_note_id"
        const val EXTRA_CHECKLIST_ITEM_ID = "extra_widget_checklist_item_id"
        const val EXTRA_CHECKLIST_NEW_CHECKED = "extra_widget_checklist_new_checked"
        const val ITEM_ACTION_OPEN_NOTE = "open_note"
        const val ITEM_ACTION_TOGGLE_CHECKLIST = "toggle_checklist"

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

        suspend fun refreshWidgetNow(context: Context, appWidgetId: Int) {
            val appContext = context.applicationContext
            withContext(Dispatchers.IO) {
                val manager = AppWidgetManager.getInstance(appContext)
                updateWidgetsNow(appContext, manager, intArrayOf(appWidgetId))
            }
        }

        private fun updateWidgetsNow(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val db = ClearTasksDatabase.getInstance(context)
            val noteDao = db.noteDao()
            val attachmentDao = db.attachmentDao()

            appWidgetIds.forEach { appWidgetId ->
                val config = NotesWidgetPrefs.getConfig(context, appWidgetId)
                when (config.mode) {
                    NotesWidgetMode.SINGLE_NOTE -> updateSingleNoteWidget(
                        context = context,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        noteId = config.noteId,
                        noteDao = noteDao,
                        attachmentDao = attachmentDao
                    )

                    NotesWidgetMode.ALL_NOTES,
                    NotesWidgetMode.PINNED_NOTES -> updateListModeWidget(
                        context = context,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        pinnedOnly = config.mode == NotesWidgetMode.PINNED_NOTES
                    )
                }
            }
        }

        private fun updateSingleNoteWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            noteId: Long,
            noteDao: com.example.data.NoteDao,
            attachmentDao: com.example.data.AttachmentDao
        ) {
            val note = noteDao.getNoteByIdBlocking(noteId)?.takeIf { !it.isArchived }
            val views = RemoteViews(context.packageName, R.layout.widget_note_single)

            val bgRes = when (note?.noteColor ?: NoteColor.DEFAULT) {
                NoteColor.DEFAULT -> R.drawable.bg_widget_single_default
                NoteColor.SAGE -> R.drawable.bg_widget_single_sage
                NoteColor.SAND -> R.drawable.bg_widget_single_sand
                NoteColor.APRICOT -> R.drawable.bg_widget_single_apricot
                NoteColor.MIST -> R.drawable.bg_widget_single_mist
                NoteColor.LAVENDER -> R.drawable.bg_widget_single_lavender
            }
            views.setInt(R.id.widget_single_root, "setBackgroundResource", bgRes)

            val configPendingIntent = buildConfigurePendingIntent(context, appWidgetId)
            views.setOnClickPendingIntent(R.id.widget_single_switch_button, configPendingIntent)

            if (note != null) {
                val titleText = note.title.ifBlank {
                    context.getString(R.string.widget_single_untitled)
                }
                views.setTextViewText(R.id.widget_single_title, titleText)
                views.setViewVisibility(
                    R.id.widget_single_pin_icon,
                    if (note.isPinned) View.VISIBLE else View.GONE
                )
                views.setTextViewText(
                    R.id.widget_single_empty_view,
                    context.getString(R.string.widget_single_empty_body)
                )

                val attachments = attachmentDao.getAttachmentsForOwnerBlocking(
                    AttachmentOwnerType.NOTE.name,
                    note.id
                )
                if (attachments.isNotEmpty()) {
                    views.setViewVisibility(R.id.widget_single_meta, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_single_meta,
                        context.getString(R.string.widget_note_attachments_format, attachments.size)
                    )
                } else {
                    views.setViewVisibility(R.id.widget_single_meta, View.GONE)
                }

                val openNoteIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    data = Uri.parse("cleartasks://open_note/$appWidgetId/${note.id}")
                    putExtra(MainActivity.EXTRA_OPEN_NOTES_WORKSPACE, true)
                    putExtra(MainActivity.EXTRA_NOTE_ID, note.id)
                }
                val openNotePendingIntent = PendingIntent.getActivity(
                    context,
                    REQUEST_CODE_OFFSET + appWidgetId * 10 + 5,
                    openNoteIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_single_title, openNotePendingIntent)
                views.setOnClickPendingIntent(R.id.widget_single_empty_view, openNotePendingIntent)
                views.setOnClickPendingIntent(R.id.widget_single_meta, openNotePendingIntent)
            } else {
                views.setTextViewText(
                    R.id.widget_single_title,
                    context.getString(R.string.workspace_notes)
                )
                views.setViewVisibility(R.id.widget_single_pin_icon, View.GONE)
                views.setViewVisibility(R.id.widget_single_meta, View.GONE)
                views.setTextViewText(
                    R.id.widget_single_empty_view,
                    context.getString(R.string.widget_single_note_missing)
                )
                views.setOnClickPendingIntent(R.id.widget_single_title, configPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_single_empty_view, configPendingIntent)
            }

            // Distinct URI per mode + noteId ensures the launcher binds a fresh adapter on switch
            val serviceIntent = Intent(context, NotesWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse("cleartasks://notes_widget/$appWidgetId/SINGLE_NOTE/$noteId")
            }
            views.setRemoteAdapter(R.id.widget_single_list, serviceIntent)
            views.setEmptyView(R.id.widget_single_list, R.id.widget_single_empty_view)
            views.setPendingIntentTemplate(
                R.id.widget_single_list,
                buildItemTemplatePendingIntent(context, appWidgetId)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_single_list)
        }

        private fun updateListModeWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            pinnedOnly: Boolean
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_notes)

            views.setTextViewText(
                R.id.widget_notes_title,
                context.getString(
                    if (pinnedOnly) R.string.widget_notes_pinned_header else R.string.workspace_notes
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
                data = Uri.parse("cleartasks://open_notes/$appWidgetId")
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
                data = Uri.parse("cleartasks://create_note/$appWidgetId")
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

            // Clicking the switch icon opens the note/mode picker for this widget
            views.setOnClickPendingIntent(
                R.id.widget_notes_switch_button,
                buildConfigurePendingIntent(context, appWidgetId)
            )

            val modeTag = if (pinnedOnly) "PINNED_NOTES" else "ALL_NOTES"
            val serviceIntent = Intent(context, NotesWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse("cleartasks://notes_widget/$appWidgetId/$modeTag")
            }
            views.setRemoteAdapter(R.id.widget_notes_list, serviceIntent)
            views.setEmptyView(R.id.widget_notes_list, R.id.widget_notes_empty_view)
            views.setPendingIntentTemplate(
                R.id.widget_notes_list,
                buildItemTemplatePendingIntent(context, appWidgetId)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_notes_list)
        }

        private fun buildConfigurePendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val configIntent = Intent(context, NotesWidgetConfigActivity::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                data = Uri.parse("cleartasks://configure_notes_widget/$appWidgetId")
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getActivity(
                context,
                REQUEST_CODE_OFFSET + appWidgetId * 10 + 3,
                configIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildItemTemplatePendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val itemTemplateIntent = Intent(context, NotesWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_ITEM_CLICK
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_OFFSET + appWidgetId * 10 + 4,
                itemTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
            )
        }
    }
}
