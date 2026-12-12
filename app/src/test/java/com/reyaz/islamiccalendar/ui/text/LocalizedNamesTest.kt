package com.reyaz.islamiccalendar.ui.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class LocalizedNamesTest {
    @Test
    fun `Gregorian months are named in the given language`() {
        assertEquals("December", gregorianMonthName("December", Locale.ENGLISH))
        assertEquals("décembre", gregorianMonthName("December", Locale.FRENCH))
        assertEquals("Aralık", gregorianMonthName("december", Locale.forLanguageTag("tr")))
    }

    @Test
    fun `an unknown month name is kept`() {
        assertEquals("Smarch", gregorianMonthName("Smarch", Locale.FRENCH))
    }

    @Test
    fun `known holidays are found despite stray spaces, others are left alone`() {
        assertNotNull(holidayRes(" Eid-ul-Fitr "))
        assertNull(holidayRes("Urs of Khalid al-Baghdadi (ق)"))
    }
}
