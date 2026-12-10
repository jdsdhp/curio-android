package com.jdsdhp.curio.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Reference tier: the raw "Gallery Wall" palette. Nothing outside the theme package reads these
 * values; components use the color roles of [CurioTheme] instead.
 *
 * Each ramp is named after its hue and suffixed with an approximate tone (0 = black, 100 = white),
 * so `Oxblood40` is darker than `Oxblood70`.
 */
internal object CurioPalette {
    // Warm neutrals, from gallery paper to ink.
    val Neutral4 = Color(0xFF0F0E0C)
    val Neutral6 = Color(0xFF141311)
    val Neutral10 = Color(0xFF1C1B19)
    val Neutral12 = Color(0xFF1F1D1A)
    val Neutral16 = Color(0xFF2A2824)
    val Neutral20 = Color(0xFF32302C)
    val Neutral22 = Color(0xFF34312C)
    val Neutral24 = Color(0xFF3A3834)
    val Neutral26 = Color(0xFF3F3B36)
    val Neutral84 = Color(0xFFD6D0C5)
    val Neutral87 = Color(0xFFE0DBD1)
    val Neutral88 = Color(0xFFE2DDD3)
    val Neutral90 = Color(0xFFE8E3D9)
    val Neutral91 = Color(0xFFE9E4DA)
    val Neutral93 = Color(0xFFEFEBE3)
    val Neutral95 = Color(0xFFF2EEE7)
    val Neutral96 = Color(0xFFF4F0E8)
    val Neutral97 = Color(0xFFF7F4EE)
    val Neutral100 = Color(0xFFFFFFFF)

    // Neutral variants: secondary text, icons and outlines.
    val NeutralVariant38 = Color(0xFF5E5A52)
    val NeutralVariant48 = Color(0xFF7A756B)
    val NeutralVariant56 = Color(0xFF8C877E)
    val NeutralVariant58 = Color(0xFF8F897E)
    val NeutralVariant72 = Color(0xFFB3ACA0)

    // Oxblood: the brand accent.
    val Oxblood10 = Color(0xFF3B0904)
    val Oxblood20 = Color(0xFF4A140B)
    val Oxblood30 = Color(0xFF6E1F15)
    val Oxblood40 = Color(0xFF8A2B1F)
    val Oxblood70 = Color(0xFFF2A38F)
    val Oxblood90 = Color(0xFFFFDAD2)

    // Umber: quiet secondary accent.
    val Umber10 = Color(0xFF251A11)
    val Umber20 = Color(0xFF3B2E23)
    val Umber30 = Color(0xFF52443A)
    val Umber40 = Color(0xFF6B5B4E)
    val Umber80 = Color(0xFFD9C2B1)
    val Umber90 = Color(0xFFF2DFD1)

    // Ochre: tertiary accent, reserved for highlights.
    val Ochre10 = Color(0xFF211B00)
    val Ochre20 = Color(0xFF3A2F00)
    val Ochre30 = Color(0xFF534413)
    val Ochre40 = Color(0xFF665417)
    val Ochre80 = Color(0xFFDFC46F)
    val Ochre90 = Color(0xFFF3E0A0)

    // Red: errors only. Kept distinct from oxblood in hue and lightness.
    val Red10 = Color(0xFF410E0B)
    val Red20 = Color(0xFF601410)
    val Red30 = Color(0xFF8C1D18)
    val Red40 = Color(0xFFB3261E)
    val Red80 = Color(0xFFF2B8B5)
    val Red90 = Color(0xFFF9DEDC)

    val Black = Color(0xFF000000)
}
