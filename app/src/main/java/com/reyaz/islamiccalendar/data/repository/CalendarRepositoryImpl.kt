package com.reyaz.islamiccalendar.data.repository

import android.content.Context
import android.util.Log
import com.reyaz.islamiccalendar.data.calendar.buildCalendarGrid
import com.reyaz.islamiccalendar.data.calendar.cacheExpiryMillis
import com.reyaz.islamiccalendar.data.calendar.findTodayIndex
import com.reyaz.islamiccalendar.data.calendar.isCacheValid
import com.reyaz.islamiccalendar.data.calendar.shiftHijriMonth
import com.reyaz.islamiccalendar.data.local.PrefDataStore.PrefDataStore
import com.reyaz.islamiccalendar.data.local.dao.CalendarDao
import com.reyaz.islamiccalendar.data.local.entity.CalMonthEntity
import com.reyaz.islamiccalendar.data.mapper.toEntity
import com.reyaz.islamiccalendar.data.remote.api.AlAdhanApiService
import com.reyaz.islamiccalendar.data.remote.dto.HijriCalendarWithGeorgianDto
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import com.reyaz.islamiccalendar.domain.repository.CalendarRepository
import com.reyaz.islamiccalendar.utils.NetworkUtils
import com.reyaz.islamiccalendar.utils.toFormattedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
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
            var targetMonth = month
            var targetYear = year
            var shouldSaveExpiry = false

            if (targetMonth == null || targetYear == null) {        // current month calendar showing
                val currTime = System.currentTimeMillis()
                val dataExpiredTime = dataStore.expiredTimestamp.first()
//                Log.d(TAG, "Data Expired Time: ${dataExpiredTime.toFormattedDateTime()} and Current Time: ${currTime.toFormattedDateTime()}")
                if (isCacheValid(currTime, dataExpiredTime)) {
                    targetMonth = dataStore.hijriMonth.first()
                    targetYear = dataStore.hijriYear.first()
//                    Log.d(TAG, "Month : ${month}")
                } else {
//                    Log.d(TAG, "Expired!")
                    shouldSaveExpiry = true
                }
            }

            coroutineScope {
                if (targetMonth == null || targetYear == null) {
                    if (!NetworkUtils.isInternetAvailable(appContext)) {
                        emit(Result.failure(Exception("No internet connection")))
                        throw Exception("No internet available")
                    }
                    val currentMonthDeferred = async { apiService.getCurrentIslamicMonth() }
                    val currentYearDeferred = async { apiService.getCurrentIslamicYear() }

                    val monthResponse = currentMonthDeferred.await()
                    val yearResponse = currentYearDeferred.await()
                    if (monthResponse.isSuccessful && yearResponse.isSuccessful) {
                        targetMonth = monthResponse.body()?.data
                            ?: throw IllegalStateException("Null current month")
                        targetYear = yearResponse.body()?.data
                            ?: throw IllegalStateException("Null current year")
                    } else {
                        throw IllegalStateException("Month/year fetch failed: month=${monthResponse.code()}, year=${yearResponse.code()}")
                    }

                    dataStore.setCurrHijriMonth(targetMonth!!)
                    dataStore.setCurrHijriYear(targetYear!!)

                    //Log.d(TAG, "Month: $targetMonth, Year: $targetYear")
                }
                Log.d(TAG, "Out from coroutine")

                // current calendar fetching
                getHijriCalendarWithGeorgianAndSave(targetMonth!!, targetYear!!, shouldSaveExpiry)
            }


            if (targetMonth == null || targetYear == null) throw IllegalStateException("Null month or year")
            // Fetch and cache leading, current, trailing months in parallel
            val leadingMonthYear = shiftHijriMonth(targetMonth!!, targetYear!!, -1)
            val trailingMonthYear = shiftHijriMonth(targetMonth!!, targetYear!!, 1)

            coroutineScope {
                val fetchResults = listOf(
                    async {
                        getHijriCalendarWithGeorgianAndSave(
                            leadingMonthYear.first,
                            leadingMonthYear.second,
                            shouldSaveExpiry = false
                        )
                    },

                    async {
                        getHijriCalendarWithGeorgianAndSave(
                            trailingMonthYear.first,
                            trailingMonthYear.second,
                            shouldSaveExpiry = false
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

            val localCurrentDates = calendarDao.getMonthWithDates(targetMonth!!, targetYear!!)
            val localLeadingDates =
                calendarDao.getMonthWithDates(leadingMonthYear.first, leadingMonthYear.second)
            val localTrailingDates =
                calendarDao.getMonthWithDates(trailingMonthYear.first, trailingMonthYear.second)

            // Generate 5-row calendar grid starting Monday
            if (localCurrentDates == null || localLeadingDates == null || localTrailingDates == null) {
                throw IllegalStateException("Please connect to internet and try again")
            }

            val calendarGrid = buildCalendarGrid(
                leading = localLeadingDates.dates,
                current = localCurrentDates.dates,
                trailing = localTrailingDates.dates
            )
            val today = Clock.System.now()
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date
            val currentHijriMonthDayIndex: Int? = findTodayIndex(calendarGrid, today)

            //Log.d(TAG, "Current Hijri Month Day Index: $currentHijriMonthDayIndex")

            emit(
                Result.success(
                    CompleteCalendar(
                        hijriMonth = targetMonth!!,
                        hijriMonthName = localCurrentDates.month.monthName,
//                        hijriYear = localCurrentDates.month.year,
                        hijriYear = targetYear!!,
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

    override suspend fun getHijriCalendarWithGeorgianAndSave(
        month: Int,
        year: Int,
        shouldSaveExpiry: Boolean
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
            val calendarResult = apiService.getHijriCalendarWithGeorgian(month, year)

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
                if (shouldSaveExpiry) {
                    val timestampMillis =
                        cacheExpiryMillis(calendarData.lastOrNull()?.gregorian?.date)
//                    val lastGregorianDate = calendarData.lastOrNull()?.gregorian?.date?.take(2)?.toInt() ?: 0
//                    val lastGregorianMonth = calendarData.lastOrNull()?.gregorian?.month?.number
//                    val expiryTimeStamp = System.currentTimeMillis() + (lastGregorianDate * 24 * 60 * 60 * 1000)
                    dataStore.setExpiryDate(timestampMillis ?: 0)
//                    Log.d(TAG, "Expiry date set to: $expiryTimeStamp")
                }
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
