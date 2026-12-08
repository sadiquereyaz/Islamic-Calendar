package com.reyaz.islamiccalendar.data.remote.api

import com.reyaz.islamiccalendar.data.remote.dto.AlAdhanResponse
import com.reyaz.islamiccalendar.data.remote.dto.HijriCalendarWithGeorgianDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * AlAdhan only honours `adjustment` with `calendarMethod=MATHEMATICAL`; the default
 * method (High Judiciary Council of Saudi Arabia) ignores it. Null values are left out
 * of the request, so passing null for both keeps the API's default behaviour.
 */
interface AlAdhanApiService {
    @GET("currentIslamicMonth")
    suspend fun getCurrentIslamicMonth(
        @Query("calendarMethod") calendarMethod: String? = null,
        @Query("adjustment") adjustment: Int? = null
    ): Response<AlAdhanResponse<Int>>

    @GET("currentIslamicYear")
    suspend fun getCurrentIslamicYear(
        @Query("calendarMethod") calendarMethod: String? = null,
        @Query("adjustment") adjustment: Int? = null
    ): Response<AlAdhanResponse<Int>>

    @GET("hToGCalendar/{month}/{year}")
    suspend fun getHijriCalendarWithGeorgian(
        @Path("month") month: Int,
        @Path("year") year: Int,
        @Query("calendarMethod") calendarMethod: String? = null,
        @Query("adjustment") adjustment: Int? = null
    ): Response<AlAdhanResponse<List<HijriCalendarWithGeorgianDto>>>

    companion object {
        const val CALENDAR_METHOD_MATHEMATICAL = "MATHEMATICAL"
    }
}
