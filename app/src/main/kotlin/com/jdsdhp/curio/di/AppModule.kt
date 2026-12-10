package com.jdsdhp.curio.di

import com.jdsdhp.curio.core.data.di.dataModule
import com.jdsdhp.curio.feature.catalog.di.catalogFeatureModule
import org.koin.dsl.module

/**
 * Root of the dependency graph: every module the app needs, started by [com.jdsdhp.curio.CurioApplication].
 * The app module is the composition root, so it also provides the domain use cases, which are
 * plain classes with no dependency on Koin.
 */
val appModule = module {
    includes(dataModule, catalogFeatureModule)
}
