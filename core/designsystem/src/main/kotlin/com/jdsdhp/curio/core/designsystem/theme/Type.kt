package com.jdsdhp.curio.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jdsdhp.curio.core.designsystem.R

/*
 * Reference tier: two bundled variable fonts. Fraunces, a soft old-style serif, sets display,
 * headline and large titles like a gallery wall label; Inter carries everything people read in
 * bulk. Fonts are bundled rather than downloadable so that text renders the same on every device
 * and in every screenshot test.
 */

/** Fraunces at one weight and optical size, with the "soft" and "wonky" axes switched off. */
private fun fraunces(weight: FontWeight, opticalSize: Float): FontFamily = FontFamily(
    Font(
        resId = R.font.fraunces,
        weight = weight,
        variationSettings =
            FontVariation.Settings(
                FontVariation.weight(weight.weight),
                FontVariation.Setting("opsz", opticalSize),
                FontVariation.Setting("SOFT", 0f),
                FontVariation.Setting("WONK", 0f),
            ),
    ),
)

private val FrauncesDisplay = fraunces(FontWeight.Normal, opticalSize = 72f)
private val FrauncesHeadline = fraunces(FontWeight.SemiBold, opticalSize = 36f)
private val FrauncesTitle = fraunces(FontWeight.SemiBold, opticalSize = 24f)

private val Inter =
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold).map { weight ->
            Font(
                resId = R.font.inter,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
    )

/** System tier: every Material 3 type role. Sizes follow the M3 baseline scale, in sp only. */
internal val CurioTypography =
    Typography(
        displayLarge = style(FrauncesDisplay, FontWeight.Normal, size = 57, lineHeight = 64, tracking = -0.25),
        displayMedium = style(FrauncesDisplay, FontWeight.Normal, size = 45, lineHeight = 52),
        displaySmall = style(FrauncesDisplay, FontWeight.Normal, size = 36, lineHeight = 44),
        headlineLarge = style(FrauncesHeadline, FontWeight.SemiBold, size = 32, lineHeight = 40),
        headlineMedium = style(FrauncesHeadline, FontWeight.SemiBold, size = 28, lineHeight = 36),
        headlineSmall = style(FrauncesHeadline, FontWeight.SemiBold, size = 24, lineHeight = 32),
        titleLarge = style(FrauncesTitle, FontWeight.SemiBold, size = 22, lineHeight = 28),
        titleMedium = style(Inter, FontWeight.SemiBold, size = 16, lineHeight = 24, tracking = 0.15),
        titleSmall = style(Inter, FontWeight.SemiBold, size = 14, lineHeight = 20, tracking = 0.1),
        bodyLarge = style(Inter, FontWeight.Normal, size = 16, lineHeight = 24, tracking = 0.5),
        bodyMedium = style(Inter, FontWeight.Normal, size = 14, lineHeight = 20, tracking = 0.25),
        bodySmall = style(Inter, FontWeight.Normal, size = 12, lineHeight = 16, tracking = 0.4),
        labelLarge = style(Inter, FontWeight.Medium, size = 14, lineHeight = 20, tracking = 0.1),
        labelMedium = style(Inter, FontWeight.Medium, size = 12, lineHeight = 16, tracking = 0.5),
        labelSmall = style(Inter, FontWeight.Medium, size = 11, lineHeight = 16, tracking = 0.5),
    )

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    tracking: Double = 0.0,
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
)
