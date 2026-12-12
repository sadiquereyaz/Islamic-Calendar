package com.reyaz.islamiccalendar.data.repository

import android.content.Context
import android.util.Log
import com.reyaz.islamiccalendar.data.calendar.buildCalendarGrid
import com.reyaz.islamiccalendar.data.calendar.findTodayIndex
import com.reyaz.islamiccalendar.data.calendar.shiftHijriMonth
import com.reyaz.islamiccalendar.data.calendar.toAlAdhanDate
import com.reyaz.islamiccalendar.data.calendar.withHijriAdjustment
import com.reyaz.islamiccalendar.data.local.PrefDataStore.PrefDataStore
import com.reyaz.islamiccalendar.data.local.dao.CalendarDao
import com.reyaz.islamiccalendar.data.local.entity.CalMonthEntity
import com.reyaz.islamiccalendar.data.mapper.toEntity
import com.reyaz.islamiccalendar.data.remote.api.AlAdhanApiService
import com.reyaz.islamiccalendar.data.remote.dto.HijriCalendarWithGeorgianDto
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import com.reyaz.islamiccalendar.domain.repository.CalendarRepository
import com.reyaz.islamiccalendar.utils.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import java.util.concurrent.CancellationException

private const val TAG = "CALENDAR_REPOSITORY_IMPL"

