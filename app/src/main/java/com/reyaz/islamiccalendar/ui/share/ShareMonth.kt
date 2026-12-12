package com.reyaz.islamiccalendar.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import androidx.core.os.ConfigurationCompat
import com.reyaz.islamiccalendar.R
import com.reyaz.islamiccalendar.domain.model.CompleteCalendar
import com.reyaz.islamiccalendar.ui.text.gregorianMonthName
import com.reyaz.islamiccalendar.utils.appDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale

/** Shares [image] of the month, with the app's details and download link as the text. */
suspend fun Context.shareMonth(calendar: CompleteCalendar, image: ImageBitmap) {
    val uri = try {
        withContext(Dispatchers.IO) {
            val folder = File(cacheDir, "shared_months").apply { mkdirs() }
            // One name per month, so sharing again replaces the file instead of piling up.
            val file = File(folder, "hijri-${calendar.hijriYear}-${calendar.hijriMonth}.png")
            // A hardware bitmap has to be copied before its pixels can be read.
            val bitmap = image.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            FileProvider.getUriForFile(this@shareMonth, "$packageName.fileprovider", file)
        }
    } catch (_: IOException) {
        Toast.makeText(this, R.string.share_image_failed, Toast.LENGTH_SHORT).show()
        return
    }
    val locale = ConfigurationCompat.getLocales(resources.configuration)[0] ?: Locale.getDefault()
    val text = calendar.shareText(
        monthNames = resources.getStringArray(R.array.hijri_months).toList(),
        gregorianMonthName = { gregorianMonthName(it, locale) },
        appDetails = appDetails()
    )
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_TEXT, text)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // Lets the share sheet show a preview of the image.
    send.clipData = ClipData.newRawUri(null, uri)
    startActivity(Intent.createChooser(send, getString(R.string.share_month)))
}

internal fun CompleteCalendar.shareText(
    monthNames: List<String>,
    gregorianMonthName: (String) -> String,
    appDetails: String
): String = "${title(monthNames)} (${gregorianRange(gregorianMonthName)})\n\n$appDetails"

/** [monthNames] are the twelve Hijri month names, Muharram first. */
internal fun CompleteCalendar.title(monthNames: List<String>): String =
    "${monthNames.getOrNull(hijriMonth - 1).orEmpty()} $hijriYear".trim()

/** For example "December 2026 - January 2027", from the days that belong to the month. */
internal fun CompleteCalendar.gregorianRange(monthName: (String) -> String = { it }): String =
    dateList.filter { it.isIncluded }
        .map { "${monthName(it.gregorianMonthName)} ${it.gregorianYear}" }
        .distinct()
        .joinToString(" - ")
