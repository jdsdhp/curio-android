package com.jdsdhp.curio.feature.catalog.common

import com.jdsdhp.curio.core.domain.model.ArtObjectSummary

/**
 * The name to show for an object. Many museum objects have no title, so the object type
 * ("Teapot") stands in for it, and [untitled] covers objects with neither.
 */
internal fun displayTitle(title: String?, objectType: String?, untitled: String): String =
    title?.takeIf { it.isNotBlank() } ?: objectType?.takeIf { it.isNotBlank() } ?: untitled

/** Who made the object and where, as one line ("Wedgwood, Staffordshire"), or null when neither is known. */
internal fun ArtObjectSummary.makerAndPlaceLine(): String? =
    listOfNotNull(maker?.name, place).filter { it.isNotBlank() }.joinToString(separator = ", ").ifEmpty { null }
