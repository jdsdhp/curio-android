package com.jdsdhp.curio.feature.catalog.testing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/**
 * Creates a ViewModel owned by [store], so a test can end its life the way the framework does,
 * with [ViewModelStore.clear], and observe what happens to its work.
 */
inline fun <reified VM : ViewModel> ViewModelStore.create(crossinline create: () -> VM): VM = ViewModelProvider.create(
    store = this,
    factory = viewModelFactory { initializer { create() } },
)[VM::class]
