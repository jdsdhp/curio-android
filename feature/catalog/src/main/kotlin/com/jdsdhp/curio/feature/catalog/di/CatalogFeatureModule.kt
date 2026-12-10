package com.jdsdhp.curio.feature.catalog.di

import com.jdsdhp.curio.core.domain.usecase.SearchObjectsUseCase
import com.jdsdhp.curio.feature.catalog.search.SearchViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Catalog feature definitions: the use cases it runs and the ViewModels of its screens. The
 * [com.jdsdhp.curio.core.domain.repository.CatalogRepository] the use cases need is provided by
 * the data layer, wired together in the app module.
 */
val catalogFeatureModule = module {
    factoryOf(::SearchObjectsUseCase)
    viewModelOf(::SearchViewModel)
}
