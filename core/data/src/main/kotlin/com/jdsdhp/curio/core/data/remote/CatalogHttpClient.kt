package com.jdsdhp.curio.core.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Fixed facts about the Victoria and Albert Museum Collections API v2. */
internal object VamApi {
    /** HTTPS only; the trailing slash makes request paths resolve below `/v2/`. */
    const val BASE_URL = "https://api.vam.ac.uk/v2/"

    /** Generic client name: requests carry nothing that identifies the user or the device. */
    const val USER_AGENT = "Curio-Android"

    const val CONNECT_TIMEOUT_MILLIS = 10_000L
    const val SOCKET_TIMEOUT_MILLIS = 15_000L
    const val REQUEST_TIMEOUT_MILLIS = 20_000L
}

/**
 * JSON settings for API bodies: unknown keys are ignored (responses carry far more than the app
 * reads) and an explicit `null` for a field with a default falls back to that default.
 */
internal val CatalogJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/**
 * Builds the single [HttpClient] used for the catalog API.
 *
 * - Non-2xx responses throw ([expectSuccess]), so status handling lives in one place
 *   ([toDomainError]).
 * - Redirects are not followed: the API does not use them, and following one could leave HTTPS.
 *   CIO does not consult Android's cleartext policy, so HTTPS is guaranteed by construction here:
 *   every request is relative to the HTTPS [VamApi.BASE_URL].
 * - No logging plugin is installed, so neither URLs (which contain the search text) nor bodies
 *   are ever logged.
 *
 * @param engine CIO in production; tests pass a `MockEngine` to exercise this exact configuration.
 */
internal fun createCatalogHttpClient(engine: HttpClientEngine = CIO.create()): HttpClient = HttpClient(engine) {
    expectSuccess = true
    followRedirects = false

    install(ContentNegotiation) {
        json(CatalogJson)
    }
    install(HttpTimeout) {
        connectTimeoutMillis = VamApi.CONNECT_TIMEOUT_MILLIS
        socketTimeoutMillis = VamApi.SOCKET_TIMEOUT_MILLIS
        requestTimeoutMillis = VamApi.REQUEST_TIMEOUT_MILLIS
    }
    install(UserAgent) {
        agent = VamApi.USER_AGENT
    }
    defaultRequest {
        url(VamApi.BASE_URL)
    }
}
