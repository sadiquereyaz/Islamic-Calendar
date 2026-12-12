package com.reyaz.islamiccalendar.data.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab

/** How Fajr and Isha are calculated. [AUTO] picks the one used in the user's country. */
enum class PrayerMethod(val adhan: CalculationMethod?) {
    AUTO(null),
    KARACHI(CalculationMethod.KARACHI),
    MUSLIM_WORLD_LEAGUE(CalculationMethod.MUSLIM_WORLD_LEAGUE),
    UMM_AL_QURA(CalculationMethod.UMM_AL_QURA),
    EGYPTIAN(CalculationMethod.EGYPTIAN),
    NORTH_AMERICA(CalculationMethod.NORTH_AMERICA),
    MOON_SIGHTING_COMMITTEE(CalculationMethod.MOON_SIGHTING_COMMITTEE),
    DUBAI(CalculationMethod.DUBAI),
    KUWAIT(CalculationMethod.KUWAIT),
    QATAR(CalculationMethod.QATAR),
    SINGAPORE(CalculationMethod.SINGAPORE);

    /** This method, or the one for [countryCode] when it is [AUTO]. Never [AUTO]. */
    fun resolve(countryCode: String): PrayerMethod =
        if (this != AUTO) this else RegionDefaults.method(countryCode)

    companion object {
        fun fromName(name: String?): PrayerMethod = entries.firstOrNull { it.name == name } ?: AUTO
    }
}

/** Decides when Asr begins. Hanafi waits until a shadow is twice an object's length. */
enum class AsrMadhab(val adhan: Madhab?) {
    AUTO(null),
    HANAFI(Madhab.HANAFI),
    SHAFI(Madhab.SHAFI);

    fun resolve(countryCode: String): AsrMadhab =
        if (this != AUTO) this else RegionDefaults.madhab(countryCode)

    companion object {
        fun fromName(name: String?): AsrMadhab = entries.firstOrNull { it.name == name } ?: AUTO
    }
}

/** What most Muslims in a country follow, by ISO 3166 country code. */
internal object RegionDefaults {
    private val KARACHI = setOf("PK", "IN", "BD", "AF", "NP", "LK")
    private val UMM_AL_QURA = setOf("SA", "YE", "BH", "OM")
    private val EGYPTIAN = setOf("EG", "SD", "LY", "SY", "IQ", "LB", "JO", "PS", "DZ", "TN", "MA")
    private val NORTH_AMERICA = setOf("US", "CA")
    private val SINGAPORE = setOf("SG", "MY", "ID", "BN")
    private val HANAFI = setOf("PK", "IN", "BD", "AF", "NP", "TR", "AZ", "UZ", "TJ", "KZ", "KG", "TM")

    fun method(countryCode: String): PrayerMethod = when (countryCode.uppercase()) {
        in KARACHI -> PrayerMethod.KARACHI
        in UMM_AL_QURA -> PrayerMethod.UMM_AL_QURA
        in EGYPTIAN -> PrayerMethod.EGYPTIAN
        in NORTH_AMERICA -> PrayerMethod.NORTH_AMERICA
        in SINGAPORE -> PrayerMethod.SINGAPORE
        "AE" -> PrayerMethod.DUBAI
        "KW" -> PrayerMethod.KUWAIT
        "QA" -> PrayerMethod.QATAR
        "GB", "IE" -> PrayerMethod.MOON_SIGHTING_COMMITTEE
        else -> PrayerMethod.MUSLIM_WORLD_LEAGUE
    }

    fun madhab(countryCode: String): AsrMadhab =
        if (countryCode.uppercase() in HANAFI) AsrMadhab.HANAFI else AsrMadhab.SHAFI
}
