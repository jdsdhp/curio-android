package com.jdsdhp.curio.image

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.runTest

class ImageHttpClientTest {
    private var timeouts: HttpTimeoutConfig? = null
    private var userAgent: String? = null

    private val client = HttpClient(
        MockEngine { request ->
            timeouts = request.getCapabilityOrNull(HttpTimeoutCapability)
            userAgent = request.headers[HttpHeaders.UserAgent]
            respondOk()
        },
    ) { configureImageClient() }

    @Test
    fun `every timeout is bounded, including the whole request`() = runTest {
        client.get("https://framemark.vam.ac.uk/a.jpg")

        // Without a request timeout, a server that trickles bytes keeps a request open forever.
        val config = assertNotNull(timeouts)
        assertNotNull(config.connectTimeoutMillis)
        assertNotNull(config.socketTimeoutMillis)
        assertNotNull(config.requestTimeoutMillis)
    }

    @Test
    fun `the user agent names the app generically`() = runTest {
        client.get("https://framemark.vam.ac.uk/a.jpg")

        assertEquals("Curio-Android", userAgent)
    }
}
