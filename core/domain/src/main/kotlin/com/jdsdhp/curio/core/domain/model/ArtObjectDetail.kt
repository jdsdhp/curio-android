package com.jdsdhp.curio.core.domain.model

/**
 * Everything the detail screen shows about one object.
 *
 * Optional text fields are `null` and absent collections are empty lists when the collection has
 * no meaningful value; the data layer never passes on empty strings or placeholders.
 */
data class ArtObjectDetail(
    /** The collection's system number (for example "O94917"). */
    val id: String,
    /** The object's primary title; many objects have none. */
    val title: String?,
    /** What kind of object it is (for example "Robe" or "Teapot"). */
    val objectType: String?,
    /** People or organisations involved in making the object, primary maker first. */
    val makers: List<Maker>,
    /** Free-text production date as recorded by the museum (for example "1880-1890"). */
    val productionDate: String?,
    /** Where the object was made. */
    val placeOfOrigin: String?,
    /** Materials and techniques used, as free text. */
    val materialsAndTechniques: String?,
    /** Measured dimensions, in the order the museum lists them. */
    val dimensions: List<Dimension>,
    /** The most informative description available for the object. */
    val description: String?,
    /** Subject categories the museum files the object under. */
    val categories: List<String>,
    /** How the object entered the collection (for example "Given by ..."). */
    val creditLine: String?,
    /** A ready-to-load URL of a large image, or `null` when the object has no image. */
    val imageUrl: String?,
    /** The object's page on the museum's collections website. */
    val collectionPageUrl: String,
)

/** A person or organisation that made an object, with their [role] when the museum records one. */
data class Maker(
    /** Display name of the maker. */
    val name: String,
    /** How the maker was involved (for example "designer" or "manufacturer"). */
    val role: String?,
)

/** One measurement of an object, such as height 30 cm. */
data class Dimension(
    /** What was measured (for example "Height"). */
    val label: String,
    /** The measured amount, kept as recorded (for example "30.5"). */
    val value: String,
    /** Unit of [value] (for example "cm"), or `null` when none is recorded. */
    val unit: String?,
)
