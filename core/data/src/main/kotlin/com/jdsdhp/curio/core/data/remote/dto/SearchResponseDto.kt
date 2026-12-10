package com.jdsdhp.curio.core.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Body of `GET /objects/search`. Only the fields the app shows are declared; the rest of the
 * response (including the large `clusters` block) is skipped by the lenient JSON configuration.
 *
 * [records] has no default on purpose: a body without it is not a search response, and failing to
 * parse it is reported as an unknown error instead of being mistaken for "no results".
 */
@Serializable
internal data class SearchResponseDto(val records: List<SearchRecordDto>)

/** One search hit. Every field has a default, so a missing key never fails the whole page. */
@Serializable
internal data class SearchRecordDto(
    val systemNumber: String = "",
    val objectType: String = "",
    @SerialName("_primaryTitle") val primaryTitle: String = "",
    @SerialName("_primaryMaker") val primaryMaker: PrimaryMakerDto = PrimaryMakerDto(),
    @SerialName("_primaryDate") val primaryDate: String = "",
    @SerialName("_primaryPlace") val primaryPlace: String = "",
    @SerialName("_images") val images: SearchImagesDto = SearchImagesDto(),
)

@Serializable
internal data class PrimaryMakerDto(val name: String = "", val association: String = "")

@Serializable
internal data class SearchImagesDto(
    /** IIIF Image API base URL of the primary image (ends with "/"); empty when there is none. */
    @SerialName("_iiif_image_base_url") val iiifImageBaseUrl: String = "",
)
