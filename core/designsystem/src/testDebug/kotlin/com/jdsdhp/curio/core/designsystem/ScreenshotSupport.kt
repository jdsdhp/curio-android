package com.jdsdhp.curio.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import com.github.takahirom.roborazzi.RoborazziOptions
import com.jdsdhp.curio.core.designsystem.preview.DetailHeaderNoImagePreview
import com.jdsdhp.curio.core.designsystem.preview.DetailHeaderPreview
import com.jdsdhp.curio.core.designsystem.preview.MetadataSectionPreview
import com.jdsdhp.curio.core.designsystem.preview.ObjectCardDefaultPreview
import com.jdsdhp.curio.core.designsystem.preview.ObjectCardFocusedPreview
import com.jdsdhp.curio.core.designsystem.preview.ObjectCardImageErrorPreview
import com.jdsdhp.curio.core.designsystem.preview.ObjectCardImageLoadingPreview
import com.jdsdhp.curio.core.designsystem.preview.ObjectCardNoImagePreview
import com.jdsdhp.curio.core.designsystem.preview.ObjectCardPressedPreview
import com.jdsdhp.curio.core.designsystem.preview.RemoteImageErrorPreview
import com.jdsdhp.curio.core.designsystem.preview.RemoteImageLoadedPreview
import com.jdsdhp.curio.core.designsystem.preview.RemoteImageLoadingPreview
import com.jdsdhp.curio.core.designsystem.preview.RemoteImageMissingPreview
import com.jdsdhp.curio.core.designsystem.preview.SearchFieldDisabledPreview
import com.jdsdhp.curio.core.designsystem.preview.SearchFieldFocusedPreview
import com.jdsdhp.curio.core.designsystem.preview.SearchFieldIdlePreview
import com.jdsdhp.curio.core.designsystem.preview.SearchFieldTypingPreview
import com.jdsdhp.curio.core.designsystem.preview.SkeletonListPreview
import com.jdsdhp.curio.core.designsystem.preview.StatusMessageEmptyPreview
import com.jdsdhp.curio.core.designsystem.preview.StatusMessageErrorPreview
import com.jdsdhp.curio.core.designsystem.preview.StatusMessageInitialPreview
import com.jdsdhp.curio.core.designsystem.preview.StatusMessageOfflinePreview
import com.jdsdhp.curio.core.designsystem.preview.TopAppBarPreview
import com.jdsdhp.curio.core.designsystem.preview.TopAppBarWithBackPreview
import org.junit.rules.TestRule
import org.robolectric.RuntimeEnvironment

/** A phone-sized window at 2x density, so goldens are sharp but small. */
internal const val DEVICE_QUALIFIERS = "w360dp-h800dp-xhdpi"

/** Where goldens are recorded and verified, relative to the module directory. */
internal const val SCREENSHOT_DIR = "src/testDebug/screenshots"

/**
 * The same five configurations as the CurioPreviews multipreview annotation. [qualifiers] are
 * added to [DEVICE_QUALIFIERS] with Robolectric's "+" syntax. The ar-XB pseudolocale lays out
 * right to left because the debug manifest declares `android:supportsRtl`, as the app does.
 */
enum class PreviewConfig(val qualifiers: String?, val fontScale: Float = 1f) {
    Light(qualifiers = null),
    Dark(qualifiers = "+night"),
    FontScale200(qualifiers = null, fontScale = 2f),
    RtlArXB(qualifiers = "+ar-rXB"),
    PseudoEnXA(qualifiers = "+en-rXA"),
}

/** One component state, rendered by its preview function. */
class ComponentState(val name: String, val content: @Composable () -> Unit) {
    override fun toString() = name
}

internal val ComponentStates =
    listOf(
        ComponentState("SearchField_Idle") { SearchFieldIdlePreview() },
        ComponentState("SearchField_Focused") { SearchFieldFocusedPreview() },
        ComponentState("SearchField_Typing") { SearchFieldTypingPreview() },
        ComponentState("SearchField_Disabled") { SearchFieldDisabledPreview() },
        ComponentState("ObjectCard_Default") { ObjectCardDefaultPreview() },
        ComponentState("ObjectCard_Pressed") { ObjectCardPressedPreview() },
        ComponentState("ObjectCard_Focused") { ObjectCardFocusedPreview() },
        ComponentState("ObjectCard_ImageLoading") { ObjectCardImageLoadingPreview() },
        ComponentState("ObjectCard_ImageError") { ObjectCardImageErrorPreview() },
        ComponentState("ObjectCard_NoImage") { ObjectCardNoImagePreview() },
        ComponentState("SkeletonList") { SkeletonListPreview() },
        ComponentState("RemoteImage_Loaded") { RemoteImageLoadedPreview() },
        ComponentState("RemoteImage_Loading") { RemoteImageLoadingPreview() },
        ComponentState("RemoteImage_Error") { RemoteImageErrorPreview() },
        ComponentState("RemoteImage_Missing") { RemoteImageMissingPreview() },
        ComponentState("StatusMessage_Initial") { StatusMessageInitialPreview() },
        ComponentState("StatusMessage_Empty") { StatusMessageEmptyPreview() },
        ComponentState("StatusMessage_Error") { StatusMessageErrorPreview() },
        ComponentState("StatusMessage_Offline") { StatusMessageOfflinePreview() },
        ComponentState("DetailHeader_Image") { DetailHeaderPreview() },
        ComponentState("DetailHeader_NoImage") { DetailHeaderNoImagePreview() },
        ComponentState("MetadataSection") { MetadataSectionPreview() },
        ComponentState("TopAppBar") { TopAppBarPreview() },
        ComponentState("TopAppBar_Back") { TopAppBarWithBackPreview() },
    )

/**
 * A golden fails when more than 1% of its pixels differ beyond Roborazzi's per-pixel color
 * tolerance. Font hinting and anti-aliasing differences between macOS and Linux touch only
 * glyph edges, well under 1% of a component image; a changed color token, spacing value or
 * string changes far more.
 *
 * A getter rather than a stored value: RoborazziOptions may only be built inside the Robolectric
 * sandbox, and this file is also loaded outside it to list the test parameters.
 */
internal val ScreenshotOptions: RoborazziOptions
    get() = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f),
    )

/** Applies a [PreviewConfig] before the activity under test starts. */
class PreviewConfigRule(private val config: PreviewConfig) : TestRule {
    override fun apply(base: org.junit.runners.model.Statement, description: org.junit.runner.Description) =
        object : org.junit.runners.model.Statement() {
            override fun evaluate() {
                config.qualifiers?.let(RuntimeEnvironment::setQualifiers)
                RuntimeEnvironment.setFontScale(config.fontScale)
                base.evaluate()
            }
        }
}

internal const val CAPTURE_TAG = "capture"

/**
 * Hosts a preview the way Android Studio does: in inspection mode, so Coil serves the preview
 * images, and wrapped so the capture is as tall as the component rather than the window.
 */
@Composable
internal fun ScreenshotHost(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        Box(modifier = Modifier.testTag(CAPTURE_TAG)) { content() }
    }
}
