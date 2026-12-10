package com.jdsdhp.curio.core.data.di

import com.jdsdhp.curio.core.data.repository.DefaultCatalogRepository
import com.jdsdhp.curio.core.domain.repository.CatalogRepository
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import kotlin.test.Test
import kotlin.test.assertIs
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.koinApplication
import org.koin.test.verify.verify

@OptIn(KoinExperimentalAPI::class)
class DataModuleTest {
    @Test
    fun `data module graph is complete`() {
        // HttpClient is built by a factory function, not by constructor injection.
        dataModule.verify(extraTypes = listOf(HttpClientEngine::class, HttpClientConfig::class))
    }

    @Test
    fun `catalog repository resolves to the cached implementation`() {
        val app = koinApplication { modules(dataModule) }
        try {
            assertIs<DefaultCatalogRepository>(app.koin.get<CatalogRepository>())
        } finally {
            app.close()
        }
    }
}
