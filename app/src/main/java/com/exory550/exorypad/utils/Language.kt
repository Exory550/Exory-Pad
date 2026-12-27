package com.exory550.exorypad.utils

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** Per app language. An empty tag means "follow the system". */
object Language {
    val tags = listOf(
        "en", "id", "ar", "es", "fil", "fr", "hi", "it", "ja", "ms",
        "pt-BR", "ru", "th", "vi", "zh-CN", "zh-TW"
    )

    private fun store(context: Context) = context.getSharedPreferences("language", Context.MODE_PRIVATE)

    fun current(context: Context): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ keeps it, and also offers the choice in system settings.
            context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
        } else {
            store(context).getString("tag", "").orEmpty()
        }

    fun set(activity: Activity, tag: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            store(activity).edit().putString("tag", tag).apply()
            activity.recreate()
        }
    }

    /** For Android 12 and older, where the app has to apply the language itself. */
    fun wrap(context: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return context
        val tag = store(context).getString("tag", "").orEmpty()
        if (tag.isEmpty()) return context

        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration)
    }
}
