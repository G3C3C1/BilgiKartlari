package com.alge.quickcard

import android.content.Context

object StatsStore {

    private const val PREFS_NAME = "flashcard_stats"
    private const val FAVORITES_PREFS_NAME = "flashcard_favorites"
    private const val REVIEW_PREFS_NAME = "flashcard_review"
    private const val STREAK_DAYS_KEY = "streak_days"
    private const val LAST_STUDY_DATE_KEY = "last_study_date"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun favoritesPrefs(context: Context) =
        context.getSharedPreferences(FAVORITES_PREFS_NAME, Context.MODE_PRIVATE)

    private fun reviewPrefs(context: Context) =
        context.getSharedPreferences(REVIEW_PREFS_NAME, Context.MODE_PRIVATE)

    private fun keyFor(card: Flashcard) = "${card.topic}::${card.question}"
    private fun dueKey(card: Flashcard) = "${keyFor(card)}::due_at"
    private fun repetitionsKey(card: Flashcard) = "${keyFor(card)}::successful_reviews"

    /** true = biliyor, false = bilmiyor, null = hiç işaretlenmemiş */
    fun getStatus(context: Context, card: Flashcard): Boolean? {
        val prefs = prefs(context)
        val key = keyFor(card)
        if (!prefs.contains(key)) return null
        return prefs.getBoolean(key, false)
    }

    fun setStatus(context: Context, card: Flashcard, known: Boolean) {
        prefs(context).edit().putBoolean(keyFor(card), known).apply()
    }

    fun recordAnswer(context: Context, card: Flashcard, known: Boolean) {
        val now = System.currentTimeMillis()
        val reviewPrefs = reviewPrefs(context)
        val successfulReviews = if (known) reviewPrefs.getInt(repetitionsKey(card), 0) + 1 else 0
        val interval = ReviewScheduler.intervalDays(successfulReviews, known)
        val lastStudyDate = reviewPrefs.getString(LAST_STUDY_DATE_KEY, null)
        val currentStreak = reviewPrefs.getInt(STREAK_DAYS_KEY, 0)
        val updatedStreak = ReviewScheduler.streakAfterStudy(currentStreak, lastStudyDate, now)

        prefs(context).edit().putBoolean(keyFor(card), known).apply()
        reviewPrefs.edit()
            .putInt(repetitionsKey(card), successfulReviews)
            .putLong(dueKey(card), ReviewScheduler.dueAtMillis(now, interval))
            .putInt(STREAK_DAYS_KEY, updatedStreak)
            .putString(LAST_STUDY_DATE_KEY, ReviewScheduler.dateKey(now))
            .apply()
    }

    fun isDue(context: Context, card: Flashcard, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val reviewPrefs = reviewPrefs(context)
        val dueKey = dueKey(card)
        return if (reviewPrefs.contains(dueKey)) {
            reviewPrefs.getLong(dueKey, Long.MAX_VALUE) <= nowMillis
        } else {
            getStatus(context, card) != null
        }
    }

    fun dueCards(
        context: Context,
        cards: List<Flashcard>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<Flashcard> = cards.filter { isDue(context, it, nowMillis) }

    fun currentStreakDays(context: Context): Int {
        val reviewPrefs = reviewPrefs(context)
        return ReviewScheduler.visibleStreak(
            reviewPrefs.getInt(STREAK_DAYS_KEY, 0),
            reviewPrefs.getString(LAST_STUDY_DATE_KEY, null),
            System.currentTimeMillis()
        )
    }

    fun isSaved(context: Context, card: Flashcard): Boolean =
        favoritesPrefs(context).getBoolean(keyFor(card), false)

    fun toggleSaved(context: Context, card: Flashcard): Boolean {
        val saved = !isSaved(context, card)
        favoritesPrefs(context).edit().putBoolean(keyFor(card), saved).apply()
        return saved
    }

    fun clearAllForTopic(context: Context, cards: List<Flashcard>) {
        val editor = prefs(context).edit()
        val reviewEditor = reviewPrefs(context).edit()
        cards.forEach {
            editor.remove(keyFor(it))
            reviewEditor.remove(dueKey(it)).remove(repetitionsKey(it))
        }
        editor.apply()
        reviewEditor.apply()
    }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
        reviewPrefs(context).edit().clear().apply()
    }
}