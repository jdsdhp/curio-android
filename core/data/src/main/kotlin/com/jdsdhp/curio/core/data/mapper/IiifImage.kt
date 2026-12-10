package com.jdsdhp.curio.core.data.mapper

import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import java.net.URI

/**
 * Image sizes requested from the museum's IIIF Image API. The server scales the picture to fit
 * inside a [maxWidth] x [maxHeight] box, keeping its aspect ratio, so the app downloads only
 * what it shows.
 */
internal enum class IiifSize(val maxWidth: Int, val maxHeight: Int) {
    /** List rows. The API's own thumbnail is 100 px, too small for high-density screens. */
    Thumbnail(maxWidth = 400, maxHeight = 400),

    /** The detail screen. */
    Large(maxWidth = 1600, maxHeight = 1600),
}

/**
 * Builds `{base}full/!{w},{h}/0/default.jpg` from an IIIF image [baseUrl], or returns `null`
 * when there is no image or the base is not an absolute HTTPS URL (images are never fetched
 * over cleartext or from a malformed address).
 */
internal fun iiifImageUrl(baseUrl: String, size: IiifSize): String? {
    if (baseUrl.isBlank()) return null
    // java.net.URI is strict where Ktor's parser fills gaps (it reads "https://" as localhost).
    val uri = runCatching { URI(baseUrl.trim()) }.getOrNull() ?: return null
    if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrEmpty()) return null
    return URLBuilder(uri.toString())
        .appendPathSegments("full", "!${size.maxWidth},${size.maxHeight}", "0", "default.jpg")
        .buildString()
}
