package com.reyaz.islamiccalendar.data.prayer

/**
 * How Fajr and Isha are calculated: the sun's angle below the horizon at dawn and at nightfall,
 * or for Isha a fixed time after Maghrib. [AUTO] picks the one used in the user's country.
 */
enum class PrayerMethod(
    val fajrAngle: Double,
    val ishaAngle: Double,
    /** Minutes after Maghrib, used instead of [ishaAngle] when above 0. */
    val ishaIntervalMinutes: Int = 0
) {
    AUTO(Double.NaN, Double.NaN),
    KARACHI(18.0, 18.0),
    MUSLIM_WORLD_LEAGUE(18.0, 17.0),
    UMM_AL_QURA(18.5, 0.0, ishaIntervalMinutes = 90),
    EGYPTIAN(19.5, 17.5),
    NORTH_AMERICA(15.0, 15.0),
    MOON_SIGHTING_COMMITTEE(18.0, 18.0),
    DUBAI(18.2, 18.2),
    KUWAIT(18.0, 17.5),
    QATAR(18.0, 0.0, ishaIntervalMinutes = 90),
    SINGAPORE(20.0, 18.0);

    /** This method, or the one for [countryCode] when it is [AUTO]. Never [AUTO]. */
    fun resolve(countryCode: String): PrayerMethod =
        if (this != AUTO) this else RegionDefaults.method(countryCode)

    companion object {
        fun fromName(name: String?): PrayerMethod = entries.firstOrNull { it.name == name } ?: AUTO
    }
}

/** Decides when Asr begins: when a shadow is [shadowFactor] times an object's length, plus its noon shadow. */
enum class AsrMadhab(val shadowFactor: Int) {
    AUTO(0),
    HANAFI(2),
    SHAFI(1);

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
