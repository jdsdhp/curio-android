package com.jdsdhp.curio.core.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Body of `GET /object/{systemNumber}`. [record] is required: a body without it cannot describe
 * an object and is reported as an unknown error. Everything inside has defaults.
 */
@Serializable
internal data class ObjectResponseDto(val record: ObjectRecordDto, val meta: ObjectMetaDto = ObjectMetaDto())

@Serializable
internal data class ObjectRecordDto(
    val objectType: String = "",
    val titles: List<TitleDto> = emptyList(),
    val summaryDescription: String = "",
    val briefDescription: String = "",
    val physicalDescription: String = "",
    val materialsAndTechniques: String = "",
    val artistMakerPerson: List<MakerDto> = emptyList(),
    val artistMakerOrganisations: List<MakerDto> = emptyList(),
    val artistMakerPeople: List<MakerDto> = emptyList(),
    val productionDates: List<ProductionDateDto> = emptyList(),
    val placesOfOrigin: List<PlaceDto> = emptyList(),
    val dimensions: List<DimensionDto> = emptyList(),
    val categories: List<TextDto> = emptyList(),
    val creditLine: String = "",
)

/** The API wraps most vocabulary terms as `{ "text": ..., "id": ... }`; only the text is used. */
@Serializable
internal data class TextDto(val text: String = "")

@Serializable
internal data class TitleDto(val title: String = "")

@Serializable
internal data class MakerDto(val name: TextDto = TextDto(), val association: TextDto = TextDto())

@Serializable
internal data class ProductionDateDto(val date: TextDto = TextDto())

@Serializable
internal data class PlaceDto(val place: TextDto = TextDto())

@Serializable
internal data class DimensionDto(val dimension: String = "", val value: String = "", val unit: String = "")

@Serializable
internal data class ObjectMetaDto(val images: ObjectImagesDto = ObjectImagesDto())

@Serializable
internal data class ObjectImagesDto(
    /** IIIF Image API base URL of the primary image (ends with "/"); empty when there is none. */
    @SerialName("_iiif_image") val iiifImage: String = "",
)
