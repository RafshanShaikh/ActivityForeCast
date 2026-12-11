package com.example.activityforecast.presentation.ui.components

import android.content.Context
import com.example.activityforecast.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Formats Open-Meteo ISO date strings and cache timestamps into concise UI labels.
// Resolves relative time labels from strings.xml and falls back safely on parse failures.
object DateFormatter {
    fun formatShortWeekday(isoDate: String): String =
        formatWithPattern(isoDate, "EEE")

    fun formatShortMonthDay(isoDate: String): String =
        formatWithPattern(isoDate, "MMM d")

    fun formatFullDay(isoDate: String): String =
        formatWithPattern(isoDate, "EEE, MMM d")

    fun formatLastUpdated(
        context: Context,
        epochMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): String {
        val diffMinutes = ((nowEpochMillis - epochMillis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMinutes < 1L -> context.getString(R.string.time_just_now)
            diffMinutes < 60L -> context.getString(R.string.time_minutes_ago, diffMinutes)
            diffMinutes < 24 * 60L -> context.getString(R.string.time_hours_ago, diffMinutes / 60L)
            else -> Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
        }
    }

    private fun formatWithPattern(isoDate: String, pattern: String): String {
        val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
        return parsed.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }
}