class CalendarRepositoryImpl(
    private val apiService: AlAdhanApiService,
    private val calendarDao: CalendarDao,
    private val appContext: Context,
    private val dataStore: PrefDataStore
) : CalendarRepository {

    override fun observeCalendar(month: Int?, year: Int?): Flow<Result<CompleteCalendar>> = flow {
        try {
            val hijriAdjustment = dataStore.hijriAdjustment.first()
            val today = Clock.System.now()
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date

            val (targetMonth, targetYear) =
                if (month != null && year != null) month to year
                else hijriMonthOf(today.plus(hijriAdjustment, DateTimeUnit.DAY))

            getHijriCalendarWithGeorgianAndSave(targetMonth, targetYear)

            // Fetch and cache leading, current, trailing months in parallel
            val leadingMonthYear = shiftHijriMonth(targetMonth, targetYear, -1)
            val trailingMonthYear = shiftHijriMonth(targetMonth, targetYear, 1)

            coroutineScope {
                val fetchResults = listOf(
                    async {
                        getHijriCalendarWithGeorgianAndSave(
                            leadingMonthYear.first,
                            leadingMonthYear.second
                        )
                    },

                    async {
                        getHijriCalendarWithGeorgianAndSave(
                            trailingMonthYear.first,
                            trailingMonthYear.second
                        )
                    }
                ).map { it.await() }

                if (fetchResults.any { it.isFailure }) {
                    Log.d(TAG, "Calendar fetch failed}")
                    emit(Result.failure(Exception("Calendar fetch failed")))
                    return@coroutineScope
//                    throw Exception("No Internet")
                }
            }

            val localCurrentDates = calendarDao.getMonthWithDates(targetMonth, targetYear)
            val localLeadingDates =
                calendarDao.getMonthWithDates(leadingMonthYear.first, leadingMonthYear.second)
            val localTrailingDates =
                calendarDao.getMonthWithDates(trailingMonthYear.first, trailingMonthYear.second)

            // Generate 5-row calendar grid starting Monday
            if (localCurrentDates == null || localLeadingDates == null || localTrailingDates == null) {
                throw IllegalStateException("Please connect to internet and try again")
            }

            val calendarGrid = buildCalendarGrid(
                leading = localLeadingDates.dates.withHijriAdjustment(hijriAdjustment),
                current = localCurrentDates.dates.withHijriAdjustment(hijriAdjustment),
                trailing = localTrailingDates.dates.withHijriAdjustment(hijriAdjustment)
            )
            val currentHijriMonthDayIndex: Int? = findTodayIndex(calendarGrid, today)

            //Log.d(TAG, "Current Hijri Month Day Index: $currentHijriMonthDayIndex")

            emit(
                Result.success(
                    CompleteCalendar(
                        hijriMonth = targetMonth,
                        hijriMonthNames = listOf(localLeadingDates, localCurrentDates, localTrailingDates)
                            .associate { it.month.month to it.month.monthName },
//                        hijriYear = localCurrentDates.month.year,
                        hijriYear = targetYear,
                        dateList = calendarGrid,
                        currentHijriMonthDayIndex = currentHijriMonthDayIndex
                    )
                )
            )

        } catch (e: Exception) {
            Log.e(TAG, "observeCalendar error", e)
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    override fun observeHijriAdjustment(): Flow<Int> = dataStore.hijriAdjustment

    override suspend fun setHijriAdjustment(days: Int) = dataStore.setHijriAdjustment(days)

    override fun observeSwipeHintSeen(): Flow<Boolean> = dataStore.swipeHintSeen

    override suspend fun setSwipeHintSeen() = dataStore.setSwipeHintSeen()

    /**
     * The Hijri (month, year) containing [date] in the standard calendar. Cached days answer
     * this offline; otherwise one gToH call gives both values.
     */
    private suspend fun hijriMonthOf(date: LocalDate): Pair<Int, Int> {
        calendarDao.getDate(date.toAlAdhanDate())?.let { cached ->
            val (_, month, year) = cached.hijriDate.split("-").map { it.toInt() }
            return month to year
        }
        if (!NetworkUtils.isInternetAvailable(appContext)) {
            throw IllegalStateException("No internet connection")
        }
        val response = apiService.gregorianToHijri(date.toAlAdhanDate())
        if (!response.isSuccessful) {
            throw IllegalStateException("Today's Hijri date fetch failed: ${response.code()}")
        }
        val hijri = response.body()?.data?.hijri
        val month = hijri?.month?.number ?: throw IllegalStateException("Null current month")
        val year = hijri.year?.toIntOrNull() ?: throw IllegalStateException("Null current year")
        return month to year
    }

    override suspend fun getHijriCalendarWithGeorgianAndSave(
        month: Int,
        year: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val isExists = calendarDao.isCalExists(month, year)

            if (isExists) {
                Log.d(TAG, "Cache Present")
                return@withContext Result.success(Unit)
            }

            Log.d(TAG, "No Cache Present")

            if (!NetworkUtils.isInternetAvailable(appContext)) {
                throw Exception("No internet connection")
            }
            Log.d(TAG, "Fetching from server")
            val calendarResult = apiService.getHijriCalendarWithGeorgian(
                month = month,
                year = year
            )

            if (calendarResult.isSuccessful) {
                val calendarData = calendarResult.body()?.data
                    ?: throw IllegalStateException("Null calendar data")
                val monthName = calendarData.firstOrNull()?.hijri?.month?.en
                    ?: throw IllegalStateException("Null month name")

                storeMonthWithDates(
                    hijriMonth = month,
                    hijriYear = year,
                    hijriMonthName = monthName,
                    dtoList = calendarData
                )
                return@withContext Result.success(Unit)
            } else {
                throw IllegalStateException("Calendar fetch failed: ${calendarResult.code()}")
            }

        } catch (e: Exception) {
            Log.e(TAG, "getHijriCalendarWithGeorgian error", e)
            Result.failure(Exception("Error while fetching for $month, $year : $e"))
        }
    }

    private suspend fun storeMonthWithDates(
        hijriMonth: Int,
        hijriYear: Int,
        hijriMonthName: String,
        dtoList: List<HijriCalendarWithGeorgianDto>
    ) {
        val monthId = "${hijriMonth}_${hijriYear}"
        val monthEntity = CalMonthEntity(
            id = monthId,
            month = hijriMonth,
            monthName = hijriMonthName,
            year = hijriYear
        )
        calendarDao.insertMonth(monthEntity)
        val dateEntities = dtoList.map { it.toEntity(monthId) }
        calendarDao.insertDates(dateEntities)
    }
}
