package com.example.calculation

import com.example.model.RecurrenceFrequency
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor

object DateUtils {

    private const val MILLIS_PER_DAY = 86_400_000L

    private val indoMonthsShort = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    private val indoMonthsLong = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    private val indoDaysShort = arrayOf(
        "Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"
    )

    val minAllowedEpochDay: Long by lazy {
        epochDayForYearMonthDay(2000, Calendar.JANUARY, 1)
    }

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return calendarToEpochDay(cal)
    }

    fun calendarToEpochDay(cal: Calendar): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return floor(utc.timeInMillis.toDouble() / MILLIS_PER_DAY.toDouble()).toLong()
    }

    fun millisToEpochDay(utcMillis: Long): Long {
        return floor(utcMillis.toDouble() / MILLIS_PER_DAY.toDouble()).toLong()
    }

    fun epochDayToUtcMillis(epochDay: Long): Long {
        return epochDay * MILLIS_PER_DAY
    }

    private fun epochDayToUtcCalendar(epochDay: Long): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
    }

    fun getYear(epochDay: Long): Int = epochDayToUtcCalendar(epochDay).get(Calendar.YEAR)

    fun getMonthZeroBased(epochDay: Long): Int = epochDayToUtcCalendar(epochDay).get(Calendar.MONTH)

    fun getDayOfMonth(epochDay: Long): Int = epochDayToUtcCalendar(epochDay).get(Calendar.DAY_OF_MONTH)

    fun getDayOfWeekIndex(epochDay: Long): Int {
        return epochDayToUtcCalendar(epochDay).get(Calendar.DAY_OF_WEEK) - 1
    }

    fun formatShortDate(epochDay: Long): String {
        val cal = epochDayToUtcCalendar(epochDay)
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = indoMonthsShort[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$day $month $year"
    }

    fun formatDayMonth(epochDay: Long): String {
        val cal = epochDayToUtcCalendar(epochDay)
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = indoMonthsShort[cal.get(Calendar.MONTH)]
        return "$day $month"
    }

    fun formatDayOfWeekShort(epochDay: Long): String {
        return indoDaysShort[getDayOfWeekIndex(epochDay)]
    }

    fun formatMonthYear(epochDay: Long): String {
        val cal = epochDayToUtcCalendar(epochDay)
        val month = indoMonthsLong[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$month $year"
    }

    fun formatMonthShort(monthZeroBased: Int): String {
        return indoMonthsShort[monthZeroBased.coerceIn(0, 11)]
    }

    fun weekBounds(referenceDay: Long): Pair<Long, Long> {
        return (referenceDay - 6L) to referenceDay
    }

    fun monthBounds(referenceDay: Long): Pair<Long, Long> {
        val cal = epochDayToUtcCalendar(referenceDay)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val start = millisToEpochDay(cal.timeInMillis)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, maxDay)
        val end = millisToEpochDay(cal.timeInMillis)
        return start to end
    }

    fun yearBounds(referenceDay: Long): Pair<Long, Long> {
        val year = getYear(referenceDay)
        val startCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, Calendar.DECEMBER, 31, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return millisToEpochDay(startCal.timeInMillis) to millisToEpochDay(endCal.timeInMillis)
    }

    fun epochDayForYearMonthDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return millisToEpochDay(cal.timeInMillis)
    }

    fun nextRecurrenceEpochDay(fromEpochDay: Long, frequency: RecurrenceFrequency): Long {
        val cal = epochDayToUtcCalendar(fromEpochDay)
        when (frequency) {
            RecurrenceFrequency.WEEKLY -> cal.add(Calendar.DAY_OF_MONTH, 7)
            RecurrenceFrequency.MONTHLY -> cal.add(Calendar.MONTH, 1)
            RecurrenceFrequency.YEARLY -> cal.add(Calendar.YEAR, 1)
        }
        return millisToEpochDay(cal.timeInMillis)
    }
}
