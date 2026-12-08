package com.reyaz.islamiccalendar.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Formats epoch millis for logs. Uses SimpleDateFormat rather than java.time,
 * because java.time needs API 26 and the app supports minSdk 24 without desugaring.
 */
fun Long.toFormattedDateTime(
    pattern: String = "dd MMMM yyyy, hh:mm:ss a",
    timeZone: TimeZone = TimeZone.getDefault()
): String {
    val formatter = SimpleDateFormat(pattern, Locale.ENGLISH).apply { this.timeZone = timeZone }
    return formatter.format(Date(this))
}
