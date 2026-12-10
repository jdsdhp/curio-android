package com.jdsdhp.curio.core.domain.model

import com.jdsdhp.curio.core.domain.testing.sampleArtObjectSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchPageTest {
    @Test
    fun `a page with a next page number has more results after it`() {
        val page = SearchPage(listOf(sampleArtObjectSummary(id = "O1")), totalCount = 41, nextPage = 2)

        assertEquals(2, page.nextPage)
        assertEquals(41, page.totalCount)
    }

    @Test
    fun `the empty page has no items, no matches and no next page`() {
        assertTrue(SearchPage.EMPTY.items.isEmpty())
        assertEquals(0, SearchPage.EMPTY.totalCount)
        assertNull(SearchPage.EMPTY.nextPage)
    }

    @Test
    fun `a negative total is rejected`() {
        assertFailsWith<IllegalArgumentException> { SearchPage(emptyList(), totalCount = -1, nextPage = null) }
    }

    @Test
    fun `a next page that does not come after the first is rejected`() {
        listOf(SearchPage.FIRST_PAGE, 0, -3).forEach { next ->
            assertFailsWith<IllegalArgumentException>("for $next") {
                SearchPage(emptyList(), totalCount = 0, nextPage = next)
            }
        }
    }
}
