package com.jdsdhp.curio.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.jdsdhp.curio.core.designsystem.theme.CurioPalette as P

/*
 * System tier: every Material 3 color role, set explicitly for both themes so nothing falls back
 * to the baseline purple. Contrast of every pair the components draw is asserted by ContrastTest.
 */

internal val LightColorScheme: ColorScheme =
    lightColorScheme(
        primary = P.Oxblood40,
        onPrimary = P.Neutral100,
        primaryContainer = P.Oxblood90,
        onPrimaryContainer = P.Oxblood10,
        inversePrimary = P.Oxblood70,
        secondary = P.Umber40,
        onSecondary = P.Neutral100,
        secondaryContainer = P.Umber90,
        onSecondaryContainer = P.Umber10,
        tertiary = P.Ochre40,
        onTertiary = P.Neutral100,
        tertiaryContainer = P.Ochre90,
        onTertiaryContainer = P.Ochre10,
        background = P.Neutral97,
        onBackground = P.Neutral10,
        surface = P.Neutral97,
        onSurface = P.Neutral10,
        surfaceVariant = P.Neutral88,
        onSurfaceVariant = P.NeutralVariant38,
        surfaceTint = P.Oxblood40,
        inverseSurface = P.Neutral20,
        inverseOnSurface = P.Neutral96,
        error = P.Red40,
        onError = P.Neutral100,
        errorContainer = P.Red90,
        onErrorContainer = P.Red10,
        outline = P.NeutralVariant56,
        outlineVariant = P.Neutral84,
        scrim = P.Black,
        surfaceBright = P.Neutral97,
        surfaceContainer = P.Neutral93,
        surfaceContainerHigh = P.Neutral91,
        surfaceContainerHighest = P.Neutral88,
        surfaceContainerLow = P.Neutral95,
        surfaceContainerLowest = P.Neutral100,
        surfaceDim = P.Neutral87,
        primaryFixed = P.Oxblood90,
        primaryFixedDim = P.Oxblood70,
        onPrimaryFixed = P.Oxblood10,
        onPrimaryFixedVariant = P.Oxblood30,
        secondaryFixed = P.Umber90,
        secondaryFixedDim = P.Umber80,
        onSecondaryFixed = P.Umber10,
        onSecondaryFixedVariant = P.Umber30,
        tertiaryFixed = P.Ochre90,
        tertiaryFixedDim = P.Ochre80,
        onTertiaryFixed = P.Ochre10,
        onTertiaryFixedVariant = P.Ochre30,
    )

internal val DarkColorScheme: ColorScheme =
    darkColorScheme(
        primary = P.Oxblood70,
        onPrimary = P.Oxblood20,
        primaryContainer = P.Oxblood30,
        onPrimaryContainer = P.Oxblood90,
        inversePrimary = P.Oxblood40,
        secondary = P.Umber80,
        onSecondary = P.Umber20,
        secondaryContainer = P.Umber30,
        onSecondaryContainer = P.Umber90,
        tertiary = P.Ochre80,
        onTertiary = P.Ochre20,
        tertiaryContainer = P.Ochre30,
        onTertiaryContainer = P.Ochre90,
        background = P.Neutral6,
        onBackground = P.Neutral90,
        surface = P.Neutral6,
        onSurface = P.Neutral90,
        surfaceVariant = P.Neutral24,
        onSurfaceVariant = P.NeutralVariant72,
        surfaceTint = P.Oxblood70,
        inverseSurface = P.Neutral90,
        inverseOnSurface = P.Neutral20,
        error = P.Red80,
        onError = P.Red20,
        errorContainer = P.Red30,
        onErrorContainer = P.Red90,
        outline = P.NeutralVariant48,
        outlineVariant = P.Neutral26,
        scrim = P.Black,
        surfaceBright = P.Neutral24,
        surfaceContainer = P.Neutral12,
        surfaceContainerHigh = P.Neutral16,
        surfaceContainerHighest = P.Neutral22,
        surfaceContainerLow = P.Neutral10,
        surfaceContainerLowest = P.Neutral4,
        surfaceDim = P.Neutral6,
        primaryFixed = P.Oxblood90,
        primaryFixedDim = P.Oxblood70,
        onPrimaryFixed = P.Oxblood10,
        onPrimaryFixedVariant = P.Oxblood30,
        secondaryFixed = P.Umber90,
        secondaryFixedDim = P.Umber80,
        onSecondaryFixed = P.Umber10,
        onSecondaryFixedVariant = P.Umber30,
        tertiaryFixed = P.Ochre90,
        tertiaryFixedDim = P.Ochre80,
        onTertiaryFixed = P.Ochre10,
        onTertiaryFixedVariant = P.Ochre30,
    )

/**
 * Semantic colors Material 3 has no role for. Read them through [CurioTheme.extendedColors].
 *
 * @property imagePlaceholder Fill behind an image that is loading, failed or missing.
 * @property onImagePlaceholder Glyph drawn on [imagePlaceholder]; at least 3:1 against it.
 * @property skeletonBase Resting fill of a loading skeleton.
 * @property skeletonHighlight Moving highlight of the skeleton shimmer.
 */
@Immutable
data class CurioExtendedColors(
    val imagePlaceholder: Color,
    val onImagePlaceholder: Color,
    val skeletonBase: Color,
    val skeletonHighlight: Color,
)

internal val LightExtendedColors =
    CurioExtendedColors(
        imagePlaceholder = P.Neutral91,
        onImagePlaceholder = P.NeutralVariant38,
        skeletonBase = P.Neutral91,
        skeletonHighlight = P.Neutral96,
    )

internal val DarkExtendedColors =
    CurioExtendedColors(
        imagePlaceholder = P.Neutral16,
        onImagePlaceholder = P.NeutralVariant58,
        skeletonBase = P.Neutral16,
        skeletonHighlight = P.Neutral24,
    )

internal val LocalCurioExtendedColors = staticCompositionLocalOf { LightExtendedColors }
