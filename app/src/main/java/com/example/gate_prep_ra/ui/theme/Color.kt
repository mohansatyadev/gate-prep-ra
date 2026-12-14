package com.example.gate_prep_ra.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * White and green palette.
 * Text colours meet WCAG AA on white: Green700 5.0:1, InkMuted 6.3:1, Amber700 5.0:1, Red600 5.6:1.
 * Hero cards run Green700 to Green900 so white text stays at 4.5:1 or better.
 */

// Brand greens, light to dark
val Green50 = Color(0xFFF0FAF3)
val Green100 = Color(0xFFDCF5E3)
val Green200 = Color(0xFFB7EBC6)
val Green400 = Color(0xFF52C77A)
val Green600 = Color(0xFF1E9E50)
val Green700 = Color(0xFF15803D)
val Green800 = Color(0xFF166534)
val Green900 = Color(0xFF0F4526)

// Neutrals with a slight green tint so greys sit well next to the brand colour
val Ink = Color(0xFF15201A)
val InkMuted = Color(0xFF56635B)
val LineStrong = Color(0xFFC4CFC8)
val Line = Color(0xFFE3EAE5)
val Mist = Color(0xFFF6F9F7)
val Mist2 = Color(0xFFF1F5F2)
val Mist3 = Color(0xFFEAF0EC)

// Warning (weak topics, behind pace) and danger (date passed)
val Amber100 = Color(0xFFFDF0D2)
val Amber700 = Color(0xFFB45309)
val Amber900 = Color(0xFF6B3410)
val Red100 = Color(0xFFFDE4E4)
val Red600 = Color(0xFFC62828)
val Red900 = Color(0xFF6E1414)

/** Activity heatmap, empty to busiest day. */
val HeatLevels = listOf(Color(0xFFEDF2EE), Green200, Green400, Green600, Green800)
