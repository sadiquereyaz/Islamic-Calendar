package com.reyaz.feature.prayertimes

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.os.ConfigurationCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The string resource of the slot's name, for use outside composition. */
fun PrayerSlot.labelRes(): Int = when (this) {
    PrayerSlot.FAJR -> R.string.prayer_fajr
    PrayerSlot.SUNRISE -> R.string.prayer_sunrise
    PrayerSlot.ZAWAL -> R.string.prayer_zawal
    PrayerSlot.DHUHR -> R.string.prayer_dhuhr
    PrayerSlot.ASR -> R.string.prayer_asr
    PrayerSlot.MAGHRIB -> R.string.prayer_maghrib
    PrayerSlot.ISHA -> R.string.prayer_isha
}

@Composable
@ReadOnlyComposable
fun PrayerSlot.label(): String = stringResource(labelRes())

/** The method's name. [resolved] is what AUTO stands for here. */
@Composable
@ReadOnlyComposable
fun PrayerMethod.label(resolved: PrayerMethod? = null): String = when (this) {
    PrayerMethod.AUTO -> stringResource(R.string.automatic, resolved?.label().orEmpty())
    PrayerMethod.KARACHI -> stringResource(R.string.method_karachi)
    PrayerMethod.MUSLIM_WORLD_LEAGUE -> stringResource(R.string.method_mwl)
    PrayerMethod.UMM_AL_QURA -> stringResource(R.string.method_umm_al_qura)
    PrayerMethod.EGYPTIAN -> stringResource(R.string.method_egyptian)
    PrayerMethod.NORTH_AMERICA -> stringResource(R.string.method_isna)
    PrayerMethod.MOON_SIGHTING_COMMITTEE -> stringResource(R.string.method_moonsighting)
    PrayerMethod.DUBAI -> stringResource(R.string.method_dubai)
    PrayerMethod.KUWAIT -> stringResource(R.string.method_kuwait)
    PrayerMethod.QATAR -> stringResource(R.string.method_qatar)
    PrayerMethod.SINGAPORE -> stringResource(R.string.method_singapore)
}

@Composable
@ReadOnlyComposable
fun AsrMadhab.label(resolved: AsrMadhab? = null): String = when (this) {
    AsrMadhab.AUTO -> stringResource(R.string.automatic, resolved?.label().orEmpty())
    AsrMadhab.HANAFI -> stringResource(R.string.madhab_hanafi)
    AsrMadhab.SHAFI -> stringResource(R.string.madhab_shafi)
}

/** Formats a time as the user's clock does, 12 or 24 hour, in the app's language with Latin digits. */
@Composable
fun rememberTimeFormatter(): (Date) -> String {
    val context = LocalContext.current
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val is24Hour = DateFormat.is24HourFormat(context)
    return remember(locale, is24Hour) {
        // Digits stay as they are on the calendar.
        val latinDigits = runCatching {
            Locale.Builder().setLocale(locale).setUnicodeLocaleKeyword("nu", "latn").build()
        }.getOrDefault(locale)
        val pattern = DateFormat.getBestDateTimePattern(latinDigits, if (is24Hour) "Hm" else "hm")
        val format = SimpleDateFormat(pattern, latinDigits);
        { date: Date -> format.format(date) }
    }
}
