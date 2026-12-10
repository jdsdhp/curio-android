package com.jdsdhp.curio.core.data.testing

import com.jdsdhp.curio.core.data.remote.CatalogJson
import com.jdsdhp.curio.core.data.remote.dto.ObjectResponseDto
import com.jdsdhp.curio.core.data.remote.dto.SearchResponseDto

/** Trimmed real API responses saved under `src/test/resources/fixtures`. */
internal object Fixtures {
    /** Search for "dragon": includes an empty title, an "Unknown" maker and an empty place. */
    const val SEARCH_DRAGON = "search_dragon.json"

    /** A search with no match: zero records, not an error. */
    const val SEARCH_NO_RESULTS = "search_no_results.json"

    /** A relief with a title, a named maker and `<i>` markup in its summary description. */
    const val OBJECT_O16236 = "object_O16236.json"

    /** A robe with no title, an "Unknown" maker, Windows line breaks and a credit line. */
    const val OBJECT_O14542 = "object_O14542.json"

    fun read(name: String): String = checkNotNull(javaClass.classLoader?.getResource("fixtures/$name")) {
        "Missing fixture $name"
    }.readText()

    fun search(name: String): SearchResponseDto = CatalogJson.decodeFromString(read(name))

    fun objectResponse(name: String): ObjectResponseDto = CatalogJson.decodeFromString(read(name))
}
