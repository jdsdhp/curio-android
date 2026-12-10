package com.jdsdhp.curio.feature.catalog.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.fold
import com.jdsdhp.curio.core.domain.usecase.GetObjectDetailUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State holder of the detail screen of the object with system number [objectId].
 *
 * The id comes from the navigation key and is passed in as a Koin parameter. Loading starts as
 * soon as the ViewModel is created and runs in `viewModelScope`, so it is cancelled when the
 * screen leaves the back stack.
 */
class DetailViewModel(private val objectId: String, private val getObjectDetail: GetObjectDetailUseCase) :
    ViewModel() {

    private val mutableUiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)

    /** What the screen shows. */
    val uiState: StateFlow<DetailUiState> = mutableUiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    /** Loads the object again after an error. */
    fun onRetry() {
        load()
    }

    private fun load() {
        loadJob?.cancel()
        mutableUiState.value = DetailUiState.Loading
        loadJob = viewModelScope.launch {
            mutableUiState.value = getObjectDetail(objectId).fold(
                onSuccess = { detail -> DetailUiState.Content(detail) },
                onFailure = { error ->
                    if (error == DomainError.NotFound) DetailUiState.NotFound else DetailUiState.Error(error)
                },
            )
        }
    }
}
