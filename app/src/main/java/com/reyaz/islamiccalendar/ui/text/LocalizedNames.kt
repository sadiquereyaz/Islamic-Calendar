package com.reyaz.islamiccalendar.ui.text

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.core.os.ConfigurationCompat
import com.reyaz.islamiccalendar.R
import java.text.DateFormatSymbols
import java.util.Locale

/*
 * The calendar service sends names in English. These put them in the app's language.
 */

private val ENGLISH_MONTHS = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

/** [englishName], such as "December", in [locale]'s own words. Unknown names are kept. */
internal fun gregorianMonthName(englishName: String, locale: Locale): String {
    val index = ENGLISH_MONTHS.indexOfFirst { it.equals(englishName, ignoreCase = true) }
    if (index == -1) return englishName
    return DateFormatSymbols.getInstance(locale).months[index]
}

/** Turns English Gregorian month names into the app's language. */
@Composable
fun rememberGregorianMonthNamer(): (String) -> String {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    return remember(locale) { { name -> gregorianMonthName(name, locale) } }
}

/** Hijri month names in the app's language, Muharram first. */
@Composable
@ReadOnlyComposable
fun hijriMonthNames(): List<String> = stringArrayResource(R.array.hijri_months).toList()

/** Holidays the app has a translation for, by the service's English name. */
private val HOLIDAYS = mapOf(
    "Ashura" to R.string.holiday_ashura,
    "Mawlid (Birth) al-Nabi ﷺ" to R.string.holiday_mawlid,
    "Beginning of the holy months" to R.string.holiday_holy_months_begin,
    "End of the holy months" to R.string.holiday_holy_months_end,
    "Lailat-ul-Ragha'ib" to R.string.holiday_raghaib,
    "Lailat-ul-Miraj" to R.string.holiday_miraj,
    "Lailat-ul-Bara'at" to R.string.holiday_baraat,
    "1st Day of Ramadan" to R.string.holiday_ramadan_start,
    "Lailat-ul-Qadr" to R.string.holiday_qadr,
    "Eid-ul-Fitr" to R.string.holiday_eid_fitr,
    "Hajj" to R.string.holiday_hajj,
    "Arafa" to R.string.holiday_arafa,
    "Eid-ul-Adha" to R.string.holiday_eid_adha,
    "First time Adhan was called in 622 AD" to R.string.holiday_first_adhan,
    "Treaty of Hudaybiyya" to R.string.holiday_hudaybiyya
)

@StringRes
internal fun holidayRes(englishName: String): Int? = HOLIDAYS[englishName.trim()]

/** [englishName] in the app's language. Names of people's births and anniversaries stay as sent. */
@Composable
@ReadOnlyComposable
fun holidayName(englishName: String): String =
    holidayRes(englishName)?.let { stringResource(it) } ?: englishName
