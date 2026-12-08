package com.reyaz.islamiccalendar.data.calendar

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

class CacheExpiryTest {

    private lateinit var savedLocale: Locale

    @Before
    fun saveLocale() {
        savedLocale = Locale.getDefault()
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(savedLocale)
    }

    private fun millis(y: Int, m: Int, d: Int, h: Int, min: Int, s: Int, zone: TimeZone) =
        LocalDateTime(y, m, d, h, min, s).toInstant(zone).toEpochMilliseconds()

    @Test
    fun `expiry is one second before midnight on the last day`() {
        val utc = TimeZone.UTC

        assertEquals(millis(2025, 7, 25, 23, 59, 59, utc), cacheExpiryMillis("25-07-2025", utc))
    }

    @Test
    fun `expiry uses the given time zone`() {
        val kolkata = TimeZone.of("Asia/Kolkata")

        val expiry = cacheExpiryMillis("25-07-2025", kolkata)

        assertEquals(millis(2025, 7, 25, 23, 59, 59, kolkata), expiry)
        assertEquals(millis(2025, 7, 25, 18, 29, 59, TimeZone.UTC), expiry)
    }

    @Test
    fun `expiry does not depend on the device locale`() {
        val utc = TimeZone.UTC
        val expected = millis(2025, 7, 25, 23, 59, 59, utc)

        for (tag in listOf("en-US", "ar-SA", "ur-PK", "hi-IN", "tr-TR", "fa-IR")) {
            Locale.setDefault(Locale.forLanguageTag(tag))
            assertEquals("locale $tag", expected, cacheExpiryMillis("25-07-2025", utc))
        }
    }

    @Test
    fun `expiry handles year end`() {
        val utc = TimeZone.UTC

        assertEquals(millis(2025, 12, 31, 23, 59, 59, utc), cacheExpiryMillis("31-12-2025", utc))
    }

    @Test
    fun `missing or malformed dates give null`() {
        val utc = TimeZone.UTC

        assertNull(cacheExpiryMillis(null, utc))
        assertNull(cacheExpiryMillis("", utc))
        assertNull(cacheExpiryMillis("2025-07-25x", utc))
        assertNull(cacheExpiryMillis("25/07/2025", utc))
        assertNull(cacheExpiryMillis("32-07-2025", utc))
        assertNull(cacheExpiryMillis("29-02-2025", utc))
    }

    @Test
    fun `cache is valid before expiry and invalid at or after it`() {
        val expiry = cacheExpiryMillis("25-07-2025", TimeZone.UTC)!!

        assertTrue(isCacheValid(expiry - 1, expiry))
        assertFalse(isCacheValid(expiry, expiry))
        assertFalse(isCacheValid(expiry + 1, expiry))
    }

    @Test
    fun `cache expires one second after the last day ends`() {
        val utc = TimeZone.UTC
        val expiry = cacheExpiryMillis("25-07-2025", utc)!!

        assertTrue(isCacheValid(millis(2025, 7, 25, 23, 59, 58, utc), expiry))
        assertFalse(isCacheValid(millis(2025, 7, 26, 0, 0, 0, utc), expiry))
    }

    @Test
    fun `no stored expiry means the cache is never valid`() {
        // PrefDataStore returns 0 when nothing is stored, and a failed parse stores 0.
        assertFalse(isCacheValid(System.currentTimeMillis(), 0L))
    }
}
