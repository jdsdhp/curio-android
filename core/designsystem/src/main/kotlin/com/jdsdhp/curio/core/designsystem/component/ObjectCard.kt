package com.jdsdhp.curio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme

/**
 * One object in a list of search results: a thumbnail, the object's title and up to two short
 * lines such as maker and date. The whole card is a single touch target and a single screen
 * reader stop that reads the texts in order.
 *
 * @param imageUrl Thumbnail URL, or null when the object has no image. The thumbnail is
 * decorative: the title already names the object.
 * @param interactionSource Hoisted interactions, for callers that observe press or focus.
 */
@Composable
fun ObjectCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    maker: String? = null,
    date: String? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectIsPressedAsState()
    val colors = CurioTheme.colorScheme
    val spacing = CurioTheme.spacing
    val shape = CurioTheme.shapes.medium

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (pressed) colors.surfaceContainerHigh else colors.surfaceContainerLowest)
                .border(
                    width = ObjectCardDefaults.FocusBorderWidth,
                    color = if (focused) colors.primary else colors.surfaceContainerLowest.copy(alpha = 0f),
                    shape = shape,
                ).clickable(
                    interactionSource = interactions,
                    indication = ripple(),
                    onClickLabel = stringResource(R.string.designsystem_open_details),
                    role = Role.Button,
                    onClick = onClick,
                ).padding(spacing.s),
        horizontalArrangement = Arrangement.spacedBy(spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RemoteImage(
            url = imageUrl,
            contentDescription = null,
            modifier =
                Modifier
                    .size(ObjectCardDefaults.ThumbnailSize)
                    .clip(CurioTheme.shapes.small),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = title,
                style = CurioTheme.typography.titleLarge,
                color = colors.onSurface,
            )
            listOfNotNull(maker, date).filter { it.isNotBlank() }.forEach { line ->
                Text(
                    text = line,
                    style = CurioTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

internal object ObjectCardDefaults {
    val ThumbnailSize = 72.dp
    val FocusBorderWidth = 2.dp
}
