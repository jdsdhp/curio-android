package com.jdsdhp.curio.core.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class DomainResultTest {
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
