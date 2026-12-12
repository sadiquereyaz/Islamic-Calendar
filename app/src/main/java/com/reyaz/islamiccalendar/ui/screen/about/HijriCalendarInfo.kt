package com.reyaz.islamiccalendar.ui.screen.about

import androidx.annotation.StringRes
import com.reyaz.islamiccalendar.R

/** Text for the "About the app" section of the About screen. */

internal data class Topic(
    @StringRes val title: Int,
    val paragraphs: List<Int> = emptyList(),
    val points: List<Int> = emptyList()
)

internal val HIJRI_TOPICS = listOf(
    Topic(
        title = R.string.topic_what_title,
        paragraphs = listOf(R.string.topic_what_p1, R.string.topic_what_p2)
    ),
    Topic(
        title = R.string.topic_lunar_title,
        paragraphs = listOf(R.string.topic_lunar_p1),
        points = listOf(
            R.string.topic_lunar_point1,
            R.string.topic_lunar_point2,
            R.string.topic_lunar_point3
        )
    ),
    Topic(
        title = R.string.topic_gregorian_title,
        paragraphs = listOf(R.string.topic_gregorian_p1),
        points = listOf(
            R.string.topic_gregorian_point1,
            R.string.topic_gregorian_point2,
            R.string.topic_gregorian_point3
        )
    ),
    Topic(
        title = R.string.topic_day_title,
        paragraphs = listOf(R.string.topic_day_p1, R.string.topic_day_p2, R.string.topic_day_p3)
    ),
    Topic(
        title = R.string.topic_sighting_title,
        paragraphs = listOf(R.string.topic_sighting_p1),
        points = listOf(
            R.string.topic_sighting_point1,
            R.string.topic_sighting_point2,
            R.string.topic_sighting_point3,
            R.string.topic_sighting_point4
        )
    )
)

/** A note for each Hijri month, in order from Muharram, or null for none. */
internal val HIJRI_MONTH_NOTES: List<Int?> = listOf(
    R.string.month_note_muharram,
    null,
    R.string.month_note_rabi_al_awwal,
    null,
    null,
    null,
    R.string.month_note_sacred, // Rajab
    null,
    R.string.month_note_ramadan,
    R.string.month_note_shawwal,
    R.string.month_note_sacred, // Dhu al-Qadah
    R.string.month_note_dhu_al_hijjah
)
