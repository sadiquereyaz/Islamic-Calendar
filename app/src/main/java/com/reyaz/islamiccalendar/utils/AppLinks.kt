package com.reyaz.islamiccalendar.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

const val DEVELOPER_NAME = "Sadique Reyaz"
const val DEVELOPER_LINKEDIN = "https://www.linkedin.com/in/sadiquereyaz/"
const val DEVELOPER_EMAIL = "mdsadique47@gmail.com"

/** GitHub profile picture, by account number so it still works after a username change. */
const val DEVELOPER_PHOTO_URL = "https://avatars.githubusercontent.com/u/118601913?s=400&v=4"

private const val APP_URL =
    "https://play.google.com/store/apps/details?id=com.reyaz.islamiccalendar"

/** Text that goes with anything shared from the app. */
const val APP_DETAILS =
    "Islamic Calendar: an ad-free, simple Hijri calendar with holidays and Gregorian dates.\n" +
        "Download: $APP_URL"

/** Lets the user send a link to the app with any app that accepts text. */
fun Context.shareApp() {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, APP_DETAILS)
    startActivity(Intent.createChooser(send, "Share app"))
}

/** Opens the app's Play Store page, in the browser when there is no Play Store. */
fun Context.rateApp() {
    // Names the Play Store, because other app stores answer market links too.
    val playStore = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        .setPackage("com.android.vending")
    if (!tryStart(playStore)) {
        openLink(APP_URL)
    }
}

fun Context.openLink(url: String) {
    if (!tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
        Toast.makeText(this, "No app found to open the link", Toast.LENGTH_SHORT).show()
    }
}

fun Context.emailDeveloper() {
    val email = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DEVELOPER_EMAIL"))
        .putExtra(Intent.EXTRA_SUBJECT, "Islamic Calendar")
    if (!tryStart(email)) {
        Toast.makeText(this, "No email app found", Toast.LENGTH_SHORT).show()
    }
}

private fun Context.tryStart(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
