package com.alge.quickcard

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal object ReviewScheduler {

    private val intervalsInDays = intArrayOf(1, 3, 7, 14, 30, 60)

    fun intervalDays(successfulReviews: Int, known: Boolean): Int {
        if (!known) return 1
        return intervalsInDays[(successfulReviews - 1).coerceIn(0, intervalsInDays.lastIndex)]
    }

    fun dueAtMillis(nowMillis: Long, intervalDays: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, intervalDays)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    fun dateKey(timeMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMillis))

    fun streakAfterStudy(currentStreak: Int, lastStudyDate: String?, nowMillis: Long): Int {
        val today = dateKey(nowMillis)
        if (lastStudyDate == today) return currentStreak
        return if (lastStudyDate == dateKey(previousDay(nowMillis))) currentStreak + 1 else 1
    }

    fun visibleStreak(currentStreak: Int, lastStudyDate: String?, nowMillis: Long): Int {
        if (lastStudyDate == dateKey(nowMillis) || lastStudyDate == dateKey(previousDay(nowMillis))) {
            return currentStreak
        }
        return 0
    }

    private fun previousDay(timeMillis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = timeMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis
}