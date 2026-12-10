package com.jdsdhp.curio.feature.catalog.di

import androidx.lifecycle.SavedStateHandle
import com.jdsdhp.curio.core.domain.repository.CatalogRepository
import com.jdsdhp.curio.feature.catalog.detail.DetailViewModel
import kotlin.test.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify

/**
 * Checks that every definition of [catalogFeatureModule] can be built from what the app provides:
 * the repository comes from the data module, [SavedStateHandle] from the ViewModel machinery and
 * the object id of [DetailViewModel] is passed as a parameter.
 */
@OptIn(KoinExperimentalAPI::class)
class CatalogFeatureModuleTest {
    @Test
    fun `module graph is complete given the repository`() {
        catalogFeatureModule.verify(
            extraTypes = listOf(CatalogRepository::class, SavedStateHandle::class),
            injections = injectedParameters(definition<DetailViewModel>(String::class)),
        )
    }
}
