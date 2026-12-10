package com.jdsdhp.curio.core.data.mapper

import com.jdsdhp.curio.core.data.remote.dto.MakerDto
import com.jdsdhp.curio.core.data.remote.dto.ObjectResponseDto
import com.jdsdhp.curio.core.data.remote.dto.SearchRecordDto
import com.jdsdhp.curio.core.data.remote.dto.SearchResponseDto
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.Dimension
import com.jdsdhp.curio.core.domain.model.Maker
import com.jdsdhp.curio.core.domain.model.SearchPage
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.appendPathSegments

/**
 * Maps the response to page number [page], the page that was requested (the API echoes it, but
 * the request is the trusted value). There is a next page while [page] is before the last page
 * the API reports it can serve.
 */
internal fun SearchResponseDto.toSearchPage(page: Int): SearchPage = SearchPage(
    items = toSummaries(),
    totalCount = info.recordCount.coerceAtLeast(0),
    nextPage = if (page < info.pages) page + 1 else null,
)

/**
 * Search hits in the API's order. Records without a system number cannot be opened and are
 * dropped, as are repeated ids.
 */
internal fun SearchResponseDto.toSummaries(): List<ArtObjectSummary> = records
    .mapNotNull { it.toSummary() }
    .distinctBy { it.id }

private fun SearchRecordDto.toSummary(): ArtObjectSummary? {
    val id = systemNumber.trim().ifEmpty { return null }
    return ArtObjectSummary(
        id = id,
        title = primaryTitle.toDisplayText(),
        objectType = objectType.toDisplayText(),
        maker = makerOrNull(primaryMaker.name, primaryMaker.association),
        date = primaryDate.toDisplayText(),
        place = primaryPlace.toDisplayText(),
        thumbnailUrl = iiifImageUrl(images.iiifImageBaseUrl, IiifSize.Thumbnail),
    )
}

/**
 * Maps an object response for the object the caller asked for.
 *
 * [id] is the validated id that was requested, not a value read back from the body, so the
 * collection page URL is always built from trusted input.
 *
 * Field choices:
 * - **title**: the first non-blank entry of `titles`; `null` when the museum records none
 *   (the UI decides on a fallback such as the object type).
 * - **description**: the first non-blank of `summaryDescription` (curated narrative),
 *   `briefDescription` (one-line catalogue entry) and `physicalDescription`.
 * - **makers**: people, then organisations, then groups, without "Unknown" or repeated entries.
 * - **productionDate** / **placeOfOrigin**: the first recorded value (the primary one).
 */
internal fun ObjectResponseDto.toDetail(id: String): ArtObjectDetail = ArtObjectDetail(
    id = id,
    title = record.titles.firstNotNullOfOrNull { it.title.toDisplayText() },
    objectType = record.objectType.toDisplayText(),
    makers = (record.artistMakerPerson + record.artistMakerOrganisations + record.artistMakerPeople)
        .mapNotNull { it.toMaker() }
        .distinct(),
    productionDate = record.productionDates.firstNotNullOfOrNull { it.date.text.toDisplayText() },
    placeOfOrigin = record.placesOfOrigin.firstNotNullOfOrNull { it.place.text.toDisplayText() },
    materialsAndTechniques = record.materialsAndTechniques.toDisplayText(),
    dimensions = record.dimensions.mapNotNull { dto ->
        val label = dto.dimension.toDisplayText() ?: return@mapNotNull null
        val value = dto.value.toDisplayText() ?: return@mapNotNull null
        Dimension(label = label, value = value, unit = dto.unit.toDisplayText())
    }.distinct(),
    description = listOf(record.summaryDescription, record.briefDescription, record.physicalDescription)
        .firstNotNullOfOrNull { it.toDisplayText() },
    categories = record.categories.mapNotNull { it.text.toDisplayText() }.distinct(),
    creditLine = record.creditLine.toDisplayText(),
    imageUrl = iiifImageUrl(meta.images.iiifImage, IiifSize.Large),
    collectionPageUrl = collectionPageUrl(id),
)

/** The object's public page, for example `https://collections.vam.ac.uk/item/O94917/`. */
internal fun collectionPageUrl(id: String): String = URLBuilder(
    protocol = URLProtocol.HTTPS,
    host = "collections.vam.ac.uk",
).appendPathSegments(listOf("item", id, ""), encodeSlash = true).buildString()

private fun MakerDto.toMaker(): Maker? = makerOrNull(name.text, association.text)

/** A maker, or `null` when the name is blank or the museum's "Unknown" placeholder. */
private fun makerOrNull(rawName: String, rawRole: String): Maker? {
    val name = rawName.toDisplayText() ?: return null
    if (name.equals(UNKNOWN_MAKER, ignoreCase = true)) return null
    return Maker(name = name, role = rawRole.toDisplayText())
}

private const val UNKNOWN_MAKER = "Unknown"
