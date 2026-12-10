package com.jdsdhp.curio.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.theme.CurioDurations
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme

/**
 * A list of [SkeletonCard]s shown while results load. Screen readers hear a single polite
 * [contentDescription] announcement ("Loading results" by default) instead of a series of empty
 * cards.
 */
@Composable
fun SkeletonList(
    modifier: Modifier = Modifier,
    itemCount: Int = SkeletonDefaults.ITEM_COUNT,
    contentDescription: String = stringResource(R.string.designsystem_loading_results),
) {
    Column(
        modifier =
            modifier.semantics {
                this.contentDescription = contentDescription
                liveRegion = LiveRegionMode.Polite
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
        verticalArrangement = Arrangement.spacedBy(CurioTheme.spacing.s),
    ) {
        repeat(itemCount) { SkeletonCard() }
    }
}

/**
 * The loading placeholder of an [ObjectCard], with the same size and layout. A highlight sweeps
 * across it in the reading direction, unless the person turned animations off. It is hidden from
 * accessibility services; [SkeletonList] announces the loading state instead.
 */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    val spacing = CurioTheme.spacing
    val progress = rememberShimmerProgress()
    val base = CurioTheme.extendedColors.skeletonBase
    val highlight = CurioTheme.extendedColors.skeletonHighlight
    val bone = Modifier.shimmer(progress, base, highlight)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(CurioTheme.shapes.medium)
                .background(CurioTheme.colorScheme.surfaceContainerLowest)
                .padding(spacing.s)
                .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(ObjectCardDefaults.ThumbnailSize)
                    .clip(CurioTheme.shapes.small)
                    .then(bone),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.s),
        ) {
            SkeletonDefaults.LineWidths.forEachIndexed { index, width ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(width)
                            .height(if (index == 0) SkeletonDefaults.TitleHeight else SkeletonDefaults.LineHeight)
                            .clip(CurioTheme.shapes.extraSmall)
                            .then(bone),
                )
            }
        }
    }
}

/** Shimmer position from 0 to 1, or [NO_SHIMMER] when animations are off. */
@Composable
private fun rememberShimmerProgress(): State<Float> = if (CurioTheme.motion.reduced) {
    StaticShimmer
} else {
    rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(CurioDurations.SHIMMER, easing = LinearEasing)),
        label = "shimmerProgress",
    )
}

/** Reads [progress] in the draw phase only, so the animation never recomposes the card. */
private fun Modifier.shimmer(progress: State<Float>, base: Color, highlight: Color): Modifier = drawBehind {
    drawRect(base)
    val fraction = progress.value
    if (fraction != NO_SHIMMER) {
        val band = size.width
        val travel = -band + fraction * (size.width + 2 * band)
        val x = if (layoutDirection == LayoutDirection.Ltr) travel else size.width - travel
        drawRect(
            Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(x - band / 2, 0f),
                end = Offset(x + band / 2, size.height),
            ),
        )
    }
}

private const val NO_SHIMMER = -1f

private object StaticShimmer : State<Float> {
    override val value: Float = NO_SHIMMER
}

internal object SkeletonDefaults {
    const val ITEM_COUNT = 4
    val LineWidths = listOf(0.7f, 0.5f, 0.3f)
    val TitleHeight = 20.dp
    val LineHeight = 14.dp
}
