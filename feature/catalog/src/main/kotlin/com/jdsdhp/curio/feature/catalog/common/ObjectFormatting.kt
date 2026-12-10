package com.jdsdhp.curio.feature.catalog.common

import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.Dimension
import com.jdsdhp.curio.core.domain.model.Maker
import java.net.URI

/**
 * The name to show for an object. Many museum objects have no title, so the object type
 * ("Teapot") stands in for it, and [untitled] covers objects with neither.
 */
internal fun displayTitle(title: String?, objectType: String?, untitled: String): String =
    title?.takeIf { it.isNotBlank() } ?: objectType?.takeIf { it.isNotBlank() } ?: untitled

/**
 * Who made the object and where, as one line ("Wedgwood · Staffordshire"), or null when neither is
 * known. A middle dot rather than a comma, because maker names and places often contain commas
 * themselves ("Morris & Co., London, England").
 */
internal fun ArtObjectSummary.makerAndPlaceLine(): String? =
    listOfNotNull(maker?.name, place).filter { it.isNotBlank() }.joinToString(separator = " · ").ifEmpty { null }

/**
 * The people and organisations that made an object, one per line, each with their role in
 * parentheses when the museum records one ("Wedgwood (manufacturer)"). A role of "maker" only
 * repeats the row's label and is left out. Null when there are none.
 */
internal fun makersLines(makers: List<Maker>): String? = makers
    .filter { it.name.isNotBlank() }
    .joinToString(separator = "\n") { maker ->
        val role = maker.role?.takeIf { it.isNotBlank() && !it.equals(GENERIC_ROLE, ignoreCase = true) }
        if (role == null) maker.name else "${maker.name} ($role)"
    }.ifEmpty { null }

/** Measurements one per line, as the museum lists them ("Height: 30.5 cm"). Null when there are none. */
internal fun dimensionsLines(dimensions: List<Dimension>): String? = dimensions
    .filter { it.value.isNotBlank() }
    .joinToString(separator = "\n") { dimension ->
        val amount = listOfNotNull(dimension.value, dimension.unit?.takeIf { it.isNotBlank() }).joinToString(" ")
        if (dimension.label.isBlank()) amount else "${dimension.label}: $amount"
    }.ifEmpty { null }

/** Subject categories as one comma-separated line, or null when there are none. */
internal fun categoriesLine(categories: List<String>): String? =
    categories.filter { it.isNotBlank() }.joinToString(separator = ", ").ifEmpty { null }

/**
 * The line under the title on the detail screen: the object type, unless the type already
 * stands in for a missing title or only repeats it (a teapot titled "Teapot").
 */
internal fun ArtObjectDetail.headerSubtitle(): String? {
    val title = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return objectType?.takeIf { it.isNotBlank() && !it.trim().equals(title, ignoreCase = true) }
}

/**
 * Whether [url] may be handed to the system to open: only absolute `https` links with a host. The
 * data layer builds the museum link from a fixed host today; this check keeps any repository's
 * value from opening another app or a cleartext page.
 */
internal fun isOpenableLink(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrEmpty()
}

/** The museum's role for a maker with no more specific one; the detail row is already labelled "Maker". */
private const val GENERIC_ROLE = "maker"
