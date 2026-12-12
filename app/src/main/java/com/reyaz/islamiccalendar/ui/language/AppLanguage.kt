package com.reyaz.islamiccalendar.ui.language

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * A language the app is translated into. [tag] is a BCP 47 tag and [nativeName] is how speakers
 * write the language, so it can be found whatever language the app is in now.
 * Keep in step with res/xml/locales_config.xml.
 */
enum class AppLanguage(val tag: String, val nativeName: String) {
    English("en", "English"),
    Arabic("ar", "العربية"),
    Urdu("ur", "اردو"),
    Persian("fa", "فارسی"),
    Turkish("tr", "Türkçe"),
    Indonesian("id", "Bahasa Indonesia"),
    Malay("ms", "Bahasa Melayu"),
    Bengali("bn", "বাংলা"),
    Hindi("hi", "हिन्दी"),
    French("fr", "Français"),
    German("de", "Deutsch"),
    ChineseSimplified("zh-CN", "简体中文"),
    Afrikaans("af", "Afrikaans");

    companion object {
        /** The language chosen in the app, or null when it follows the system. */
        fun current(): AppLanguage? {
            val locale = AppCompatDelegate.getApplicationLocales()[0] ?: return null
            return fromLanguage(locale.language)
        }

        /** Java still reports Indonesian as its old code, "in". */
        internal fun fromLanguage(language: String): AppLanguage? {
            val code = if (language == "in") "id" else language
            return entries.firstOrNull { it.tag.substringBefore('-') == code }
        }

        /** Switches the app to [language], or back to the system language for null. Stored for next time. */
        fun apply(language: AppLanguage?) {
            AppCompatDelegate.setApplicationLocales(
                if (language == null) LocaleListCompat.getEmptyLocaleList()
                else LocaleListCompat.forLanguageTags(language.tag)
            )
        }
    }
}
