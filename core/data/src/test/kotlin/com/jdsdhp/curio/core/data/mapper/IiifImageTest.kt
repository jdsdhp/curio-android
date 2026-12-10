package com.jdsdhp.curio.core.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IiifImageTest {
    private val base = "https://framemark.vam.ac.uk/collections/2013GT3150/"

    @Test
    fun `thumbnail preset builds a small best-fit image url`() {
        assertEquals(
            "https://framemark.vam.ac.uk/collections/2013GT3150/full/!400,400/0/default.jpg",
            iiifImageUrl(base, IiifSize.Thumbnail),
        )
    }

    @Test
    fun `large preset builds a detail image url`() {
        assertEquals(
            "https://framemark.vam.ac.uk/collections/2013GT3150/full/!1600,1600/0/default.jpg",
            iiifImageUrl(base, IiifSize.Large),
        )
    }

    @Test
    fun `base without a trailing slash gives the same url`() {
        assertEquals(iiifImageUrl(base, IiifSize.Large), iiifImageUrl(base.removeSuffix("/"), IiifSize.Large))
    }

    @Test
    fun `missing image gives no url`() {
        assertNull(iiifImageUrl("", IiifSize.Thumbnail))
        assertNull(iiifImageUrl("   ", IiifSize.Thumbnail))
    }

    @Test
    fun `cleartext, relative or malformed bases are refused`() {
        assertNull(iiifImageUrl("http://framemark.vam.ac.uk/collections/2013GT3150/", IiifSize.Large))
        assertNull(iiifImageUrl("collections/2013GT3150/", IiifSize.Large))
        assertNull(iiifImageUrl("https://", IiifSize.Large))
        assertNull(iiifImageUrl("javascript:alert(1)", IiifSize.Large))
    }
}
