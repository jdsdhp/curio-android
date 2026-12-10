package com.jdsdhp.curio.core.designsystem.preview

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.component.ObjectCard

@Composable
private fun DragonRobeCard(
    imageUrl: String? = PreviewImages.LANDSCAPE,
    interactionSource: MutableInteractionSource? = null,
) = ObjectCard(
    title = stringResource(R.string.preview_dragon_robe_title),
    onClick = {},
    imageUrl = imageUrl,
    maker = stringResource(R.string.preview_dragon_robe_maker),
    date = stringResource(R.string.preview_dragon_robe_date),
    interactionSource = interactionSource,
)

@CurioPreviews
@Composable
internal fun ObjectCardDefaultPreview() = CurioPreviewSurface { DragonRobeCard() }

@CurioPreviews
@Composable
internal fun ObjectCardPressedPreview() = CurioPreviewSurface {
    DragonRobeCard(interactionSource = rememberEmitting(PressInteraction.Press(Offset.Zero)))
}

@CurioPreviews
@Composable
internal fun ObjectCardFocusedPreview() = CurioPreviewSurface { DragonRobeCard(interactionSource = rememberFocused()) }

@CurioPreviews
@Composable
internal fun ObjectCardImageLoadingPreview() = CurioPreviewSurface { DragonRobeCard(imageUrl = PreviewImages.LOADING) }

@CurioPreviews
@Composable
internal fun ObjectCardImageErrorPreview() = CurioPreviewSurface { DragonRobeCard(imageUrl = PreviewImages.ERROR) }

/** No image and a long title: the text wraps instead of being cut. */
@CurioPreviews
@Composable
internal fun ObjectCardNoImagePreview() = CurioPreviewSurface {
    ObjectCard(
        title = stringResource(R.string.preview_tea_bowl_title),
        onClick = {},
        imageUrl = null,
        maker = stringResource(R.string.preview_teapot_maker),
        date = stringResource(R.string.preview_teapot_date),
    )
}
