package com.jdsdhp.curio.core.domain

import kotlin.test.Test
import kotlin.test.assertFailsWith

/**
 * The domain layer must stay pure Kotlin: no Android framework and no networking stack.
 * These checks fail as soon as such a dependency leaks onto this module's classpath.
 */
class DomainModuleTest {
    @Test
    fun `android framework is not on the classpath`() {
        assertFailsWith<ClassNotFoundException> { Class.forName("android.content.Context") }
    }

    @Test
    fun `networking libraries are not on the classpath`() {
        assertFailsWith<ClassNotFoundException> { Class.forName("retrofit2.Retrofit") }
        assertFailsWith<ClassNotFoundException> { Class.forName("okhttp3.OkHttpClient") }
    }
}
