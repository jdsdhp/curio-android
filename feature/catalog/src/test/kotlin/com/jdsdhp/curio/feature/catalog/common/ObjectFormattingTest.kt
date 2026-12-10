package com.jdsdhp.curio.feature.catalog.common

import com.jdsdhp.curio.core.domain.model.Dimension
import com.jdsdhp.curio.core.domain.model.Maker
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectDetail
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
        assertEquals("Wedgwood · Staffordshire", summary.makerAndPlaceLine())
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

    @Test
    fun `makers are listed one per line with their role when known`() {
        val makers = listOf(Maker("Wedgwood", "manufacturer"), Maker("John Flaxman", null), Maker(" ", "designer"))
        assertEquals("Wedgwood (manufacturer)\nJohn Flaxman", makersLines(makers))
    }

    @Test
    fun `a role that only repeats the row label is left out`() {
        val makers = listOf(Maker("Lucie Rie", "maker"), Maker("Hans Coper", "Maker"))
        assertEquals("Lucie Rie\nHans Coper", makersLines(makers))
    }

    @Test
    fun `no makers means no line`() {
        assertNull(makersLines(emptyList()))
    }

    @Test
    fun `dimensions are listed one per line with their unit`() {
        val dimensions = listOf(
            Dimension(label = "Height", value = "30.5", unit = "cm"),
            Dimension(label = "Weight", value = "2", unit = null),
            Dimension(label = "Width", value = " ", unit = "cm"),
        )
        assertEquals("Height: 30.5 cm\nWeight: 2", dimensionsLines(dimensions))
        assertNull(dimensionsLines(emptyList()))
    }

    @Test
    fun `categories share one line`() {
        assertEquals("Textiles, Clothing", categoriesLine(listOf("Textiles", "", "Clothing")))
        assertNull(categoriesLine(emptyList()))
    }

    @Test
    fun `the subtitle is the object type unless it already stands in for the title`() {
        assertEquals("Robe", sampleArtObjectDetail(title = "Dragon robe", objectType = "Robe").headerSubtitle())
        assertNull(sampleArtObjectDetail(title = null, objectType = "Robe").headerSubtitle())
        assertNull(sampleArtObjectDetail(title = "Dragon robe", objectType = null).headerSubtitle())
    }

    @Test
    fun `no subtitle when the object type only repeats the title`() {
        assertNull(sampleArtObjectDetail(title = "Teapot", objectType = "teapot").headerSubtitle())
    }

    @Test
    fun `only https links with a host can be opened`() {
        assertTrue(isOpenableLink("https://collections.vam.ac.uk/item/O94917/"))
        assertFalse(isOpenableLink("http://collections.vam.ac.uk/item/O94917/"))
        assertFalse(isOpenableLink("intent://scan/#Intent;scheme=zxing;end"))
        assertFalse(isOpenableLink("javascript:alert(1)"))
        assertFalse(isOpenableLink("https:///item"))
        assertFalse(isOpenableLink("not a link"))
    }

    private companion object {
        const val UNTITLED = "Untitled object"
    }
}
