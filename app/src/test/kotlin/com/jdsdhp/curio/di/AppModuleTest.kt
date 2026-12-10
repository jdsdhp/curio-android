package com.jdsdhp.curio.di

import androidx.lifecycle.SavedStateHandle
import com.jdsdhp.curio.feature.catalog.detail.DetailViewModel
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import kotlin.test.Test
import kotlin.test.assertFailsWith
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.MissingKoinDefinitionException
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify

/**
 * Koin builds the graph at runtime, so a missing definition would only show up as a crash when
 * the app starts. `verify()` checks it statically instead: every constructor parameter of every
 * definition in [appModule] and its included modules must have a definition of its own.
 * It replaces the deprecated `checkModules()`; Koin still flags it as experimental.
 *
 * `HttpClient` is created by a factory function from its engine and configuration rather than
 * by constructor injection, so those two constructor types are declared as provided externally.
 * [SavedStateHandle] is supplied by the ViewModel machinery, and the object id of
 * [DetailViewModel] is a parameter passed by the detail screen.
 */
@OptIn(KoinExperimentalAPI::class)
class AppModuleTest {
    @Test
    fun `app module graph is complete`() {
        appModule.verify(
            extraTypes = listOf(HttpClientEngine::class, HttpClientConfig::class, SavedStateHandle::class),
            injections = injectedParameters(definition<DetailViewModel>(String::class)),
        )
    }

    @Test
    fun `verification fails when a dependency has no definition`() {
        val incomplete = module {
            factory { Consumer(get()) }
        }

        assertFailsWith<MissingKoinDefinitionException> { incomplete.verify() }
    }

    private class Dependency

    private class Consumer(@Suppress("unused") val dependency: Dependency)
}
