package com.jdsdhp.curio.core.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DisplayTextTest {
    @Test
    fun `null, empty and blank become null`() {
        assertNull(null.toDisplayText())
        assertNull("".toDisplayText())
        assertNull(" \t\r\n ".toDisplayText())
        assertNull("<i> </i>".toDisplayText())
    }

    @Test
    fun `surrounding and repeated spaces are tidied`() {
        assertEquals("Winged dragon", "  Winged   dragon ".toDisplayText())
    }

    @Test
    fun `inline tags are removed and their text kept`() {
        assertEquals(
            "Donatello’s St George and the Dragon, carved",
            "Donatello’s <i>St George and the Dragon</i>, carved".toDisplayText(),
        )
    }

    @Test
    fun `line breaks and paragraphs are kept as plain newlines`() {
        assertEquals("one\ntwo\n\nthree\n\nfour", "one<br/>two<P class=\"x\">three</p>\r\n\r\n\r\nfour".toDisplayText())
    }

    @Test
    fun `entities are decoded`() {
        assertEquals(
            "Tea & coffee \"set\" < 1900 ’ é",
            "Tea &amp; coffee &quot;set&quot; &lt; 1900 &#8217; &#xE9;".toDisplayText(),
        )
    }

    @Test
    fun `unknown or invalid entities are left as written`() {
        assertEquals("&bogus; &#0; &#x110000;", "&bogus; &#0; &#x110000;".toDisplayText())
    }

    @Test
    fun `text that only looks like markup survives`() {
        assertEquals("height < 30 cm > width", "height < 30 cm > width".toDisplayText())
    }
}
