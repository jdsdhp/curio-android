package com.jdsdhp.curio.feature.catalog.common

import com.jdsdhp.curio.core.domain.model.Maker
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObjectFormattingTest {
    @Test
    fun `title is shown when there is one`() {
        assertEquals("Dragon robe", displayTitle(title = "Dragon robe", objectType = "Robe", untitled = UNTITLED))
    }

    @Test
    fun `object type stands in for a missing or blank title`() {
        assertEquals("Teapot", displayTitle(title = null, objectType = "Teapot", untitled = UNTITLED))
        assertEquals("Teapot", displayTitle(title = " ", objectType = "Teapot", untitled = UNTITLED))
    }

    @Test
    fun `untitled covers objects with neither title nor type`() {
        assertEquals(UNTITLED, displayTitle(title = null, objectType = null, untitled = UNTITLED))
        assertEquals(UNTITLED, displayTitle(title = "", objectType = "", untitled = UNTITLED))
    }

    @Test
    fun `maker and place share one line`() {
        val summary = sampleArtObjectSummary(maker = Maker("Wedgwood", "manufacturer"), place = "Staffordshire")
        assertEquals("Wedgwood, Staffordshire", summary.makerAndPlaceLine())
    }

    @Test
    fun `maker or place alone fills the line`() {
        assertEquals(
            "Wedgwood",
            sampleArtObjectSummary(maker = Maker("Wedgwood", null), place = null).makerAndPlaceLine(),
        )
        assertEquals("China", sampleArtObjectSummary(maker = null, place = "China").makerAndPlaceLine())
    }

    @Test
    fun `no maker and no place means no line`() {
        assertNull(sampleArtObjectSummary(maker = null, place = null).makerAndPlaceLine())
    }

    private companion object {
        const val UNTITLED = "Untitled object"
    }
}
