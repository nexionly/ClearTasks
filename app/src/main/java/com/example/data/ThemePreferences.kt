package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class SwipeAction {
    STAR,
    COMPLETE,
    DELETE
}

data class SwipeSettings(
    val swipeRightAction: SwipeAction = SwipeAction.STAR,
    val swipeLeftAction: SwipeAction = SwipeAction.DELETE
)

object ThemePreferences {
    private const val PREFS_NAME = "clear_tasks_app_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_SWIPE_RIGHT = "swipe_right_action"
    private const val KEY_SWIPE_LEFT = "swipe_left_action"

    @Volatile
    private var themeStateFlow: MutableStateFlow<ThemeMode>? = null

    @Volatile
    private var swipeStateFlow: MutableStateFlow<SwipeSettings>? = null

    fun observeThemeMode(context: Context): StateFlow<ThemeMode> {
        val existing = themeStateFlow
        if (existing != null) return existing.asStateFlow()

        return synchronized(this) {
            themeStateFlow ?: MutableStateFlow(readStoredMode(context.applicationContext)).also {
                themeStateFlow = it
            }
        }.asStateFlow()
    }

    fun getThemeMode(context: Context): ThemeMode {
        return themeStateFlow?.value ?: readStoredMode(context.applicationContext)
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()

        synchronized(this) {
            val flow = themeStateFlow
            if (flow != null) {
                flow.value = mode
            } else {
                themeStateFlow = MutableStateFlow(mode)
            }
        }
    }

    fun observeSwipeSettings(context: Context): StateFlow<SwipeSettings> {
        val existing = swipeStateFlow
        if (existing != null) return existing.asStateFlow()

        return synchronized(this) {
            swipeStateFlow ?: MutableStateFlow(readStoredSwipeSettings(context.applicationContext)).also {
                swipeStateFlow = it
            }
        }.asStateFlow()
    }

    fun setSwipeRightAction(context: Context, action: SwipeAction) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SWIPE_RIGHT, action.name)
            .apply()

        synchronized(this) {
            val current = swipeStateFlow?.value ?: readStoredSwipeSettings(appContext)
            val updated = current.copy(swipeRightAction = action)
            val flow = swipeStateFlow
            if (flow != null) {
                flow.value = updated
            } else {
                swipeStateFlow = MutableStateFlow(updated)
            }
        }
    }

    fun setSwipeLeftAction(context: Context, action: SwipeAction) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SWIPE_LEFT, action.name)
            .apply()

        synchronized(this) {
            val current = swipeStateFlow?.value ?: readStoredSwipeSettings(appContext)
            val updated = current.copy(swipeLeftAction = action)
            val flow = swipeStateFlow
            if (flow != null) {
                flow.value = updated
            } else {
                swipeStateFlow = MutableStateFlow(updated)
            }
        }
    }

    private fun readStoredMode(context: Context): ThemeMode {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
    }

    private fun readStoredSwipeSettings(context: Context): SwipeSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rightSaved = prefs.getString(KEY_SWIPE_RIGHT, SwipeAction.STAR.name)
        val leftSaved = prefs.getString(KEY_SWIPE_LEFT, SwipeAction.DELETE.name)
        val rightAction = SwipeAction.entries.firstOrNull { it.name == rightSaved } ?: SwipeAction.STAR
        val leftAction = SwipeAction.entries.firstOrNull { it.name == leftSaved } ?: SwipeAction.DELETE
        return SwipeSettings(
            swipeRightAction = rightAction,
            swipeLeftAction = leftAction
        )
    }
}
