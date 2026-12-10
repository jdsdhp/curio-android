package com.jdsdhp.curio.core.data.testing

import com.jdsdhp.curio.core.data.remote.CatalogRemoteDataSource
import com.jdsdhp.curio.core.data.remote.dto.ObjectResponseDto
import com.jdsdhp.curio.core.data.remote.dto.SearchInfoDto
import com.jdsdhp.curio.core.data.remote.dto.SearchRecordDto
import com.jdsdhp.curio.core.data.remote.dto.SearchResponseDto
import java.io.IOException

/**
 * Remote data source that records every call and answers with [onSearch] / [onGetObject], which
 * tests replace to return data, throw, or suspend.
 */
internal class FakeCatalogRemoteDataSource : CatalogRemoteDataSource {
    /** Query text of every search, in call order. */
    val searchCalls = mutableListOf<String>()

    /** Query text and page of every search, in call order. */
    val searchPageCalls = mutableListOf<Pair<String, Int>>()
    val objectCalls = mutableListOf<String>()

    var onSearch: suspend (text: String, page: Int) -> SearchResponseDto = { _, _ -> searchResponseOf("O1") }
    var onGetObject: suspend (String) -> ObjectResponseDto = { throw IOException("not configured") }

    override suspend fun search(text: String, page: Int): SearchResponseDto {
        searchCalls += text
        searchPageCalls += text to page
        return onSearch(text, page)
    }

    override suspend fun getObject(systemNumber: String): ObjectResponseDto {
        objectCalls += systemNumber
        return onGetObject(systemNumber)
    }
}

/** A search response with one minimal record per id, reporting [pages] pages in all. */
internal fun searchResponseOf(vararg ids: String, pages: Int = 1) = SearchResponseDto(
    info = SearchInfoDto(recordCount = ids.size * pages, pages = pages),
    records = ids.map { SearchRecordDto(systemNumber = it, primaryTitle = "Title $it") },
)
