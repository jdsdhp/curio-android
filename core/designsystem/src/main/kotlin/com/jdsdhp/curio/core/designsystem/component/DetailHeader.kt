package com.jdsdhp.curio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme

/**
 * The top of an object's detail screen: the hero image, then the title as the screen's heading
 * and an optional subtitle such as "Unknown maker · China · 1875–1908".
 *
 * The image is letterboxed rather than cropped, so the whole object stays visible.
 *
 * @param imageContentDescription Describes the image for screen readers; null treats it as
 * decorative, which suits images whose only content is the titled object.
 */
@Composable
fun DetailHeader(
    title: String,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    imageContentDescription: String? = null,
    subtitle: String? = null,
) {
    val spacing = CurioTheme.spacing
    Column(modifier = modifier.fillMaxWidth()) {
        RemoteImage(
            url = imageUrl,
            contentDescription = imageContentDescription,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(DetailHeaderDefaults.IMAGE_ASPECT_RATIO),
            contentScale = ContentScale.Fit,
        )
        Column(
            modifier = Modifier.padding(horizontal = spacing.m, vertical = spacing.l),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = CurioTheme.typography.headlineMedium,
                color = CurioTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = CurioTheme.typography.bodyLarge,
                    color = CurioTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal object DetailHeaderDefaults {
    const val IMAGE_ASPECT_RATIO = 4f / 3f
}
