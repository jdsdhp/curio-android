package com.jdsdhp.curio

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.WindowManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The activity's window settings, which act before Compose draws anything. A plain [Application]
 * stands in for the app's own, which would start Koin for every test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class MainActivityWindowTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    // The constant is deprecated for code that sets it at runtime from Android 11 on, where insets
    // replace it; the manifest attribute is still what older versions read.
    @Suppress("DEPRECATION")
    @Test
    fun `the window resizes for the keyboard`() {
        // Compose's imePadding() needs adjustResize on Android 10 and earlier; without it the
        // window pans and the keyboard can cover the search results.
        val info = context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)

        assertEquals(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
            info.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST,
        )
    }

    @Test
    fun `the launch window is light in light mode`() {
        assertTrue(windowThemeIsLight())
    }

    @Test
    @Config(qualifiers = "night")
    fun `the launch window is dark in dark mode`() {
        // Otherwise a dark-mode user sees a white window before the first frame.
        assertFalse(windowThemeIsLight())
    }

    private fun windowThemeIsLight(): Boolean {
        val value = TypedValue()
        ContextThemeWrapper(context, R.style.Theme_Curio).theme
            .resolveAttribute(android.R.attr.isLightTheme, value, true)
        return value.data != 0
    }
}
