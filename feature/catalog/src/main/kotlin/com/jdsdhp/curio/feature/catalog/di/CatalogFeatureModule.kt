package com.jdsdhp.curio.feature.catalog.di

import com.jdsdhp.curio.core.domain.usecase.GetObjectDetailUseCase
import com.jdsdhp.curio.feature.catalog.detail.DetailViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Catalog feature definitions: the use cases it runs and the ViewModels of its screens. The
 * [com.jdsdhp.curio.core.domain.repository.CatalogRepository] the use cases need is provided by
 * the data layer, wired together in the app module.
 *
 * [DetailViewModel] takes the object id as a parameter: `koinViewModel { parametersOf(id) }`.
 */
val catalogFeatureModule = module {
    factoryOf(::GetObjectDetailUseCase)
    viewModel { (objectId: String) -> DetailViewModel(objectId, get()) }
}
