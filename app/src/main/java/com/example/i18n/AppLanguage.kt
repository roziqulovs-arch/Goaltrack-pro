package com.example.i18n

import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val flag: String, val nativeName: String) {
    EN("en", "\uD83C\uDDEC\uD83C\uDDE7", "English"),
    UZ("uz", "\uD83C\uDDFA\uD83C\uDDFF", "O‘zbekcha"),
    RU("ru", "\uD83C\uDDF7\uD83C\uDDFA", "Русский");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.EN }
val LocalAppStrings = compositionLocalOf { stringsFor(AppLanguage.EN) }
