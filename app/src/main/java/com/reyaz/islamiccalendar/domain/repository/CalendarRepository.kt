package com.reyaz.islamiccalendar.domain.repository

import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import kotlinx.coroutines.flow.Flow

interface CalendarRepository {
    fun observeCalendar(month: Int?, year: Int?): Flow<Result<CompleteCalendar>>
    suspend fun getHijriCalendarWithGeorgianAndSave(month: Int, year: Int,
                                                    shouldSaveExpiry: Boolean,
                                                    hijriAdjustment: Int): Result<Unit>

    /** The saved Hijri date adjustment in days, from -2 to +2. */
    fun observeHijriAdjustment(): Flow<Int>

    /**
     * Saves the adjustment and clears the cached calendar so it is fetched again with it.
     * Returns false, changing nothing, when offline: the cleared months could not be re-fetched.
     */
    suspend fun setHijriAdjustment(days: Int): Boolean

    /** Whether the one-time "swipe to change months" hint has been dismissed. */
    fun observeSwipeHintSeen(): Flow<Boolean>

    suspend fun setSwipeHintSeen()
}
