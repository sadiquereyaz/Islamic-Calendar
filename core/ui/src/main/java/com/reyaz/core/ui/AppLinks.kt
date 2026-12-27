package com.reyaz.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** The app's id on the Play Store. Debug builds add ".debug", which is not on the store. */
val Context.storePackageName: String
    get() = packageName.removeSuffix(".debug")

fun playStoreUrl(packageName: String): String = "https://play.google.com/store/apps/details?id=$packageName"

/** Lets the user send [text] with any app that accepts text. */
fun Context.shareApp(text: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, getString(R.string.share_app)))
}

/** Opens this app's Play Store page. */
fun Context.rateApp() = openPlayStore(storePackageName)

/** Opens an app's Play Store page, in the browser when there is no Play Store. */
fun Context.openPlayStore(packageName: String) {
    // Names the Play Store, because other app stores answer market links too.
    val playStore = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        .setPackage("com.android.vending")
    if (!tryStart(playStore)) {
        openLink(playStoreUrl(packageName))
    }
}

fun Context.openLink(url: String) {
    if (!tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
        Toast.makeText(this, R.string.no_app_for_link, Toast.LENGTH_SHORT).show()
    }
}

/** Starts an email to [address] about [subject], usually the app's name. */
fun Context.emailDeveloper(address: String, subject: String) {
    val email = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address"))
        .putExtra(Intent.EXTRA_SUBJECT, subject)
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
