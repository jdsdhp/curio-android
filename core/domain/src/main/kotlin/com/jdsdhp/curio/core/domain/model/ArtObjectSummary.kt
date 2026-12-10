package com.jdsdhp.curio.core.domain.model

/**
 * An object as listed in search results: just enough to render a list row.
 *
 * Optional fields are `null` when the collection has no meaningful value for them; the data layer
 * never passes on empty strings or placeholders such as "Unknown".
 */
data class ArtObjectSummary(
    /** The collection's system number (for example "O94917"), used to fetch [ArtObjectDetail]. */
    val id: String,
    /** The object's primary title; many objects have none. */
    val title: String?,
    /** What kind of object it is (for example "Robe" or "Teapot"). */
    val objectType: String?,
    /** The primary maker, if known. */
    val maker: Maker?,
    /** Free-text production date as recorded by the museum (for example "ca. 1850"). */
    val date: String?,
    /** Where the object was made. */
    val place: String?,
    /** A ready-to-load URL of a small image, or `null` when the object has no image. */
    val thumbnailUrl: String?,
)
