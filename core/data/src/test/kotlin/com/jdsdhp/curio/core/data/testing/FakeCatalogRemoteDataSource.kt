package com.jdsdhp.curio.core.data.testing

import com.jdsdhp.curio.core.data.remote.CatalogRemoteDataSource
import com.jdsdhp.curio.core.data.remote.dto.ObjectResponseDto
import com.jdsdhp.curio.core.data.remote.dto.SearchRecordDto
import com.jdsdhp.curio.core.data.remote.dto.SearchResponseDto
import java.io.IOException

/**
 * Remote data source that records every call and answers with [onSearch] / [onGetObject], which
 * tests replace to return data, throw, or suspend.
 */
internal class FakeCatalogRemoteDataSource : CatalogRemoteDataSource {
    val searchCalls = mutableListOf<String>()
    val objectCalls = mutableListOf<String>()

    var onSearch: suspend (String) -> SearchResponseDto = { searchResponseOf("O1") }
    var onGetObject: suspend (String) -> ObjectResponseDto = { throw IOException("not configured") }

    override suspend fun search(text: String): SearchResponseDto {
        searchCalls += text
        return onSearch(text)
    }

    override suspend fun getObject(systemNumber: String): ObjectResponseDto {
        objectCalls += systemNumber
        return onGetObject(systemNumber)
    }
}

/** A search response with one minimal record per id. */
internal fun searchResponseOf(vararg ids: String) = SearchResponseDto(
    records = ids.map { SearchRecordDto(systemNumber = it, primaryTitle = "Title $it") },
)
