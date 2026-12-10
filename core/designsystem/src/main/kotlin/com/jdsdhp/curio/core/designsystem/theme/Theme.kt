package com.jdsdhp.curio.core.designsystem.theme

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Curio's theme. Wrap every screen in it.
 *
 * @param darkTheme Whether to use the dark color scheme. Follows the system by default.
 * @param dynamicColor Whether to take colors from the wallpaper on Android 12 and later. Off by
 * default so the oxblood brand color never tints the artwork shown on screen.
 */
@Composable
fun CurioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

            darkTheme -> DarkColorScheme

            else -> LightColorScheme
        }
    val motion = remember(context) { CurioMotion(reduced = context.animationsDisabled()) }

    CompositionLocalProvider(
        LocalCurioExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
        LocalCurioSpacing provides CurioSpacing(),
        LocalCurioElevation provides CurioElevation(),
        LocalCurioMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CurioTypography,
            shapes = CurioShapes,
            content = content,
        )
    }
}

/** Accessors for the current theme's tokens, Material 3 roles and Curio's own semantic tokens. */
object CurioTheme {
    val colorScheme: ColorScheme
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme

    val typography: Typography
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography

    val shapes: Shapes
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.shapes

    val extendedColors: CurioExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalCurioExtendedColors.current

    val spacing: CurioSpacing
        @Composable @ReadOnlyComposable
        get() = LocalCurioSpacing.current

    val elevation: CurioElevation
        @Composable @ReadOnlyComposable
        get() = LocalCurioElevation.current

    val motion: CurioMotion
        @Composable @ReadOnlyComposable
        get() = LocalCurioMotion.current
}

/** "Remove animations" in the accessibility settings sets the animator duration scale to 0. */
private fun Context.animationsDisabled(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
