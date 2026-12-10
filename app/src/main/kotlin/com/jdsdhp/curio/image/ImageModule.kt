package com.jdsdhp.curio.image

import coil3.ImageLoader
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import org.koin.dsl.onClose

/** The image loader, a singleton for the life of the process, shut down with Koin. */
internal val imageModule = module {
    single<ImageLoader> { createImageLoader(androidContext()) } onClose { it?.shutdown() }
}
