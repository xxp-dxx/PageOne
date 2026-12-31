package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

/**
 * API 24+ safe date utilities replacing java.time.LocalDate calls
 * so Page One runs cleanly without core library desugaring.
 */
object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000.0

    private fun isoFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private fun monthDayFormat(): SimpleDateFormat =
        SimpleDateFormat("MM/dd", Locale.US)

    private fun prettyDayFormat(): SimpleDateFormat =
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault())

    private fun normalizedCalendar(): Calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun parseIsoToCalendar(iso: String): Calendar? {
        if (iso.isBlank()) return null
        val date = runCatching { isoFormat().parse(iso.trim()) }.getOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun todayIsoDate(): String = isoFormat().format(normalizedCalendar().time)

    fun todayPrettyLabel(): String = prettyDayFormat().format(normalizedCalendar().time)

    fun daysBetweenIsoDates(startIso: String, endIso: String): Long? {
        val start = parseIsoToCalendar(startIso) ?: return null
        val end = parseIsoToCalendar(endIso) ?: return null
        val diffMs = end.timeInMillis - start.timeInMillis
        return (diffMs / MILLIS_PER_DAY).roundToLong()
    }

    fun isoDateMinusDays(baseIso: String, days: Int): String? {
        val cal = parseIsoToCalendar(baseIso) ?: return null
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return isoFormat().format(cal.time)
    }

    fun todayMinusDays(days: Int): Pair<String, String> {
        val cal = normalizedCalendar()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        val time = cal.time
        return isoFormat().format(time) to monthDayFormat().format(time)
    }

    /**
     * Returns the 7 ISO dates (yyyy-MM-dd) for Monday through Sunday of the current week.
     */
    fun currentWeekMondayToSunday(): List<String> {
        val cal = normalizedCalendar()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val daysSinceMonday = when (dow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
        val formatter = isoFormat()
        return List(7) { index ->
            if (index > 0) cal.add(Calendar.DAY_OF_YEAR, 1)
            formatter.format(cal.time)
        }
    }
}
