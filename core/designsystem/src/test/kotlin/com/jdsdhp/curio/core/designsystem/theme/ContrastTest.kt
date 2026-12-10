package com.jdsdhp.curio.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * WCAG 2.2 contrast for every color role pair the components draw. Text pairs need 4.5:1
 * (success criterion 1.4.3, AA); non-text pairs such as field outlines, focus borders and icons
 * need 3:1 (success criterion 1.4.11).
 */
class ContrastTest {
    @Test
    fun `light scheme text pairs reach 4_5 to 1`() = assertPairs(textPairs(LightColorScheme), TEXT)

    @Test
    fun `dark scheme text pairs reach 4_5 to 1`() = assertPairs(textPairs(DarkColorScheme), TEXT)

    @Test
    fun `light scheme non-text pairs reach 3 to 1`() =
        assertPairs(nonTextPairs(LightColorScheme, LightExtendedColors), NON_TEXT)

    @Test
    fun `dark scheme non-text pairs reach 3 to 1`() =
        assertPairs(nonTextPairs(DarkColorScheme, DarkExtendedColors), NON_TEXT)

    @Test
    fun `contrast ratio matches known WCAG values`() {
        assertRatio(21.0, contrastRatio(Color.Black, Color.White))
        assertRatio(1.0, contrastRatio(Color.White, Color.White))
        // #767676 on white is the classic lightest grey that still passes AA for body text.
        assertRatio(4.54, contrastRatio(Color(0xFF767676), Color.White))
    }

    private fun textPairs(scheme: ColorScheme): List<RolePair> = buildList {
        scheme.surfaces().forEach { (name, surface) ->
            add(RolePair("onSurface", scheme.onSurface, name, surface))
            add(RolePair("onSurfaceVariant", scheme.onSurfaceVariant, name, surface))
        }
        add(RolePair("onBackground", scheme.onBackground, "background", scheme.background))
        // Accent roles used as text (links, section titles, text buttons) on the surfaces they sit on.
        scheme.contentSurfaces().forEach { (name, surface) ->
            add(RolePair("primary", scheme.primary, name, surface))
            add(RolePair("secondary", scheme.secondary, name, surface))
            add(RolePair("tertiary", scheme.tertiary, name, surface))
            add(RolePair("error", scheme.error, name, surface))
        }
        add(RolePair("onPrimary", scheme.onPrimary, "primary", scheme.primary))
        add(RolePair("onPrimaryContainer", scheme.onPrimaryContainer, "primaryContainer", scheme.primaryContainer))
        add(RolePair("onSecondary", scheme.onSecondary, "secondary", scheme.secondary))
        add(
            RolePair(
                "onSecondaryContainer",
                scheme.onSecondaryContainer,
                "secondaryContainer",
                scheme.secondaryContainer,
            ),
        )
        add(RolePair("onTertiary", scheme.onTertiary, "tertiary", scheme.tertiary))
        add(
            RolePair(
                "onTertiaryContainer",
                scheme.onTertiaryContainer,
                "tertiaryContainer",
                scheme.tertiaryContainer,
            ),
        )
        add(RolePair("onError", scheme.onError, "error", scheme.error))
        add(RolePair("onErrorContainer", scheme.onErrorContainer, "errorContainer", scheme.errorContainer))
        add(RolePair("inverseOnSurface", scheme.inverseOnSurface, "inverseSurface", scheme.inverseSurface))
        add(RolePair("inversePrimary", scheme.inversePrimary, "inverseSurface", scheme.inverseSurface))
        add(RolePair("onPrimaryFixed", scheme.onPrimaryFixed, "primaryFixed", scheme.primaryFixed))
        add(RolePair("onPrimaryFixedVariant", scheme.onPrimaryFixedVariant, "primaryFixed", scheme.primaryFixed))
        add(RolePair("onSecondaryFixed", scheme.onSecondaryFixed, "secondaryFixed", scheme.secondaryFixed))
        add(
            RolePair(
                "onSecondaryFixedVariant",
                scheme.onSecondaryFixedVariant,
                "secondaryFixed",
                scheme.secondaryFixed,
            ),
        )
        add(RolePair("onTertiaryFixed", scheme.onTertiaryFixed, "tertiaryFixed", scheme.tertiaryFixed))
        add(
            RolePair("onTertiaryFixedVariant", scheme.onTertiaryFixedVariant, "tertiaryFixed", scheme.tertiaryFixed),
        )
    }

    private fun nonTextPairs(scheme: ColorScheme, extended: CurioExtendedColors): List<RolePair> = buildList {
        // Search field outline (unfocused) and focus indicators (focused field, focused card).
        scheme.contentSurfaces().forEach { (name, surface) ->
            add(RolePair("outline", scheme.outline, name, surface))
            add(RolePair("primary", scheme.primary, name, surface))
        }
        // Icons: decorative icons in status messages and the missing-image glyph.
        add(RolePair("onSurfaceVariant", scheme.onSurfaceVariant, "background", scheme.background))
        add(
            RolePair(
                "onImagePlaceholder",
                extended.onImagePlaceholder,
                "imagePlaceholder",
                extended.imagePlaceholder,
            ),
        )
    }

    private fun ColorScheme.surfaces(): List<Pair<String, Color>> = listOf(
        "background" to background,
        "surface" to surface,
        "surfaceDim" to surfaceDim,
        "surfaceBright" to surfaceBright,
        "surfaceVariant" to surfaceVariant,
        "surfaceContainerLowest" to surfaceContainerLowest,
        "surfaceContainerLow" to surfaceContainerLow,
        "surfaceContainer" to surfaceContainer,
        "surfaceContainerHigh" to surfaceContainerHigh,
        "surfaceContainerHighest" to surfaceContainerHighest,
    )

    /** Surfaces that hold content in Curio: screen background, cards and menus. */
    private fun ColorScheme.contentSurfaces(): List<Pair<String, Color>> = listOf(
        "background" to background,
        "surface" to surface,
        "surfaceContainerLowest" to surfaceContainerLowest,
        "surfaceContainerLow" to surfaceContainerLow,
    )

    private fun assertPairs(pairs: List<RolePair>, minimum: Double) {
        val failures =
            pairs
                .map { it to contrastRatio(it.foreground, it.background) }
                .filter { (_, ratio) -> ratio < minimum }
                .map { (pair, ratio) -> "${pair.foregroundName} on ${pair.backgroundName}: ${"%.2f".format(ratio)}:1" }
        assertTrue(failures.isEmpty(), "Pairs below $minimum:1 -> $failures")
    }

    private fun assertRatio(expected: Double, actual: Double) =
        assertTrue(kotlin.math.abs(expected - actual) < 0.01, "Expected $expected but was $actual")

    private data class RolePair(
        val foregroundName: String,
        val foreground: Color,
        val backgroundName: String,
        val background: Color,
    )

    private companion object {
        const val TEXT = 4.5
        const val NON_TEXT = 3.0
    }
}

/** WCAG 2.2 contrast ratio. Translucent foregrounds are composited over the background first. */
internal fun contrastRatio(foreground: Color, background: Color): Double {
    val lighter = relativeLuminance(foreground.compositeOver(background))
    val darker = relativeLuminance(background)
    val (high, low) = if (lighter >= darker) lighter to darker else darker to lighter
    return (high + LUMINANCE_OFFSET) / (low + LUMINANCE_OFFSET)
}

private fun relativeLuminance(color: Color): Double {
    val argb = color.toArgb()
    fun channel(shift: Int): Double {
        val srgb = ((argb shr shift) and 0xFF) / 255.0
        return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}

private const val LUMINANCE_OFFSET = 0.05
