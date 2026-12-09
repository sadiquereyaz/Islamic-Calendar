package com.reyaz.islamiccalendar.data.remote

import com.reyaz.islamiccalendar.data.remote.dto.AlAdhanResponse
import com.reyaz.islamiccalendar.data.remote.dto.HijriCalendarWithGeorgianDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Test

/** Decodes trimmed copies of real AlAdhan responses (Dec 2026) the way the Retrofit converter does. */
class AlAdhanDecodingTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    private fun day(g: String, h: String, weekday: String, holidays: String) = """
        {"hijri":{"date":"$h","format":"DD-MM-YYYY","day":"1","weekday":{"en":"Al Arba'a","ar":"الاربعاء"},
         "month":{"number":6,"en":"Jumādá al-ākhirah","ar":"جُمادى الآخرة","days":29},"year":"1448",
         "designation":{"abbreviated":"AH","expanded":"Anno Hegirae"},"holidays":$holidays,"adjustedHolidays":[],"method":"HJCoSA"},
         "gregorian":{"date":"$g","format":"DD-MM-YYYY","day":"11","weekday":{"en":"$weekday"},
         "month":{"number":11,"en":"November"},"year":"2026","designation":{"abbreviated":"AD","expanded":"Anno Domini"},"lunarSighting":false}}
    """

    @Suppress("UNCHECKED_CAST")
    private fun <T> decode(type: java.lang.reflect.Type, body: String): T =
        json.decodeFromString(json.serializersModule.serializer(type), body) as T

    @Test
    fun `month calendar keeps only the fields the app reads`() {
        val body = """{"code":200,"status":"OK","data":[${day("11-11-2026", "01-06-1448", "Wednesday", "[]")},
            ${day("13-11-2026", "03-06-1448", "Friday", "[\"Some holiday\"]")}]}"""
        val type = object : TypeToken<AlAdhanResponse<List<HijriCalendarWithGeorgianDto>>>() {}.type
        val data = decode<AlAdhanResponse<List<HijriCalendarWithGeorgianDto>>>(type, body).data!!

        assertEquals(2, data.size)
        assertEquals("11-11-2026", data[0].gregorian?.date)
        assertEquals("Wednesday", data[0].gregorian?.weekday?.en)
        assertEquals("November", data[0].gregorian?.month?.en)
        assertEquals("01-06-1448", data[0].hijri?.date)
        assertEquals("Jumādá al-ākhirah", data[0].hijri?.month?.en)
        assertEquals(emptyList<String>(), data[0].hijri?.holidays)
        assertEquals(listOf("Some holiday"), data[1].hijri?.holidays)
    }

    @Test
    fun `gToH gives today's hijri month and year`() {
        val body = """{"code":200,"status":"OK","data":${day("08-12-2026", "28-06-1448", "Tuesday", "[]")}}"""
        val type = object : TypeToken<AlAdhanResponse<HijriCalendarWithGeorgianDto>>() {}.type
        val hijri = decode<AlAdhanResponse<HijriCalendarWithGeorgianDto>>(type, body).data!!.hijri!!

        assertEquals(6, hijri.month?.number)
        assertEquals(1448, hijri.year?.toInt())
    }

    @Test
    fun `null holidays become an empty list`() {
        val body = """{"code":200,"status":"OK","data":[{"hijri":{"date":"01-06-1448","holidays":null},"gregorian":{"date":"11-11-2026"}}]}"""
        val type = object : TypeToken<AlAdhanResponse<List<HijriCalendarWithGeorgianDto>>>() {}.type
        val data = decode<AlAdhanResponse<List<HijriCalendarWithGeorgianDto>>>(type, body).data!!

        assertEquals(emptyList<String>(), data[0].hijri?.holidays)
    }

    /** Captures a full generic type, as Retrofit hands it to the converter. */
    private abstract class TypeToken<T> {
        val type: java.lang.reflect.Type =
            (javaClass.genericSuperclass as java.lang.reflect.ParameterizedType).actualTypeArguments[0]
    }
}
