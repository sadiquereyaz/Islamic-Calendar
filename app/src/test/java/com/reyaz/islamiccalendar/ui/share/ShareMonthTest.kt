package com.reyaz.islamiccalendar.ui.share

import com.reyaz.islamiccalendar.domain.model.CalDate
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareMonthTest {

    private fun day(month: String, year: Int, isIncluded: Boolean = true) = CalDate(
        weekday = "",
        hijriDate = 1,
        hijriMonth = 7,
        hijriYear = 1448,
        gregorianDate = 1,
        gregorianMonthName = month,
        gregorianYear = year,
        holidays = emptyList(),
        isIncluded = isIncluded
    )

    private val monthNames = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula",
        "Jumada al-Akhirah", "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-Qadah",
        "Dhu al-Hijjah"
    )

    private fun calendar(vararg days: CalDate) = CompleteCalendar(
        hijriMonth = 7,
        hijriMonthNames = mapOf(6 to "Jumada II", 7 to "Rajab"),
        hijriYear = 1448,
        currentHijriMonthDayIndex = null,
        dateList = days.toList()
    )

    @Test
    fun `heading names the month being shared`() {
        assertEquals("Rajab 1448", calendar().title(monthNames))
    }

    @Test
    fun `range spans the Gregorian months and leaves out padding days`() {
        val calendar = calendar(
            day("November", 2026, isIncluded = false),
            day("December", 2026),
            day("December", 2026),
            day("January", 2027),
            day("February", 2027, isIncluded = false)
        )

        assertEquals("December 2026 - January 2027", calendar.gregorianRange())
    }

    @Test
    fun `text has the month, the app and its download link`() {
        val text = calendar(day("December", 2026)).shareText(
            monthNames = monthNames,
            gregorianMonthName = { it },
            appDetails = "Islamic Calendar\nDownload: https://play.google.com/store/apps/details?id=com.reyaz.islamiccalendar"
        )

        assertTrue(text, text.startsWith("Rajab 1448 (December 2026)"))
        assertTrue(text, text.contains("Islamic Calendar"))
        assertTrue(
            text,
            text.endsWith("https://play.google.com/store/apps/details?id=com.reyaz.islamiccalendar")
        )
    }
}
