package com.reign.admin.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// BLUE & WHITE ADMIN DESIGN TOKENS
// ============================================================================
val BluePrimary = Color(0xFF1E3A8A)       // Royal Navy Blue (Primary Brand)
val BluePrimaryDark = Color(0xFF172554)   // Deep Midnight Navy
val BlueVibrant = Color(0xFF2563EB)       // Electric Blue (Actions, Highlights)
val BlueLight = Color(0xFFEFF6FF)         // Soft Ice Blue (Chips, Pills, Light Containers)
val BlueBorder = Color(0xFFBFDBFE)        // Subtle Blue Border Line

val SurfaceWhite = Color(0xFFFFFFFF)      // Pure Crisp White for Cards & Surfaces
val LightBackground = Color(0xFFF8FAFC)   // Crisp Off-White for Main Screen Backgrounds
val SurfaceLight = Color(0xFFF1F5F9)      // Light Slate Gray Surface
val BorderLight = Color(0xFFE2E8F0)       // Clean Light Gray Border

val TextDark = Color(0xFF0F172A)          // High-contrast Navy/Slate for Headings & Titles
val TextMuted = Color(0xFF475569)         // Readable Slate Gray for Subtitles & Secondary Info
val TextSubtle = Color(0xFF64748B)        // Subtle Muted for Micro Specs & Footers

// Backwards-compatible mappings for existing layouts:
val EmeraldPrimary = BlueVibrant          // Previous green -> Electric Blue
val EmeraldDark = BluePrimary            // Previous dark green -> Royal Navy Blue
val TechOrange = BluePrimary             // Previous orange -> Royal Navy Blue
val TechOrangeLight = BlueVibrant        // Previous light orange -> Electric Blue
val TechBlue = BlueVibrant               // Previous cyan -> Electric Blue

val DarkNavyBackground = LightBackground // Previous black navy -> Crisp Off-White
val DarkSurface = SurfaceWhite           // Previous dark slate -> Pure White
val DarkSurfaceLight = BlueLight         // Previous dark surface light -> Soft Ice Blue
val TextWhite = TextDark                 // High contrast dark text on white cards
val BorderDark = BorderLight             // Clean light border

// Status Accents
val DangerRed = Color(0xFFDC2626)
val SuccessGreen = Color(0xFF16A34A)
val WarningAmber = Color(0xFFD97706)
