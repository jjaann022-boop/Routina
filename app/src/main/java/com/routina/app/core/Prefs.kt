package com.routina.app.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class Language { SYSTEM, ARABIC, ENGLISH }

/** Backed by Compose state, so the interface updates as soon as a setting changes. */
object Prefs {
    var theme by mutableStateOf(ThemeMode.SYSTEM)
        private set
    var language by mutableStateOf(Language.SYSTEM)
        private set

    val isArabic: Boolean
        get() = when (language) {
            Language.ARABIC -> true
            Language.ENGLISH -> false
            Language.SYSTEM -> Locale.getDefault().language == "ar"
        }

    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(c: Context) {
        val p = prefs(c)
        theme = ThemeMode.entries.firstOrNull { it.name == p.getString("theme", null) } ?: ThemeMode.SYSTEM
        language = Language.entries.firstOrNull { it.name == p.getString("language", null) } ?: Language.SYSTEM
    }

    fun setTheme(c: Context, value: ThemeMode) {
        theme = value
        prefs(c).edit().putString("theme", value.name).apply()
    }

    fun setLanguage(c: Context, value: Language) {
        language = value
        prefs(c).edit().putString("language", value.name).apply()
    }
}

/** Keeps both translations next to each other where they are used. */
fun tr(en: String, ar: String): String = if (Prefs.isArabic) ar else en
