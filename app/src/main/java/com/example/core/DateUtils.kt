package com.example.core

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayIso(): String = isoFormat.format(Date())

    fun offsetDaysIso(offsetDays: Int, baseIso: String = todayIso()): String {
        val cal = Calendar.getInstance()
        cal.time = parseIso(baseIso) ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return isoFormat.format(cal.time)
    }

    fun parseIso(iso: String): Date? {
        if (iso.isBlank()) return null
        return try {
            isoFormat.parse(iso.take(10))
        } catch (_: Exception) {
            null
        }
    }

    fun daysBetween(fromIso: String, toIso: String): Int {
        val from = parseIso(fromIso)?.time ?: return 0
        val to = parseIso(toIso)?.time ?: return 0
        return ((to - from) / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun isOverdue(deadlineIso: String): Boolean {
        if (deadlineIso.isBlank()) return false
        return daysBetween(todayIso(), deadlineIso) < 0
    }

    fun lastNDatesIso(n: Int): List<String> {
        return (n - 1 downTo 0).map { offsetDaysIso(-it) }
    }

    fun currentMonthDates(): List<String> {
        val cal = Calendar.getInstance()
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return (1..maxDay).map { day ->
            String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        }
    }

    fun weekDatesIso(anchorIso: String = todayIso()): List<String> {
        val cal = Calendar.getInstance()
        cal.time = parseIso(anchorIso) ?: Date()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val shift = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
        cal.add(Calendar.DAY_OF_YEAR, shift)
        return (0..6).map {
            val s = isoFormat.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            s
        }
    }

    fun localeFor(langCode: String): Locale = when (langCode) {
        "uz" -> Locale.forLanguageTag("uz-UZ")
        "ru" -> Locale.forLanguageTag("ru-RU")
        else -> Locale.ENGLISH
    }

    fun formatReadableDate(iso: String, langCode: String): String {
        val date = parseIso(iso) ?: return iso
        return SimpleDateFormat("MMM d, yyyy", localeFor(langCode)).format(date)
    }

    fun formatTodayHeader(langCode: String): String {
        return SimpleDateFormat("EEEE, MMMM d", localeFor(langCode)).format(Date())
    }

    fun formatShortDay(iso: String, langCode: String): String {
        val date = parseIso(iso) ?: return iso.takeLast(2)
        return SimpleDateFormat("EEE", localeFor(langCode)).format(date).take(3)
    }

    fun formatDayNumber(iso: String): String {
        return iso.takeLast(2).trimStart('0').ifEmpty { "0" }
    }

    fun formatMonthYear(anchorIso: String, langCode: String): String {
        val date = parseIso(anchorIso) ?: Date()
        return SimpleDateFormat("MMMM yyyy", localeFor(langCode)).format(date)
    }

    fun formatCurrency(amount: Double, langCode: String): String {
        val fmt = NumberFormat.getCurrencyInstance(
            when (langCode) {
                "ru" -> Locale.forLanguageTag("ru-RU")
                "uz" -> Locale.US
                else -> Locale.US
            }
        )
        fmt.maximumFractionDigits = if (abs(amount % 1.0) < 0.01) 0 else 2
        return fmt.format(amount)
    }

    fun defaultTimezone(): String = TimeZone.getDefault().id
}
