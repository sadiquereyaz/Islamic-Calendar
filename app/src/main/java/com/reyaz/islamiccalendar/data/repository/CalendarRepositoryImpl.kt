package com.reyaz.islamiccalendar.data.repository

import android.content.Context
import android.util.Log
import com.reyaz.islamiccalendar.data.local.PrefDataStore.PrefDataStore
import com.reyaz.islamiccalendar.data.local.dao.CalendarDao
import com.reyaz.islamiccalendar.data.local.entity.CalMonthEntity
import com.reyaz.islamiccalendar.data.local.entity.MonthWithDates
import com.reyaz.islamiccalendar.data.mapper.toEntity
import com.reyaz.islamiccalendar.data.remote.api.AlAdhanApiService
import com.reyaz.islamiccalendar.data.remote.dto.HijriCalendarWithGeorgianDto
import com.reyaz.islamiccalendar.domain.model.CalDate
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
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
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
            val hijriAdjustment = dataStore.hijriAdjustment.first()
            val calendarMethod = calendarMethodFor(hijriAdjustment)
            val adjustmentParam = hijriAdjustment.takeIf { calendarMethod != null }

            if (targetMonth == null || targetYear == null) {        // current month calendar showing
                val currTime = System.currentTimeMillis()
                val dataExpiredTime = dataStore.expiredTimestamp.first()
//                Log.d(TAG, "Data Expired Time: ${dataExpiredTime.toFormattedDateTime()} and Current Time: ${currTime.toFormattedDateTime()}")
                if (currTime < dataExpiredTime) {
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
                    val currentMonthDeferred = async { apiService.getCurrentIslamicMonth(calendarMethod, adjustmentParam) }
                    val currentYearDeferred = async { apiService.getCurrentIslamicYear(calendarMethod, adjustmentParam) }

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
                getHijriCalendarWithGeorgianAndSave(
                    targetMonth!!,
                    targetYear!!,
                    shouldSaveExpiry,
                    hijriAdjustment
                )
            }


            if (targetMonth == null || targetYear == null) throw IllegalStateException("Null month or year")
            // Fetch and cache leading, current, trailing months in parallel
            val leadingMonthYear = adjustMonthYear(targetMonth!! - 1, targetYear!!)
            val trailingMonthYear = adjustMonthYear(targetMonth!! + 1, targetYear!!)

            coroutineScope {
                val fetchResults = listOf(
                    async {
                        getHijriCalendarWithGeorgianAndSave(
                            leadingMonthYear.first,
                            leadingMonthYear.second,
                            shouldSaveExpiry = false,
                            hijriAdjustment = hijriAdjustment
                        )
                    },

                    async {
                        getHijriCalendarWithGeorgianAndSave(
                            trailingMonthYear.first,
                            trailingMonthYear.second,
                            shouldSaveExpiry = false,
                            hijriAdjustment = hijriAdjustment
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

            val calendarGrid = generateCalendarGrid(
                currentCal = localCurrentDates,
                leadingCal = localLeadingDates,
                trailingCal = localTrailingDates
            )
            val currentHijriMonthDayIndex: Int? = getTodaysIndex(calendarGrid)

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

    override fun observeHijriAdjustment(): Flow<Int> = dataStore.hijriAdjustment

    override suspend fun setHijriAdjustment(days: Int): Unit = withContext(Dispatchers.IO) {
        if (dataStore.hijriAdjustment.first() == days) return@withContext
        // Cached months were fetched with the old adjustment, so drop them.
        calendarDao.clearAll()
        dataStore.setHijriAdjustment(days)
    }

    /**
     * AlAdhan's default calendar method ignores `adjustment`, so a non-zero adjustment
     * switches to the MATHEMATICAL method, which accepts it. With no adjustment the
     * API default is kept, so users who never touch the setting see no change.
     */
    private fun calendarMethodFor(hijriAdjustment: Int): String? =
        if (hijriAdjustment != 0) AlAdhanApiService.CALENDAR_METHOD_MATHEMATICAL else null

    private fun getTodaysIndex(
        calendarGrid: List<CalDate>
    ): Int? {

        val calendar = Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
        // all three are of gregorian type
        val sysDayOfMonth = calendar.dayOfMonth
        val sysMonthName = calendar.month.name
        val sysYear = calendar.year
        val currentHijriMonthDayIndex: Int? = calendarGrid.indexOfFirst { calDate ->
//            Log.d(TAG, "${calDate.gregorianMonthName} == ${sysMonthName} ")
            calDate.isIncluded && calDate.gregorianDate == sysDayOfMonth && calDate.gregorianMonthName.equals(
                sysMonthName,
                ignoreCase = true
            )
                    && calDate.gregorianYear == sysYear
        }.takeIf { it != -1 }
        return currentHijriMonthDayIndex
    }

    private fun adjustMonthYear(month: Int, year: Int): Pair<Int, Int> {
        return when {
            month <= 0 -> Pair(12, year - 1)
            month > 12 -> Pair(1, year + 1)
            else -> Pair(month, year)
        }
    }

    private fun generateCalendarGrid(
        leadingCal: MonthWithDates,
        currentCal: MonthWithDates,
        trailingCal: MonthWithDates
    ): List<CalDate> {

        val firstDayOfWeek = currentCal.dates.first().weekday
        val dayOfWeekMap = mapOf(
            "Sunday" to 0, "Monday" to 1, "Tuesday" to 2, "Wednesday" to 3,
            "Thursday" to 4, "Friday" to 5, "Saturday" to 6
        )
        val startOffset = (dayOfWeekMap[firstDayOfWeek] ?: 0) - 1
        val leadingRequired = if (startOffset < 0) 6 else startOffset

        val result = mutableListOf<CalDate>()

        // Fill leading days
        val leadingToShow = leadingCal.dates.takeLast(leadingRequired).map {
            it.toEntity(isIncluded = false)
        }
        result.addAll(leadingToShow)

        // Fill current month
        val currentToShow = currentCal.dates.map {
            it.toEntity(isIncluded = true)
        }
        result.addAll(currentToShow)

        // Fill trailing days
        val totalSoFar = result.size
        val remainder = totalSoFar % 7
        val trailingRequired = if (remainder == 0) 0 else (7 - remainder)

//        Log.d(TAG, "Leading: ${leadingToShow.size}, Current: ${currentToShow.size}, Result so far: $totalSoFar, TrailingRequired: $trailingRequired")

        val trailingToShow = trailingCal.dates.take(trailingRequired).map {
            it.toEntity(isIncluded = false)
        }
        result.addAll(trailingToShow)

        return result
    }

    override suspend fun getHijriCalendarWithGeorgianAndSave(
        month: Int,
        year: Int,
        shouldSaveExpiry: Boolean,
        hijriAdjustment: Int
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
                year = year,
                calendarMethod = calendarMethodFor(hijriAdjustment),
                adjustment = hijriAdjustment.takeIf { it != 0 }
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
                if (shouldSaveExpiry) {
                    val timestampMillis = calendarData.lastOrNull()?.gregorian?.date
                        ?.let { endOfDayMillis(it) }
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

    /**
     * Converts an AlAdhan gregorian date ("dd-MM-yyyy") to epoch millis at 23:59:59
     * in the device time zone. Parsed by hand so the result does not depend on the
     * device locale (SimpleDateFormat with an AM/PM pattern fails in many locales).
     */
    private fun endOfDayMillis(gregorianDate: String): Long? {
        val parts = gregorianDate.trim().split("-")
        if (parts.size != 3) return null
        val day = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val year = parts[2].toIntOrNull() ?: return null
        return try {
            LocalDateTime(year, month, day, 23, 59, 59)
                .toInstant(TimeZone.currentSystemDefault())
                .toEpochMilliseconds()
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Invalid gregorian date: $gregorianDate", e)
            null
        }
    }

}
