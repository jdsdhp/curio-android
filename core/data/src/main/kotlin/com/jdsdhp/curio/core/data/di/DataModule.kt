package com.jdsdhp.curio.core.data.di

import com.jdsdhp.curio.core.data.cache.ElapsedRealtimeTimeSource
import com.jdsdhp.curio.core.data.cache.InMemoryTtlCache
import com.jdsdhp.curio.core.data.remote.CatalogRemoteDataSource
import com.jdsdhp.curio.core.data.remote.KtorCatalogRemoteDataSource
import com.jdsdhp.curio.core.data.remote.createCatalogHttpClient
import com.jdsdhp.curio.core.data.repository.DefaultCatalogRepository
import com.jdsdhp.curio.core.domain.repository.CatalogRepository
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import org.koin.dsl.module
import org.koin.dsl.onClose

/**
 * Data layer definitions: the API client, the cache and the domain repository implementations.
 *
 * Only [CatalogRepository] is meant to be injected elsewhere; everything else is internal to this
 * module. All definitions are singletons, so the search cache lives as long as the app process.
 */
val dataModule = module {
    single<HttpClient> { createCatalogHttpClient() } onClose { it?.close() }
    single<CatalogRemoteDataSource> { KtorCatalogRemoteDataSource(client = get()) }
    single<CatalogRepository> {
        DefaultCatalogRepository(
            remote = get(),
            // Counts deep sleep too, so the TTL is real elapsed time.
            searchCache = InMemoryTtlCache(timeSource = ElapsedRealtimeTimeSource),
            ioDispatcher = Dispatchers.IO,
        )
    }
}
