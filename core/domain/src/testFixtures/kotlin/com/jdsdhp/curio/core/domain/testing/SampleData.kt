package com.jdsdhp.curio.core.domain.testing

import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.Dimension
import com.jdsdhp.curio.core.domain.model.Maker
import com.jdsdhp.curio.core.domain.model.SearchPage

/** Builds an [ArtObjectSummary] with every field filled; override only what a test cares about. */
fun sampleArtObjectSummary(
    id: String = "O94917",
    title: String? = "Dragon robe",
    objectType: String? = "Robe",
    maker: Maker? = Maker(name = "Unknown workshop", role = "maker"),
    date: String? = "1850-1875",
    place: String? = "China",
    thumbnailUrl: String? = "https://example.com/images/$id/thumbnail.jpg",
): ArtObjectSummary = ArtObjectSummary(
    id = id,
    title = title,
    objectType = objectType,
    maker = maker,
    date = date,
    place = place,
    thumbnailUrl = thumbnailUrl,
)

/** Builds an [ArtObjectDetail] with every field filled; override only what a test cares about. */
fun sampleArtObjectDetail(
    id: String = "O94917",
    title: String? = "Dragon robe",
    objectType: String? = "Robe",
    makers: List<Maker> = listOf(Maker(name = "Unknown workshop", role = "maker")),
    productionDate: String? = "1850-1875",
    placeOfOrigin: String? = "China",
    materialsAndTechniques: String? = "Silk, embroidered",
    dimensions: List<Dimension> = listOf(Dimension(label = "Length", value = "140", unit = "cm")),
    description: String? = "A court robe embroidered with dragons among clouds.",
    categories: List<String> = listOf("Textiles", "Clothing"),
    creditLine: String? = "Given by a private donor",
    imageUrl: String? = "https://example.com/images/$id/full.jpg",
    collectionPageUrl: String = "https://example.com/item/$id",
): ArtObjectDetail = ArtObjectDetail(
    id = id,
    title = title,
    objectType = objectType,
    makers = makers,
    productionDate = productionDate,
    placeOfOrigin = placeOfOrigin,
    materialsAndTechniques = materialsAndTechniques,
    dimensions = dimensions,
    description = description,
    categories = categories,
    creditLine = creditLine,
    imageUrl = imageUrl,
    collectionPageUrl = collectionPageUrl,
)

/** A single, last page holding [items]: by default the whole result of a search. */
fun singleSearchPage(items: List<ArtObjectSummary>, totalCount: Int = items.size): SearchPage =
    SearchPage(items = items, totalCount = totalCount, nextPage = null)
