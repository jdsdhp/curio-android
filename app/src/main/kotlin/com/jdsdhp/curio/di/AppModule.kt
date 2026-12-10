package com.jdsdhp.curio.di

import com.jdsdhp.curio.core.data.di.dataModule
import com.jdsdhp.curio.feature.catalog.di.catalogFeatureModule
import com.jdsdhp.curio.image.imageModule
import org.koin.dsl.module

/**
 * Root of the dependency graph: every module the app needs, started by [com.jdsdhp.curio.CurioApplication].
 * The app module is the composition root: it joins the data layer, which provides the
 * repository, with the catalog feature, which provides the use cases it runs and its ViewModels,
 * and provides the image loader the design system's images go through.
 */
val appModule = module {
    includes(dataModule, catalogFeatureModule, imageModule)
}
