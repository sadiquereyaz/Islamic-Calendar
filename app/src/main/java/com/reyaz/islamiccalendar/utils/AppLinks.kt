package com.reyaz.islamiccalendar.utils

import android.content.Context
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
