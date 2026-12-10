package com.jdsdhp.curio.feature.catalog.detail

import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.DomainError

/** What the detail screen shows. */
sealed interface DetailUiState {
    /** The object is being loaded. */
    data object Loading : DetailUiState

    /** The object was loaded. */
    data class Content(
        /** Everything known about the object. */
        val detail: ArtObjectDetail,
    ) : DetailUiState

    /**
     * The object does not exist. Kept apart from [Error] because retrying cannot help, so the
     * screen offers no retry for it.
     */
    data object NotFound : DetailUiState

    /** The object could not be loaded because of [error]; it can be retried. */
    data class Error(
        /** Why loading failed, used to pick the message shown to the user. Never [DomainError.NotFound]. */
        val error: DomainError,
    ) : DetailUiState
}
