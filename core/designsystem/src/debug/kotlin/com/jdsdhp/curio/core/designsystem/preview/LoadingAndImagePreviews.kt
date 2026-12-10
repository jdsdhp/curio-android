package com.jdsdhp.curio.core.designsystem.preview

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jdsdhp.curio.core.designsystem.component.RemoteImage
import com.jdsdhp.curio.core.designsystem.component.SkeletonList

@CurioPreviews
@Composable
internal fun SkeletonListPreview() = CurioPreviewSurface { SkeletonList(itemCount = 3) }

@Composable
private fun SampleImage(url: String?) =
    RemoteImage(url = url, contentDescription = null, modifier = Modifier.size(width = 160.dp, height = 120.dp))

@CurioPreviews
@Composable
internal fun RemoteImageLoadedPreview() = CurioPreviewSurface { SampleImage(PreviewImages.LANDSCAPE) }

@CurioPreviews
@Composable
internal fun RemoteImageLoadingPreview() = CurioPreviewSurface { SampleImage(PreviewImages.LOADING) }

@CurioPreviews
@Composable
internal fun RemoteImageErrorPreview() = CurioPreviewSurface { SampleImage(PreviewImages.ERROR) }

@CurioPreviews
@Composable
internal fun RemoteImageMissingPreview() = CurioPreviewSurface { SampleImage(url = null) }
