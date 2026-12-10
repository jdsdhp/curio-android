package com.jdsdhp.curio.feature.catalog.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.jdsdhp.curio.core.designsystem.component.StatusMessage
import com.jdsdhp.curio.core.designsystem.icon.CurioIcons
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.feature.catalog.R

/**
 * Explains [error] in words and an icon, with a button that retries. [title] defaults to a
 * headline for the kind of error; a caller can name what failed instead, and the body still
 * explains why.
 */
@Composable
internal fun ErrorStatus(
    error: DomainError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(error.toErrorKind().titleRes()),
) {
    val kind = error.toErrorKind()
    StatusMessage(
        title = title,
        body = stringResource(
            when (kind) {
                ErrorKind.Offline -> R.string.catalog_error_offline_body
                ErrorKind.ServiceUnavailable -> R.string.catalog_error_service_body
                ErrorKind.Unexpected -> R.string.catalog_error_unexpected_body
            },
        ),
        icon = if (kind == ErrorKind.Offline) CurioIcons.Offline else CurioIcons.Error,
        actionLabel = stringResource(R.string.catalog_retry),
        onAction = onRetry,
        modifier = modifier,
    )
}

private fun ErrorKind.titleRes(): Int = when (this) {
    ErrorKind.Offline -> R.string.catalog_error_offline_title
    ErrorKind.ServiceUnavailable -> R.string.catalog_error_service_title
    ErrorKind.Unexpected -> R.string.catalog_error_unexpected_title
}
