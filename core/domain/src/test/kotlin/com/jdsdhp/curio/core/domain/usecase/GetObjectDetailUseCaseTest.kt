package com.jdsdhp.curio.core.domain.usecase

import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.testing.FakeCatalogRepository
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectDetail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class GetObjectDetailUseCaseTest {
    private val repository = FakeCatalogRepository()
    private val getObjectDetail = GetObjectDetailUseCase(repository)

    @Test
    fun `returns the detail provided by the repository`() = runTest {
        val detail = DomainResult.Success(sampleArtObjectDetail(id = "O94917"))
        repository.setDetailResult("O94917", detail)

        assertEquals(detail, getObjectDetail("O94917"))
    }

    @Test
    fun `propagates every repository error unchanged`() = runTest {
        val errors =
            listOf(DomainError.Network, DomainError.Server(code = 503), DomainError.NotFound, DomainError.Unknown)

        errors.forEach { error ->
            repository.setDetailResult("O94917", DomainResult.Failure(error))

            assertEquals(DomainResult.Failure(error), getObjectDetail("O94917"), "for $error")
        }
    }

    @Test
    fun `trims the id before delegating`() = runTest {
        getObjectDetail(" O94917 ")

        assertEquals(listOf("O94917"), repository.detailCalls)
    }

    @Test
    fun `blank id is not found without reaching the repository`() = runTest {
        listOf("", "  ").forEach { blank ->
            assertEquals(DomainResult.Failure(DomainError.NotFound), getObjectDetail(blank), "for '$blank'")
        }

        assertTrue(repository.detailCalls.isEmpty())
    }
}
