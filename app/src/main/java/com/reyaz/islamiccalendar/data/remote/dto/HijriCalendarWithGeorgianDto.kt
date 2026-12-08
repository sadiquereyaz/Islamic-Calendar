package com.reyaz.islamiccalendar.data.remote.dto

import kotlinx.serialization.Serializable

/*
 * Only the fields the app reads are declared. AlAdhan sends about 25 per day
 * (Arabic names, designations, formats, method, lunarSighting, adjustedHolidays...);
 * the Json instance in RemoteModule uses ignoreUnknownKeys, so the parser skips them.
 */

/** One day of `hToGCalendar`, and the `data` object of `gToH`. */
@Serializable
data class HijriCalendarWithGeorgianDto(
    val gregorian: Gregorian? = null,
    val hijri: Hijri? = null
)

@Serializable
data class Gregorian(
    /** "dd-MM-yyyy" */
    val date: String? = null,
    val month: NameEn? = null,
    val weekday: NameEn? = null
)

@Serializable
data class Hijri(
    /** "dd-MM-yyyy" */
    val date: String? = null,
    val month: HijriMonth? = null,
    /** AlAdhan sends the year as a string, e.g. "1448". */
    val year: String? = null,
    val holidays: List<String> = emptyList()
)

@Serializable
data class HijriMonth(
    val number: Int? = null,
    val en: String? = null
)

@Serializable
data class NameEn(
    val en: String? = null
)
