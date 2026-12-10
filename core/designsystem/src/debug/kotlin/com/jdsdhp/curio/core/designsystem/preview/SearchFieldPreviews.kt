package com.jdsdhp.curio.core.designsystem.preview

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.res.stringResource
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.component.CurioSearchField

@CurioPreviews
@Composable
internal fun SearchFieldIdlePreview() = CurioPreviewSurface {
    CurioSearchField(query = "", onQueryChange = {}, onSearch = {})
}

@CurioPreviews
@Composable
internal fun SearchFieldFocusedPreview() = CurioPreviewSurface {
    CurioSearchField(query = "", onQueryChange = {}, onSearch = {}, interactionSource = rememberFocused())
}

@CurioPreviews
@Composable
internal fun SearchFieldTypingPreview() = CurioPreviewSurface {
    CurioSearchField(
        query = stringResource(R.string.preview_query),
        onQueryChange = {},
        onSearch = {},
        interactionSource = rememberFocused(),
    )
}

@CurioPreviews
@Composable
internal fun SearchFieldDisabledPreview() = CurioPreviewSurface {
    CurioSearchField(query = stringResource(R.string.preview_query), onQueryChange = {
    }, onSearch = {}, enabled = false)
}

/** An interaction source that reports focus, to render the focused state without a keyboard. */
@Composable
internal fun rememberFocused(): MutableInteractionSource = rememberEmitting(FocusInteraction.Focus())

/**
 * An interaction source that emits [interaction] once its observers are listening. Interactions
 * are not replayed, so emitting in the first frame would reach nobody.
 */
@Composable
internal fun rememberEmitting(interaction: Interaction): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(source) {
        withFrameNanos {}
        source.emit(interaction)
    }
    return source
}
