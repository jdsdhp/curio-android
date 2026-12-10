package com.jdsdhp.curio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme

/** A titled group of [MetadataRow]s on the detail screen. The title is a heading. */
@Composable
fun MetadataSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = CurioTheme.spacing.m)) {
        Text(
            text = title,
            modifier =
                Modifier
                    .semantics { heading() }
                    .padding(bottom = CurioTheme.spacing.xs),
            style = CurioTheme.typography.titleSmall,
            color = CurioTheme.colorScheme.primary,
        )
        content()
    }
}

/**
 * One label and value pair, read as a single screen reader stop. Nothing is drawn when [value] is
 * null or blank, so callers can pass optional fields straight through.
 */
@Composable
fun MetadataRow(label: String, value: String?, modifier: Modifier = Modifier) {
    if (value.isNullOrBlank()) return
    val spacing = CurioTheme.spacing
    // With large text a side-by-side label would break inside words, so it moves above the value.
    val stacked = LocalDensity.current.fontScale >= MetadataDefaults.STACKED_FONT_SCALE
    Column(modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        if (stacked) {
            Column(
                modifier = Modifier.padding(vertical = spacing.s),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                MetadataLabel(label)
                MetadataValue(value, TextAlign.Start)
            }
        } else {
            Row(
                modifier = Modifier.padding(vertical = spacing.s),
                horizontalArrangement = Arrangement.spacedBy(spacing.m),
            ) {
                MetadataLabel(label, Modifier.weight(MetadataDefaults.LABEL_WEIGHT))
                MetadataValue(value, TextAlign.End, Modifier.weight(MetadataDefaults.VALUE_WEIGHT))
            }
        }
        HorizontalDivider(color = CurioTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun MetadataLabel(text: String, modifier: Modifier = Modifier) = Text(
    text = text,
    modifier = modifier,
    style = CurioTheme.typography.bodyMedium,
    color = CurioTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun MetadataValue(text: String, textAlign: TextAlign, modifier: Modifier = Modifier) = Text(
    text = text,
    modifier = modifier,
    style = CurioTheme.typography.bodyMedium,
    color = CurioTheme.colorScheme.onSurface,
    textAlign = textAlign,
)

internal object MetadataDefaults {
    const val LABEL_WEIGHT = 0.4f
    const val VALUE_WEIGHT = 0.6f
    const val STACKED_FONT_SCALE = 1.5f
}
