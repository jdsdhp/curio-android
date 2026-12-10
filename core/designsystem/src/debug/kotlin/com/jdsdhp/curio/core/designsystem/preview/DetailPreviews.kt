package com.jdsdhp.curio.core.designsystem.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.component.CurioTopAppBar
import com.jdsdhp.curio.core.designsystem.component.DetailHeader
import com.jdsdhp.curio.core.designsystem.component.MetadataRow
import com.jdsdhp.curio.core.designsystem.component.MetadataSection

/** A portrait image in the 4:3 frame: letterboxed, never cropped. */
@CurioPreviews
@Composable
internal fun DetailHeaderPreview() = CurioPreviewSurface(padded = false) {
    DetailHeader(
        title = stringResource(R.string.preview_dragon_robe_title),
        imageUrl = PreviewImages.PORTRAIT,
        imageContentDescription = stringResource(R.string.preview_dragon_robe_image),
        subtitle = stringResource(R.string.preview_dragon_robe_subtitle),
    )
}

@CurioPreviews
@Composable
internal fun DetailHeaderNoImagePreview() = CurioPreviewSurface(padded = false) {
    DetailHeader(
        title = stringResource(R.string.preview_tea_bowl_title),
        imageUrl = null,
        subtitle = stringResource(R.string.preview_teapot_maker),
    )
}

/** The place of origin is missing, so its row is not drawn. */
@CurioPreviews
@Composable
internal fun MetadataSectionPreview() = CurioPreviewSurface(padded = false) {
    MetadataSection(title = stringResource(R.string.preview_section_details)) {
        MetadataRow(
            stringResource(R.string.preview_label_object_type),
            stringResource(R.string.preview_value_object_type),
        )
        MetadataRow(
            stringResource(R.string.preview_label_materials),
            stringResource(R.string.preview_value_materials),
        )
        MetadataRow(stringResource(R.string.preview_label_place), value = null)
        MetadataRow(
            stringResource(R.string.preview_label_dimensions),
            stringResource(R.string.preview_value_dimensions),
        )
        MetadataRow(
            stringResource(R.string.preview_label_accession),
            stringResource(R.string.preview_value_accession),
        )
    }
}

@CurioPreviews
@Composable
internal fun TopAppBarPreview() = CurioPreviewSurface(padded = false) {
    CurioTopAppBar(title = stringResource(R.string.preview_app_name))
}

@CurioPreviews
@Composable
internal fun TopAppBarWithBackPreview() = CurioPreviewSurface(padded = false) {
    CurioTopAppBar(title = stringResource(R.string.preview_dragon_robe_title), onBack = {})
}
