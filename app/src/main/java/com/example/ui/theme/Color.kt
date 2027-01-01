package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Brand Palette: Deep Navy, Purple, Lavender, White, Neutral Gray
val DeepNavy = Color(0xFF0F142E)
val NavySurface = Color(0xFF171E42)
val NavyElevated = Color(0xFF202956)
val RoyalPurple = Color(0xFF6D28D9)
val VividPurple = Color(0xFF7C3AED)
val SoftLavender = Color(0xFFC4B5FD)
val LavenderTint = Color(0xFFEDE9FE)
val LavenderMist = Color(0xFFF5F3FF)

val SlateWhite = Color(0xFFF8F9FC)
val PureWhite = Color(0xFFFFFFFF)
val BorderLight = Color(0xFFE2E8F0)
val BorderDark = Color(0xFF2C3665)

val NeutralTextPrimary = Color(0xFF0F172A)
val NeutralTextSecondary = Color(0xFF475569)
val NeutralTextTertiary = Color(0xFF64748B)
val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFF94A3B8)

// Semantic Status & Category Accents
val EmeraldSuccess = Color(0xFF10B981)
val AmberWarning = Color(0xFFF59E0B)
val RoseDanger = Color(0xFFEF4444)
val SkyInfo = Color(0xFF0EA5E9)
val IndigoAccent = Color(0xFF6366F1)
val TealAccent = Color(0xFF14B8A6)
val PinkAccent = Color(0xFFEC4899)
val OrangeAccent = Color(0xFFF97316)

fun parseColorHex(hex: String, fallback: Color = VividPurple): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val colorLong = when (cleaned.length) {
            6 -> "FF$cleaned".toLong(16)
            8 -> cleaned.toLong(16)
            else -> return fallback
        }
        Color(colorLong)
    } catch (_: Exception) {
        fallback
    }
}
