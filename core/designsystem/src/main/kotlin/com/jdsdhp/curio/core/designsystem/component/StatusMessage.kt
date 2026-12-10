package com.jdsdhp.curio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme

/**
 * A full-width message that replaces content: the first search prompt, no results, an error or
 * being offline. The state is carried by the icon and the words, never by color alone.
 *
 * Icon, title and body form one screen reader stop, announced politely when it appears. The
 * action, when both [actionLabel] and [onAction] are given, is a separate button.
 *
 * @param icon Decorative glyph above the title, such as [com.jdsdhp.curio.core.designsystem.icon.CurioIcons.Offline].
 */
@Composable
fun StatusMessage(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val spacing = CurioTheme.spacing
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.l, vertical = spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.l),
    ) {
        Column(
            modifier =
                Modifier.semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.s),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(StatusMessageDefaults.IconSize),
                    tint = CurioTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = CurioTheme.typography.titleLarge,
                color = CurioTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (body != null) {
                Text(
                    text = body,
                    style = CurioTheme.typography.bodyMedium,
                    color = CurioTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) {
                Text(text = actionLabel)
            }
        }
    }
}

internal object StatusMessageDefaults {
    val IconSize = 48.dp
}
