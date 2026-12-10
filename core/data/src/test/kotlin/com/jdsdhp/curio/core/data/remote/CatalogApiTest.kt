package com.jdsdhp.curio.core.data.remote

import com.jdsdhp.curio.core.data.cache.InMemoryTtlCache
import com.jdsdhp.curio.core.data.repository.DefaultCatalogRepository
import com.jdsdhp.curio.core.data.testing.Fixtures
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchQuery
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import io.ktor.http.headersOf
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/**
 * The repository over the real Ktor client configuration ([createCatalogHttpClient]) with a
 * `MockEngine` in place of the network: request building, parsing and error mapping end to end.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogApiTest {
    private val requests = mutableListOf<HttpRequestData>()

    private fun TestScope.repositoryAnswering(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): DefaultCatalogRepository {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val engine = MockEngine(
            MockEngineConfig().apply {
                this.dispatcher = dispatcher
                addHandler { request ->
                    requests += request
                    handler(request)
                }
            },
        )
        return DefaultCatalogRepository(
            remote = KtorCatalogRemoteDataSource(createCatalogHttpClient(engine)),
            searchCache = InMemoryTtlCache(),
            ioDispatcher = dispatcher,
        )
    }

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun `search sends a well-formed https request`() = runTest {
        val repository = repositoryAnswering { json(Fixtures.read(Fixtures.SEARCH_NO_RESULTS)) }

        repository.search(query("Dragon Robe"))

        val url = requests.single().url
        assertEquals(URLProtocol.HTTPS, url.protocol)
        assertEquals("api.vam.ac.uk", url.host)
        assertEquals("/v2/objects/search", url.encodedPath)
        assertEquals(setOf("q", "page_size", "page", "images_exist"), url.parameters.names())
        assertEquals("Dragon Robe", url.parameters["q"])
        assertEquals("20", url.parameters["page_size"])
        assertEquals("1", url.parameters["page"])
        assertEquals("1", url.parameters["images_exist"])
        assertEquals("Curio-Android", requests.single().headers[HttpHeaders.UserAgent])
    }

    @Test
    fun `query text with special characters is encoded, not injected`() = runTest {
        val repository = repositoryAnswering { json(Fixtures.read(Fixtures.SEARCH_NO_RESULTS)) }
        val raw = "tea & coffee?page=99#x/../object/O1 %20"

        repository.search(query(raw))

        val url = requests.single().url
        assertEquals("/v2/objects/search", url.encodedPath)
        assertEquals(listOf(raw), url.parameters.getAll("q"))
        assertEquals("1", url.parameters["page"])
        assertNull(url.fragment.ifEmpty { null })
    }

    @Test
    fun `real search response is parsed into summaries`() = runTest {
        val repository = repositoryAnswering { json(Fixtures.read(Fixtures.SEARCH_DRAGON)) }

        val summaries = assertIs<DomainResult.Success<List<ArtObjectSummary>>>(repository.search(query("dragon"))).value

        assertEquals(listOf("O895659", "O14542", "O16236", "O92595"), summaries.map { it.id })
        assertNull(summaries[1].maker)
    }

    @Test
    fun `search with no match is an empty success`() = runTest {
        val repository = repositoryAnswering { json(Fixtures.read(Fixtures.SEARCH_NO_RESULTS)) }

        assertEquals(DomainResult.Success(emptyList()), repository.search(query("zzqqxx")))
    }

    @Test
    fun `detail is requested by id and parsed`() = runTest {
        val repository = repositoryAnswering { json(Fixtures.read(Fixtures.OBJECT_O14542)) }

        val detail = assertIs<DomainResult.Success<ArtObjectDetail>>(repository.getObjectDetail("O14542")).value

        assertEquals("/v2/object/O14542", requests.single().url.encodedPath)
        assertEquals("Dragon robe", detail.objectType)
        assertEquals("https://collections.vam.ac.uk/item/O14542/", detail.collectionPageUrl)
    }

    @Test
    fun `unknown object is not found`() = runTest {
        val repository = repositoryAnswering { json("""{"detail":"Object not found"}""", HttpStatusCode.NotFound) }

        assertEquals(DomainResult.Failure(DomainError.NotFound), repository.getObjectDetail("O1"))
    }

    @Test
    fun `server errors keep their status code`() = runTest {
        val repository = repositoryAnswering { json("{}", HttpStatusCode.InternalServerError) }

        assertEquals(DomainResult.Failure(DomainError.Server(500)), repository.search(query("dragon")))
    }

    @Test
    fun `redirects are not followed`() = runTest {
        val repository = repositoryAnswering {
            respond("", HttpStatusCode.Found, headersOf(HttpHeaders.Location, "http://example.com/"))
        }

        assertEquals(DomainResult.Failure(DomainError.Server(302)), repository.search(query("dragon")))
        assertEquals(1, requests.size)
    }

    @Test
    fun `io failure is a network error`() = runTest {
        val repository = repositoryAnswering { throw IOException("connection reset") }

        assertEquals(DomainResult.Failure(DomainError.Network), repository.search(query("dragon")))
    }

    @Test
    fun `malformed or unexpected bodies are unknown errors`() = runTest {
        val bodies = ArrayDeque(listOf("{not json", "{}", """{"records": "nope"}"""))
        val repository = repositoryAnswering { json(bodies.removeFirst()) }

        repeat(3) { i ->
            assertEquals(DomainResult.Failure(DomainError.Unknown), repository.search(query("q$i")), "body $i")
        }
    }

    @Test
    fun `non json content is an unknown error`() = runTest {
        val repository = repositoryAnswering {
            respond("<html></html>", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "text/html"))
        }

        assertEquals(DomainResult.Failure(DomainError.Unknown), repository.search(query("dragon")))
    }

    @Test
    fun `cancelling the caller cancels the request and surfaces as cancellation`() = runTest {
        val requestCancelled = CompletableDeferred<Unit>()
        val repository = repositoryAnswering {
            try {
                awaitCancellation()
            } finally {
                requestCancelled.complete(Unit)
            }
        }
        var result: DomainResult<List<ArtObjectSummary>>? = null
        val job = launch { result = repository.search(query("dragon")) }
        runCurrent()

        job.cancel()
        job.join()
        runCurrent()

        assertTrue(job.isCancelled)
        assertTrue(requestCancelled.isCompleted)
        assertNull(result)
    }

    private fun query(raw: String) = checkNotNull(SearchQuery.from(raw))
}
