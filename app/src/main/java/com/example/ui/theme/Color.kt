package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// AUVORA Official Design System Palette
val AuvoraDeepBlack = Color(0xFF080610)
val AuvoraCharcoal = Color(0xFF15101F)
val AuvoraElectricPurple = Color(0xFF8B35FF)
val AuvoraViolet = Color(0xFFB45CFF)
val AuvoraTextWhite = Color(0xFFFFFFFF)
val AuvoraTextSoftGrey = Color(0xFFAAA4B5)

// Core Deep Black & Dark Charcoal Surfaces
val ObsidianBlack = AuvoraDeepBlack
val CharcoalBase = Color(0xFF0E0A18)
val SurfaceDark = AuvoraCharcoal
val SurfaceCard = Color(0xFF1B1429)
val SurfaceElevated = Color(0xFF241B36)
val SurfacePill = Color(0xFF2D2242)
val GlassStroke = Color(0xFF3B2C54)

// Electric Purple & Violet Accents
val VioletPrimary = AuvoraElectricPurple
val VioletBright = AuvoraViolet
val VioletDeep = Color(0xFF5A1CB8)
val VioletGlow = Color(0xFF9C47FF)
val LavenderAccent = Color(0xFFD29EFF)
val LavenderSoft = Color(0xFFB5A9CE)

// Typography Colors
val TextPrimary = AuvoraTextWhite
val TextSecondary = AuvoraTextSoftGrey
val TextMuted = Color(0xFF79718A)

// Status & Semantic Colors
val LiveCrimson = Color(0xFFFF4D79)
val SuccessMint = Color(0xFF3EE6A8)
val AmberGold = Color(0xFFFFC15E)
val CyanGlow = Color(0xFF47CFFF)

// Official AUVORA Dark Purple / Black Card Gradients
val AuvoraCardGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF22153A), AuvoraCharcoal, AuvoraDeepBlack)
)

val AuvoraAccentGradient = Brush.horizontalGradient(
    colors = listOf(AuvoraElectricPurple, AuvoraViolet)
)
