package com.reyaz.islamiccalendar.data.remote.api

import com.reyaz.islamiccalendar.data.remote.dto.AlAdhanResponse
import com.reyaz.islamiccalendar.data.remote.dto.HijriCalendarWithGeorgianDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface AlAdhanApiService {
    /**
     * Converts one Gregorian date ("dd-MM-yyyy") to Hijri. Used to find today's Hijri
     * month and year in a single call.
     */
    @GET("gToH/{date}")
    suspend fun gregorianToHijri(
        @Path("date") date: String
    ): Response<AlAdhanResponse<HijriCalendarWithGeorgianDto>>

    @GET("hToGCalendar/{month}/{year}")
    suspend fun getHijriCalendarWithGeorgian(
        @Path("month") month: Int,
        @Path("year") year: Int
    ): Response<AlAdhanResponse<List<HijriCalendarWithGeorgianDto>>>
}
