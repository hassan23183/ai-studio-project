package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val Slate950 = Color(0xFF0A0F1D)
val Slate900 = Color(0xFF0F172A)
val Slate850 = Color(0xFF131D31)
val Slate800 = Color(0xFF1E293B)
val Slate700 = Color(0xFF334155)
val Slate600 = Color(0xFF475569)
val Slate400 = Color(0xFF94A3B8)
val Slate300 = Color(0xFFCBD5E1)
val Slate100 = Color(0xFFF1F5F9)
val Slate50 = Color(0xFFF8FAFC)

val PrimaryIndigo = Color(0xFF6366F1)
val AccentPurple = Color(0xFFA855F7)
val AccentCyan = Color(0xFF38BDF8)
val AccentPink = Color(0xFFEC4899)
val GlowPurple = Color(0x66A855F7)
val GlowIndigo = Color(0x666366F1)

val ErrorRed = Color(0xFFEF4444)
val SuccessGreen = Color(0xFF10B981)

val PrompterraGradient = Brush.horizontalGradient(
    colors = listOf(PrimaryIndigo, AccentPurple)
)

val GlowGradient = Brush.linearGradient(
    colors = listOf(PrimaryIndigo.copy(alpha = 0.8f), AccentPurple.copy(alpha = 0.8f), AccentCyan.copy(alpha = 0.6f))
)

val CardBorderGradient = Brush.linearGradient(
    colors = listOf(PrimaryIndigo.copy(alpha = 0.5f), AccentPurple.copy(alpha = 0.3f), Slate700)
)

