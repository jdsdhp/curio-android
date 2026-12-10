package com.jdsdhp.curio.core.data.remote

import com.jdsdhp.curio.core.data.remote.dto.ObjectResponseDto
import com.jdsdhp.curio.core.data.remote.dto.SearchResponseDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.appendPathSegments

/**
 * Raw access to the collections API. Implementations return parsed bodies and throw on any
 * failure; translating those failures into domain errors is the repository's job ([apiCall]).
 */
internal interface CatalogRemoteDataSource {
    /** Page [page] (from 1) of the objects matching [text]. */
    suspend fun search(text: String, page: Int): SearchResponseDto

    /** The object with [systemNumber], which the caller has already validated ([SystemNumber]). */
    suspend fun getObject(systemNumber: String): ObjectResponseDto
}

/**
 * [CatalogRemoteDataSource] over Ktor. User input never becomes part of a URL string: the query
 * goes through Ktor's parameter encoding and the id is appended as a single encoded path segment.
 */
internal class KtorCatalogRemoteDataSource(private val client: HttpClient) : CatalogRemoteDataSource {
    override suspend fun search(text: String, page: Int): SearchResponseDto = client.get {
        url {
            appendPathSegments("objects", "search")
            parameter("q", text)
            parameter("page_size", PAGE_SIZE)
            parameter("page", page)
            // The app is about looking at objects: results without a picture are left out.
            parameter("images_exist", 1)
        }
    }.body()

    override suspend fun getObject(systemNumber: String): ObjectResponseDto = client.get {
        url {
            appendPathSegments(listOf("object", systemNumber), encodeSlash = true)
        }
    }.body()

    private companion object {
        const val PAGE_SIZE = 20
    }
}

/** Shape of a museum object id, checked before it is ever sent to the server. */
internal object SystemNumber {
    // Object system numbers are "O" followed by digits (for example "O94917", "O1244816").
    private val PATTERN = Regex("O\\d{1,12}")

    fun isValid(id: String): Boolean = PATTERN.matches(id)
}
