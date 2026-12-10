package com.jdsdhp.curio.core.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DomainResultTest {
    @Test
    fun `map transforms the value of a success`() {
        val result: DomainResult<Int> = DomainResult.Success(2)

        assertEquals(DomainResult.Success("4"), result.map { (it * 2).toString() })
    }

    @Test
    fun `map keeps a failure untouched without running the transform`() {
        val result: DomainResult<Int> = DomainResult.Failure(DomainError.Network)

        val mapped = result.map<Int, String> { error("transform must not run on a failure") }

        assertEquals(DomainResult.Failure(DomainError.Network), mapped)
    }

    @Test
    fun `fold calls onSuccess with the value of a success`() {
        val result: DomainResult<Int> = DomainResult.Success(7)

        val folded = result.fold(onSuccess = { "value $it" }, onFailure = { "error $it" })

        assertEquals("value 7", folded)
    }

    @Test
    fun `fold calls onFailure with the error of a failure`() {
        val result: DomainResult<Int> = DomainResult.Failure(DomainError.Server(code = 503))

        val folded = result.fold(onSuccess = { -1 }, onFailure = { (it as DomainError.Server).code })

        assertEquals(503, folded)
    }
}
