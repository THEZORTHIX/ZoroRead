package com.zororead.app.data.stats

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ReadingStatsState(
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val totalMinutes: Int = 0,
    val todayMinutes: Int = 0,
    val totalPagesRead: Int = 0,
    val lastReadDate: String = ""
)

/**
 * Tracks local reading streaks, minutes read, and pages turned.
 */
class ReadingStatsStore(context: Context) {
    private val prefs = context.getSharedPreferences("zororead_stats", Context.MODE_PRIVATE)
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<ReadingStatsState> = _state.asStateFlow()

    private fun todayStr(): String = fmt.format(Date())

    private fun yesterdayStr(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return fmt.format(cal.time)
    }

    private fun load(): ReadingStatsState {
        val today = todayStr()
        val lastDate = prefs.getString("last_date", "").orEmpty()
        val savedStreak = prefs.getInt("streak_days", 0)
        val activeStreak = when (lastDate) {
            today, yesterdayStr() -> savedStreak
            else -> 0
        }
        val todaySec = if (lastDate == today) prefs.getInt("today_sec", 0) else 0
        val bestStreak = maxOf(prefs.getInt("best_streak", 0), activeStreak)
        return ReadingStatsState(
            streakDays = activeStreak,
            bestStreakDays = bestStreak,
            totalMinutes = prefs.getInt("total_sec", 0) / 60,
            todayMinutes = todaySec / 60,
            totalPagesRead = prefs.getInt("total_pages", 0),
            lastReadDate = lastDate
        )
    }

    fun recordReadingSeconds(seconds: Int) {
        if (seconds <= 0) return
        val today = todayStr()
        val yesterday = yesterdayStr()
        val lastDate = prefs.getString("last_date", "").orEmpty()

        val nextStreak = when (lastDate) {
            today -> prefs.getInt("streak_days", 1).coerceAtLeast(1)
            yesterday -> prefs.getInt("streak_days", 0) + 1
            else -> 1
        }
        val bestStreak = maxOf(prefs.getInt("best_streak", 0), nextStreak)
        val newTodaySec = (if (lastDate == today) prefs.getInt("today_sec", 0) else 0) + seconds
        val newTotalSec = prefs.getInt("total_sec", 0) + seconds

        prefs.edit()
            .putString("last_date", today)
            .putInt("streak_days", nextStreak)
            .putInt("best_streak", bestStreak)
            .putInt("today_sec", newTodaySec)
            .putInt("total_sec", newTotalSec)
            .apply()

        _state.value = ReadingStatsState(
            streakDays = nextStreak,
            bestStreakDays = bestStreak,
            totalMinutes = newTotalSec / 60,
            todayMinutes = newTodaySec / 60,
            totalPagesRead = prefs.getInt("total_pages", 0),
            lastReadDate = today
        )
    }

    fun incrementPageTurn() {
        val nextPages = prefs.getInt("total_pages", 0) + 1
        prefs.edit().putInt("total_pages", nextPages).apply()
        _state.value = _state.value.copy(totalPagesRead = nextPages)
    }

    fun restoreStats(
        streakDays: Int,
        bestStreakDays: Int,
        totalMinutes: Int,
        totalPagesRead: Int,
        lastReadDate: String
    ) {
        val cur = _state.value
        val mergedBest = maxOf(cur.bestStreakDays, bestStreakDays, streakDays)
        val mergedStreak = maxOf(cur.streakDays, streakDays)
        val mergedTotalSec = maxOf(prefs.getInt("total_sec", 0), totalMinutes.coerceAtLeast(0) * 60)
        val mergedPages = maxOf(cur.totalPagesRead, totalPagesRead.coerceAtLeast(0))
        val mergedDate = if (lastReadDate > cur.lastReadDate) lastReadDate else cur.lastReadDate

        prefs.edit()
            .putInt("streak_days", mergedStreak)
            .putInt("best_streak", mergedBest)
            .putInt("total_sec", mergedTotalSec)
            .putInt("total_pages", mergedPages)
            .putString("last_date", mergedDate)
            .apply()

        _state.value = cur.copy(
            streakDays = mergedStreak,
            bestStreakDays = mergedBest,
            totalMinutes = mergedTotalSec / 60,
            totalPagesRead = mergedPages,
            lastReadDate = mergedDate
        )
    }
}
