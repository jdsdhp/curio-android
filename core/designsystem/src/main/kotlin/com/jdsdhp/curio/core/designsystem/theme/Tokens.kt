package com.jdsdhp.curio.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Reference tier: the 4 dp grid every spacing value is a multiple of. */
private val GridUnit = 4.dp

/** Reference tier: animation durations, in milliseconds. */
internal object CurioDurations {
    const val SHIMMER = 1_200
}

/**
 * Spacing scale on the 4 dp grid. Read it through [CurioTheme.spacing].
 *
 * @property xs Between an icon and its label, or between tightly related lines.
 * @property s Inside compact components, between stacked texts.
 * @property m Screen edges and padding inside cards.
 * @property l Between sections.
 * @property xl Around empty and error states.
 */
@Immutable
data class CurioSpacing(
    val xs: Dp = GridUnit,
    val s: Dp = GridUnit * 2,
    val m: Dp = GridUnit * 4,
    val l: Dp = GridUnit * 6,
    val xl: Dp = GridUnit * 8,
)

/**
 * Elevation levels. Curio is mostly flat: surfaces are separated by tone, not by shadow.
 *
 * @property flat Cards and app bars at rest.
 * @property raised Content that scrolls under an app bar.
 */
@Immutable
data class CurioElevation(val flat: Dp = 0.dp, val raised: Dp = 3.dp)

/**
 * Motion preferences.
 *
 * @property reduced True when the person turned animations off in the system settings
 * ("Remove animations"). Components replace movement with a static state when it is set.
 */
@Immutable
data class CurioMotion(val reduced: Boolean = false)

internal val LocalCurioSpacing = staticCompositionLocalOf { CurioSpacing() }
internal val LocalCurioElevation = staticCompositionLocalOf { CurioElevation() }
internal val LocalCurioMotion = staticCompositionLocalOf { CurioMotion() }
