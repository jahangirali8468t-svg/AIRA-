package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Dark Theme Futuristic Obsidian & Blue-Purple Palette
val AiraDarkBackground = Color(0xFF060919)
val AiraDarkSurface = Color(0xFF0D132B)
val AiraDarkSurfaceVariant = Color(0xFF161E3D)
val AiraDarkSurfaceElevated = Color(0xFF1E274E)
val AiraDarkPrimary = Color(0xFF38BDF8)
val AiraDarkOnPrimary = Color(0xFF031426)
val AiraDarkPrimaryContainer = Color(0xFF133363)
val AiraDarkOnPrimaryContainer = Color(0xFFCAE9FF)
val AiraDarkSecondary = Color(0xFFA78BFA)
val AiraDarkOnSecondary = Color(0xFF180A3E)
val AiraDarkSecondaryContainer = Color(0xFF2E1E64)
val AiraDarkOnSecondaryContainer = Color(0xFFE9DDFF)
val AiraDarkTertiary = Color(0xFF6366F1)
val AiraDarkOnTertiary = Color(0xFFFFFFFF)
val AiraDarkOnBackground = Color(0xFFF1F5F9)
val AiraDarkOnSurface = Color(0xFFE2E8F0)
val AiraDarkOnSurfaceVariant = Color(0xFF94A3B8)
val AiraDarkOutline = Color(0xFF2D3A68)
val AiraDarkOutlineVariant = Color(0xFF1D274B)
val AiraDarkError = Color(0xFFF87171)
val AiraDarkOnError = Color(0xFF450A0A)
val AiraDarkErrorContainer = Color(0xFF5C1520)
val AiraDarkOnErrorContainer = Color(0xFFFECACA)

// Light Theme Crisp Daylight Blue-Violet Palette
val AiraLightBackground = Color(0xFFF5F7FF)
val AiraLightSurface = Color(0xFFFFFFFF)
val AiraLightSurfaceVariant = Color(0xFFE9EEFF)
val AiraLightSurfaceElevated = Color(0xFFF0F4FF)
val AiraLightPrimary = Color(0xFF1D4ED8)
val AiraLightOnPrimary = Color(0xFFFFFFFF)
val AiraLightPrimaryContainer = Color(0xFFDBEAFE)
val AiraLightOnPrimaryContainer = Color(0xFF0C2361)
val AiraLightSecondary = Color(0xFF7C3AED)
val AiraLightOnSecondary = Color(0xFFFFFFFF)
val AiraLightSecondaryContainer = Color(0xFFEDE9FE)
val AiraLightOnSecondaryContainer = Color(0xFF3B0764)
val AiraLightTertiary = Color(0xFF0284C7)
val AiraLightOnTertiary = Color(0xFFFFFFFF)
val AiraLightOnBackground = Color(0xFF0F172A)
val AiraLightOnSurface = Color(0xFF1E293B)
val AiraLightOnSurfaceVariant = Color(0xFF475569)
val AiraLightOutline = Color(0xFFCBD5E1)
val AiraLightOutlineVariant = Color(0xFFE2E8F0)
val AiraLightError = Color(0xFFDC2626)
val AiraLightOnError = Color(0xFFFFFFFF)
val AiraLightErrorContainer = Color(0xFFFEE2E2)
val AiraLightOnErrorContainer = Color(0xFF7F1D1D)

// Brand Accent Tokens
val ElectricBlue = Color(0xFF2563EB)
val CyanPulse = Color(0xFF22D3EE)
val RoyalViolet = Color(0xFF7C3AED)
val AmethystGlow = Color(0xFFA855F7)
val EmeraldSuccess = Color(0xFF10B981)
val AmberWarning = Color(0xFFF59E0B)

object AiraBrushes {
  val PrimaryAccent =
    Brush.linearGradient(
      colors = listOf(Color(0xFF2563EB), Color(0xFF6366F1), Color(0xFF9333EA))
    )

  val CyanPurpleGlow =
    Brush.linearGradient(
      colors = listOf(Color(0xFF22D3EE), Color(0xFF3B82F6), Color(0xFFA855F7))
    )

  val DarkHeroBackdrop =
    Brush.verticalGradient(
      colors = listOf(Color(0xFF0B1230), Color(0xFF060919))
    )

  val LightHeroBackdrop =
    Brush.verticalGradient(
      colors = listOf(Color(0xFFEEF2FF), Color(0xFFF8FAFC))
    )
}
