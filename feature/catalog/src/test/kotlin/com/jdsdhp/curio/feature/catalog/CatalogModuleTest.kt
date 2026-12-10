package com.jdsdhp.curio.feature.catalog

import kotlin.test.Test
import kotlin.test.assertFailsWith

/**
 * The presentation layer talks to the domain layer only. The networking stack belongs to
 * :core:data, so it must never be reachable from this module.
 */
class CatalogModuleTest {
    @Test
    fun `data layer libraries are not on the classpath`() {
        assertFailsWith<ClassNotFoundException> { Class.forName("io.ktor.client.HttpClient") }
    }
}
