package com.reyaz.islamiccalendar.domain.repository

import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import kotlinx.coroutines.flow.Flow

interface CalendarRepository {
    /** Loads a Hijri month, or the month containing today when [month] or [year] is null. */
    suspend fun getCalendar(month: Int?, year: Int?): Result<CompleteCalendar>
    suspend fun getHijriCalendarWithGeorgianAndSave(month: Int, year: Int): Result<Unit>

    /** The saved Hijri date adjustment in days, from -2 to +2. */
    fun observeHijriAdjustment(): Flow<Int>

    /** Saves the adjustment. It is applied when a month is built, so the cache stays valid. */
    suspend fun setHijriAdjustment(days: Int)

    /** Whether the one-time "swipe to change months" hint has been dismissed. */
    fun observeSwipeHintSeen(): Flow<Boolean>

    suspend fun setSwipeHintSeen()
}
