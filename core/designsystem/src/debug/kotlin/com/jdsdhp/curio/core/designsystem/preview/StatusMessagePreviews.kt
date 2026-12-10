package com.jdsdhp.curio.core.designsystem.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jdsdhp.curio.core.designsystem.R
import com.jdsdhp.curio.core.designsystem.component.StatusMessage
import com.jdsdhp.curio.core.designsystem.icon.CurioIcons

@CurioPreviews
@Composable
internal fun StatusMessageInitialPreview() = CurioPreviewSurface {
    StatusMessage(
        title = stringResource(R.string.preview_initial_title),
        body = stringResource(R.string.preview_initial_body),
        icon = CurioIcons.Search,
    )
}

@CurioPreviews
@Composable
internal fun StatusMessageEmptyPreview() = CurioPreviewSurface {
    StatusMessage(
        title = stringResource(R.string.preview_empty_title),
        body = stringResource(R.string.preview_empty_body),
        icon = CurioIcons.SearchOff,
    )
}

@CurioPreviews
@Composable
internal fun StatusMessageErrorPreview() = CurioPreviewSurface {
    StatusMessage(
        title = stringResource(R.string.preview_error_title),
        body = stringResource(R.string.preview_error_body),
        icon = CurioIcons.Error,
        actionLabel = stringResource(R.string.preview_retry),
        onAction = {},
    )
}

@CurioPreviews
@Composable
internal fun StatusMessageOfflinePreview() = CurioPreviewSurface {
    StatusMessage(
        title = stringResource(R.string.preview_offline_title),
        body = stringResource(R.string.preview_offline_body),
        icon = CurioIcons.Offline,
        actionLabel = stringResource(R.string.preview_retry),
        onAction = {},
    )
}
