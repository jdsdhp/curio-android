package com.jdsdhp.curio.core.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class SearchQueryTest {
    @Test
    fun `trims and collapses inner whitespace`() {
        assertEquals("Dragon Robe", SearchQuery.from("  Dragon   Robe ")?.text)
    }

    @Test
    fun `treats tabs and line breaks as whitespace`() {
        assertEquals("blue vase", SearchQuery.from("\tblue\n\n vase\r\n")?.text)
    }

    @Test
    fun `treats non-breaking and other Unicode spaces as whitespace`() {
        assertEquals("dragon robe", SearchQuery.from("dragon\u00A0robe")?.text)
        assertEquals("dragon robe", SearchQuery.from("dragon\u2009\u3000robe")?.text)
        assertNull(SearchQuery.from("\u00A0\u202F"))
    }

    @Test
    fun `keeps the original casing in the text sent to the API`() {
        assertEquals("William Morris", SearchQuery.from("William Morris")?.text)
    }

    @Test
    fun `rejects empty and blank input`() {
        assertNull(SearchQuery.from(""))
        assertNull(SearchQuery.from("   "))
        assertNull(SearchQuery.from("\t\n"))
    }

    @Test
    fun `spellings that differ only in case and spacing share one cache key`() {
        val keys = listOf("Dragon Robe", "  dragon   robe", "DRAGON\tROBE ").map { SearchQuery.from(it)?.cacheKey }

        assertEquals(setOf("dragon robe"), keys.toSet())
    }

    @Test
    fun `different searches have different cache keys`() {
        assertNotEquals(SearchQuery.from("dragon")?.cacheKey, SearchQuery.from("dragon robe")?.cacheKey)
    }

    @Test
    fun `queries with the same normalised text are equal`() {
        assertEquals(SearchQuery.from("tea  pot"), SearchQuery.from(" tea pot"))
    }
}
