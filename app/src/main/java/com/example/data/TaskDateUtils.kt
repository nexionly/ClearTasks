package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TaskDateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayUtcMidnightMillis(): Long {
        val local = Calendar.getInstance()
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH)
            )
        }
        return utc.timeInMillis
    }

    fun tomorrowUtcMidnightMillis(): Long = todayUtcMidnightMillis() + MILLIS_PER_DAY

    fun isOverdue(dueDateMillis: Long?): Boolean {
        if (dueDateMillis == null) return false
        return dueDateMillis < todayUtcMidnightMillis()
    }

    fun isToday(dueDateMillis: Long?): Boolean {
        if (dueDateMillis == null) return false
        return dueDateMillis == todayUtcMidnightMillis()
    }

    fun formatDueDate(dueDateMillis: Long): String {
        val today = todayUtcMidnightMillis()
        return when (dueDateMillis) {
            today -> "Today"
            today + MILLIS_PER_DAY -> "Tomorrow"
            today - MILLIS_PER_DAY -> "Yesterday"
            else -> {
                val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    timeInMillis = dueDateMillis
                }
                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                val pattern = if (utcCal.get(Calendar.YEAR) == currentYear) {
                    "EEE, MMM d"
                } else {
                    "MMM d, yyyy"
                }
                val formatter = SimpleDateFormat(pattern, Locale.getDefault()).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                formatter.format(Date(dueDateMillis))
            }
        }
    }
}
