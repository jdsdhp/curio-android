package com.jdsdhp.curio.core.designsystem.preview

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * The preview matrix every component state is checked against. Screenshot tests render the same
 * five configurations (see PreviewConfig in the screenshot tests).
 */
@Preview(name = "Light", widthDp = PREVIEW_WIDTH)
@Preview(
    name = "Dark",
    widthDp = PREVIEW_WIDTH,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Preview(name = "Font scale 200%", widthDp = PREVIEW_WIDTH, fontScale = 2f)
@Preview(name = "Right to left (ar-XB)", widthDp = PREVIEW_WIDTH, locale = "ar-rXB")
@Preview(name = "Pseudolocale (en-XA)", widthDp = PREVIEW_WIDTH, locale = "en-rXA")
annotation class CurioPreviews

internal const val PREVIEW_WIDTH = 360
