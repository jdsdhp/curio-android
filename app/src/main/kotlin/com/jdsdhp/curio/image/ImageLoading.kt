package com.jdsdhp.curio.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.intercept.Interceptor
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.serviceLoaderEnabled
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import java.net.URI

/**
 * The app's single Coil [ImageLoader], which the design system's `RemoteImage` uses.
 *
 * Images are fetched through Ktor with the CIO engine, the same HTTP stack as the collection API,
 * but with a client of their own: the API client is internal to the data layer and set up for
 * JSON calls relative to the API's base URL. Coil's automatic discovery of fetchers is turned off
 * so this is the only network fetcher, and [HttpsOnlyInterceptor] refuses anything but HTTPS
 * before a request is made (CIO does not consult Android's cleartext policy).
 */
internal fun createImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
    .serviceLoaderEnabled(false)
    .components {
        add(HttpsOnlyInterceptor)
        // Coil wraps this function in `lazy` when the factory is built: one client, created on
        // the first image request and shared by all of them.
        add(KtorNetworkFetcherFactory(httpClient = { createImageHttpClient() }))
    }
    .build()

/**
 * HTTP client for images. Ktor follows redirects but never from HTTPS to HTTP, and the user agent
 * names the app generically, as the API client does.
 */
internal fun createImageHttpClient(): HttpClient = HttpClient(CIO) { configureImageClient() }

/** Plugins of the image client, apart from its engine. */
internal fun HttpClientConfig<*>.configureImageClient() {
    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
        socketTimeoutMillis = SOCKET_TIMEOUT_MILLIS
        // Bounds the whole download too: a server that trickles bytes never trips the socket timeout.
        requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
    }
    install(UserAgent) {
        agent = USER_AGENT
    }
}

/** Lets a request through only when its data is an `https` URL; anything else fails without a request. */
internal object HttpsOnlyInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        return if (isHttpsUrl(request.data.toString())) {
            chain.proceed()
        } else {
            ErrorResult(
                image = null,
                request = request,
                throwable = IllegalArgumentException("Only HTTPS images are loaded"),
            )
        }
    }
}

/** Whether [url] is an absolute `https` URL with a host. */
internal fun isHttpsUrl(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrEmpty()
}

private const val CONNECT_TIMEOUT_MILLIS = 10_000L
private const val SOCKET_TIMEOUT_MILLIS = 20_000L

// Longer than the API's: a 1600-pixel image is far larger than a JSON response.
private const val REQUEST_TIMEOUT_MILLIS = 30_000L
private const val USER_AGENT = "Curio-Android"
