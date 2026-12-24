package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val monthDayFormat get() = SimpleDateFormat("MM-dd", Locale.US)
    private val displayDayFormat get() = SimpleDateFormat("d MMM", Locale("es", "ES"))
    private val displayFullFormat get() = SimpleDateFormat("EEE d MMM", Locale("es", "ES"))
    private val monthTitleFormat get() = SimpleDateFormat("MMMM yyyy", Locale("es", "ES"))

    fun todayKey(): String = keyFormat.format(Calendar.getInstance().time)

    fun currentDayOfWeek(): Int = calendarToIsoDay(Calendar.getInstance())

    fun isoDayOfWeek(dateKey: String): Int {
        val cal = parseDateKey(dateKey) ?: Calendar.getInstance()
        return calendarToIsoDay(cal)
    }

    private fun calendarToIsoDay(cal: Calendar): Int {
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun parseDateKey(dateKey: String): Calendar? {
        return try {
            val date = keyFormat.parse(dateKey) ?: return null
            Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun formatCalendar(cal: Calendar): String = keyFormat.format(cal.time)

    fun shiftDays(dateKey: String, deltaDays: Int): String {
        val cal = parseDateKey(dateKey) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatCalendar(cal)
    }

    fun currentWeekKey(): String = weekKeyFor(todayKey())

    fun weekKeyFor(dateKey: String): String {
        val cal = (parseDateKey(dateKey) ?: Calendar.getInstance()).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        val month = cal.get(Calendar.MONTH)
        var year = cal.get(Calendar.YEAR)
        if (month == Calendar.DECEMBER && week == 1) year += 1
        if (month == Calendar.JANUARY && week >= 52) year -= 1
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun weekDateKeys(anchorDateKey: String = todayKey()): List<String> {
        val cal = parseDateKey(anchorDateKey) ?: Calendar.getInstance()
        val iso = calendarToIsoDay(cal)
        cal.add(Calendar.DAY_OF_YEAR, -(iso - 1))
        return (0..6).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset)
            formatCalendar(c)
        }
    }

    fun monthDateKeys(anchorDateKey: String = todayKey()): List<String> {
        val cal = parseDateKey(anchorDateKey) ?: Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (0 until maxDay).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset)
            formatCalendar(c)
        }
    }

    fun dateKeysInRange(startDateKey: String, endDateKey: String, maxDays: Int = 31): List<String> {
        val first = if (startDateKey <= endDateKey) startDateKey else endDateKey
        val last = if (startDateKey <= endDateKey) endDateKey else startDateKey
        val cal = parseDateKey(first) ?: return listOf(first)
        val endCal = parseDateKey(last) ?: return listOf(first)
        val result = mutableListOf<String>()
        while (!cal.after(endCal) && result.size < maxDays) {
            result.add(formatCalendar(cal))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result.ifEmpty { listOf(first) }
    }

    fun monthKey(dateKey: String): String = dateKey.take(7)

    fun displayShortDate(dateKey: String): String {
        val cal = parseDateKey(dateKey) ?: return dateKey
        return displayDayFormat.format(cal.time)
    }

    fun displayFullDate(dateKey: String): String {
        val cal = parseDateKey(dateKey) ?: return dateKey
        return displayFullFormat.format(cal.time).replaceFirstChar { it.uppercase() }
    }

    fun displayMonthTitle(dateKey: String): String {
        val cal = parseDateKey(dateKey) ?: return dateKey
        return monthTitleFormat.format(cal.time).replaceFirstChar { it.uppercase() }
    }

    fun dayShortLabel(isoDay: Int): String = when (isoDay) {
        1 -> "Lun"
        2 -> "Mar"
        3 -> "Mié"
        4 -> "Jue"
        5 -> "Vie"
        6 -> "Sáb"
        7 -> "Dom"
        else -> ""
    }

    fun dayFullLabel(isoDay: Int): String = when (isoDay) {
        1 -> "Lunes"
        2 -> "Martes"
        3 -> "Miércoles"
        4 -> "Jueves"
        5 -> "Viernes"
        6 -> "Sábado"
        7 -> "Domingo"
        else -> ""
    }

    fun isDateInMonthDayRange(dateKey: String, startMonthDay: String, endMonthDay: String): Boolean {
        if (dateKey.length < 10 || startMonthDay.length != 5 || endMonthDay.length != 5) return false
        val md = dateKey.substring(5, 10)
        return if (startMonthDay <= endMonthDay) {
            md in startMonthDay..endMonthDay
        } else {
            // Wraps across year boundary (e.g. 12-01..02-28)
            md >= startMonthDay || md <= endMonthDay
        }
    }

    fun formatHours(hours: Double): String {
        return if (hours == hours.toLong().toDouble()) {
            "${hours.toLong()}h"
        } else {
            String.format(Locale("es", "ES"), "%.1fh", hours)
        }
    }

    fun formatPoints(points: Double): String {
        val rounded = Math.round(points * 100.0) / 100.0
        return if (rounded == rounded.toLong().toDouble()) {
            "${rounded.toLong()}"
        } else if (Math.round(rounded * 10.0) / 10.0 == rounded) {
            String.format(Locale("es", "ES"), "%.1f", rounded)
        } else {
            String.format(Locale("es", "ES"), "%.2f", rounded)
        }
    }

    fun formatMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}min"
            h > 0 -> "${h}h"
            else -> "${m}min"
        }
    }

    fun formatMonthDaySpanish(monthDay: String): String {
        return try {
            val d = monthDayFormat.parse(monthDay) ?: return monthDay
            SimpleDateFormat("d MMM", Locale("es", "ES")).format(d)
        } catch (_: Exception) {
            monthDay
        }
    }
}
