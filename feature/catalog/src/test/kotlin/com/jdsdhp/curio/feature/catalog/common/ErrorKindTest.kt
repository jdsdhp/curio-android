package com.jdsdhp.curio.feature.catalog.common

import com.jdsdhp.curio.core.domain.model.DomainError
import kotlin.test.Test
import kotlin.test.assertEquals

class ErrorKindTest {
    @Test
    fun `network failures suggest checking the connection`() {
        assertEquals(ErrorKind.Offline, DomainError.Network.toErrorKind())
    }

    @Test
    fun `server errors say the service is unavailable`() {
        assertEquals(ErrorKind.ServiceUnavailable, DomainError.Server(503).toErrorKind())
    }

    @Test
    fun `anything else is unexpected`() {
        assertEquals(ErrorKind.Unexpected, DomainError.Unknown.toErrorKind())
        assertEquals(ErrorKind.Unexpected, DomainError.NotFound.toErrorKind())
    }
}
