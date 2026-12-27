package com.reyaz.islamiccalendar.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.reyaz.islamiccalendar.R

const val DEVELOPER_NAME = "Sadique Reyaz"
const val DEVELOPER_LINKEDIN = "https://www.linkedin.com/in/sadiquereyaz/"
const val DEVELOPER_EMAIL = "mdsadique47@gmail.com"

/** GitHub profile picture, by account number so it still works after a username change. */
const val DEVELOPER_PHOTO_URL = "https://avatars.githubusercontent.com/u/118601913?s=400&v=4"

const val PRIVACY_POLICY_URL =
    "https://doc-hosting.flycricket.io/islamic-calendar-privacy-policy/ddedae65-052f-4104-b672-34e4835e7ad1/privacy"

const val APP_URL =
    "https://play.google.com/store/apps/details?id=com.reyaz.islamiccalendar"

/** Text that goes with anything shared from the app. */
fun Context.appDetails(): String = getString(R.string.share_app_details, APP_URL)

/** Lets the user send a link to the app with any app that accepts text. */
fun Context.shareApp() {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, appDetails())
    startActivity(Intent.createChooser(send, getString(R.string.share_app)))
}

/** Opens the app's Play Store page, in the browser when there is no Play Store. */
fun Context.rateApp() {
    // Names the Play Store, because other app stores answer market links too.
    // The debug build has its own id, which is not on the Play Store.
    val playStore = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${packageName.removeSuffix(".debug")}"))
        .setPackage("com.android.vending")
    if (!tryStart(playStore)) {
        openLink(APP_URL)
    }
}

fun Context.openLink(url: String) {
    if (!tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
        Toast.makeText(this, R.string.no_app_for_link, Toast.LENGTH_SHORT).show()
    }
}

fun Context.emailDeveloper() {
    val email = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DEVELOPER_EMAIL"))
        .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
    if (!tryStart(email)) {
        Toast.makeText(this, R.string.no_email_app, Toast.LENGTH_SHORT).show()
    }
}

private fun Context.tryStart(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
