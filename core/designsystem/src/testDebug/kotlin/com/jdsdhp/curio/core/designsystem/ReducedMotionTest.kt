package com.jdsdhp.curio.core.designsystem

import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.jdsdhp.curio.core.designsystem.component.SkeletonCard
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The skeleton shimmer follows the system "Remove animations" setting: two frames half a cycle
 * apart differ when animations are on and are identical when they are off.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class ReducedMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shimmer moves when animations are on`() {
        setAnimatorDurationScale(1f)
        assertTrue(shimmerFramesDiffer())
    }

    @Test
    fun `shimmer stands still when animations are removed`() {
        setAnimatorDurationScale(0f)
        assertFalse(shimmerFramesDiffer())
    }

    private fun setAnimatorDurationScale(scale: Float) {
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            scale,
        )
    }

    private fun shimmerFramesDiffer(): Boolean {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { CurioTheme(darkTheme = false) { SkeletonCard() } }
        composeRule.mainClock.advanceTimeBy(FRAME_STEP_MILLIS)
        val first = composeRule.onRoot().captureToImage()
        composeRule.mainClock.advanceTimeBy(HALF_CYCLE_MILLIS)
        val second = composeRule.onRoot().captureToImage()
        return !first.samePixelsAs(second)
    }

    private fun ImageBitmap.samePixelsAs(other: ImageBitmap): Boolean =
        toPixelMap().buffer.contentEquals(other.toPixelMap().buffer)

    private companion object {
        const val FRAME_STEP_MILLIS = 100L
        const val HALF_CYCLE_MILLIS = 600L
    }
}
