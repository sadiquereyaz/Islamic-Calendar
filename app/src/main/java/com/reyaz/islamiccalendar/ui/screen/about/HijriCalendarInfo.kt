package com.reyaz.islamiccalendar.ui.screen.about

/** Text for the "About the app" section of the About screen. */

internal data class Topic(
    val title: String,
    val paragraphs: List<String> = emptyList(),
    val points: List<String> = emptyList()
)

internal data class HijriMonth(val name: String, val note: String? = null)

internal const val APP_INTRO =
    "Islamic Calendar shows the Hijri (Islamic) date side by side with the Gregorian date, " +
        "along with the Islamic holidays of each month. It is simple and free of ads. " +
        "Here is a short guide to how the Hijri calendar works."

internal val HIJRI_TOPICS = listOf(
    Topic(
        title = "What is the Hijri calendar?",
        paragraphs = listOf(
            "The Hijri calendar is the lunar calendar Muslims use to time fasting, Eid, " +
                "Hajj and other acts of worship. Its years are counted from the Hijrah, " +
                "the migration of the Prophet Muhammad ﷺ from Makkah to Madinah in 622 CE. " +
                "That is why years are written with \"AH\" (After Hijrah).",
            "The count from the Hijrah was adopted during the caliphate of Umar ibn al-Khattab " +
                "(may Allah be pleased with him), about 17 years after the migration."
        )
    ),
    Topic(
        title = "A lunar calendar",
        paragraphs = listOf(
            "Each month follows one cycle of the moon. A month begins with the new crescent " +
                "moon (hilal) and has either 29 or 30 days, never more and never less."
        ),
        points = listOf(
            "12 months make a year, as the Quran says (9:36).",
            "A Hijri year has 354 or 355 days.",
            "No extra month is ever added to keep it in step with the seasons."
        )
    ),
    Topic(
        title = "How it differs from the Gregorian calendar",
        paragraphs = listOf(
            "The Gregorian calendar follows the sun: its year has 365 or 366 days and its " +
                "months are fixed in length. The Hijri year is about 11 days shorter."
        ),
        points = listOf(
            "Each year, an Islamic date falls about 11 days earlier in the Gregorian calendar. " +
                "If Ramadan begins on 1 March one year, it begins around 18 or 19 February the next.",
            "Over roughly 33 years, Ramadan and Eid move through every season: summer, " +
                "winter and back again.",
            "Because of this, a Hijri date and a Gregorian date only line up again after many years, " +
                "so the two calendars cannot be converted with a fixed offset."
        )
    ),
    Topic(
        title = "When does the day change?",
        paragraphs = listOf(
            "In the Islamic calendar, a new day begins at sunset (Maghrib), not at midnight. " +
                "The night comes before its day.",
            "So the evening before a date already belongs to it. For example, the first " +
                "Taraweeh prayer is held on the night before the first fast of Ramadan, and " +
                "the night of Eid begins at sunset on the last day of Ramadan.",
            "This app shows the Hijri date for the daytime of each Gregorian date. After Maghrib, " +
                "the next Hijri date has begun."
        )
    ),
    Topic(
        title = "Moon sighting and why dates can differ",
        paragraphs = listOf(
            "Traditionally, on the evening of the 29th day of a month people look for the new " +
                "crescent. If it is seen, the next month begins at that sunset. If it is not seen, " +
                "the month completes 30 days."
        ),
        points = listOf(
            "Whether the crescent can be seen depends on where you are, the weather and the " +
                "moon's position, so different countries can begin a month on different days.",
            "Some countries and organisations follow local sighting, some follow sighting in " +
                "another country, and some use astronomical calculation.",
            "The dates in this app are calculated in advance, so they can be a day (rarely two) " +
                "away from what is announced where you live.",
            "If your local date is different, tap \"Adjust\" at the top of the calendar screen " +
                "and shift the Hijri dates by up to 2 days either way."
        )
    )
)

internal val HIJRI_MONTHS = listOf(
    HijriMonth("Muharram", "Sacred month. The 10th is Ashura."),
    HijriMonth("Safar"),
    HijriMonth("Rabi al-Awwal", "Month of the Prophet's ﷺ birth."),
    HijriMonth("Rabi al-Thani"),
    HijriMonth("Jumada al-Ula"),
    HijriMonth("Jumada al-Akhirah"),
    HijriMonth("Rajab", "Sacred month."),
    HijriMonth("Shaban"),
    HijriMonth("Ramadan", "Month of fasting. The Quran was first revealed in it."),
    HijriMonth("Shawwal", "Eid al-Fitr is on the 1st."),
    HijriMonth("Dhu al-Qadah", "Sacred month."),
    HijriMonth("Dhu al-Hijjah", "Sacred month of Hajj. Eid al-Adha is on the 10th.")
)
