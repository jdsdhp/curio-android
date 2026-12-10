package com.jdsdhp.curio.feature.catalog.detail

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.testing.FakeCatalogRepository
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectDetail
import com.jdsdhp.curio.core.domain.usecase.GetObjectDetailUseCase
import com.jdsdhp.curio.feature.catalog.testing.MainDispatcherRule
import com.jdsdhp.curio.feature.catalog.testing.create
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCatalogRepository()
    private val detail = sampleArtObjectDetail(id = OBJECT_ID)

    private fun createViewModel() = DetailViewModel(OBJECT_ID, GetObjectDetailUseCase(repository))

    @Test
    fun `shows loading and then the object`() = runTest {
        repository.setDetailResult(OBJECT_ID, DomainResult.Success(detail))
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.Content(detail), awaitItem())
        }
        assertEquals(listOf(OBJECT_ID), repository.detailCalls)
    }

    @Test
    fun `stays loading while the request is in flight`() = runTest {
        val gate = repository.holdDetail(OBJECT_ID)
        val viewModel = createViewModel()
        runCurrent()

        assertTrue(gate.isWaiting)
        assertEquals(DetailUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `a missing object is not found`() = runTest {
        repository.setDetailResult(OBJECT_ID, DomainResult.Failure(DomainError.NotFound))
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(DetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `other failures are retryable errors`() = runTest {
        listOf(DomainError.Network, DomainError.Server(500), DomainError.Unknown).forEach { error ->
            repository.setDetailResult(OBJECT_ID, DomainResult.Failure(error))
            val viewModel = createViewModel()
            advanceUntilIdle()

            assertEquals(DetailUiState.Error(error), viewModel.uiState.value)
        }
    }

    @Test
    fun `retry loads the object again`() = runTest {
        repository.setDetailResult(OBJECT_ID, DomainResult.Failure(DomainError.Network))
        val viewModel = createViewModel()
        advanceUntilIdle()
        repository.setDetailResult(OBJECT_ID, DomainResult.Success(detail))

        viewModel.uiState.test {
            assertEquals(DetailUiState.Error(DomainError.Network), awaitItem())
            viewModel.onRetry()
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.Content(detail), awaitItem())
        }
        assertEquals(2, repository.detailCalls.size)
    }

    @Test
    fun `clearing the view model cancels the in-flight request`() = runTest {
        val gate = repository.holdDetail(OBJECT_ID)
        val store = ViewModelStore()
        store.create { createViewModel() }
        runCurrent()
        assertTrue(gate.isWaiting)

        store.clear()
        runCurrent()

        assertTrue(gate.wasCancelled)
    }

    private companion object {
        const val OBJECT_ID = "O12345"
    }
}
