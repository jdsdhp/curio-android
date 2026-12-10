package com.jdsdhp.curio.image

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HttpsOnlyTest {
    @Test
    fun `https urls are loaded`() {
        assertTrue(isHttpsUrl("https://framemark.vam.ac.uk/collections/2006AM6764/full/!400,400/0/default.jpg"))
        assertTrue(isHttpsUrl("HTTPS://example.com/a.jpg"))
    }

    @Test
    fun `cleartext and local sources are refused`() {
        assertFalse(isHttpsUrl("http://example.com/a.jpg"))
        assertFalse(isHttpsUrl("file:///sdcard/a.jpg"))
        assertFalse(isHttpsUrl("content://media/external/images/1"))
        assertFalse(isHttpsUrl("ftp://example.com/a.jpg"))
    }

    @Test
    fun `malformed or host-less urls are refused`() {
        assertFalse(isHttpsUrl("https:///a.jpg"))
        assertFalse(isHttpsUrl("not a url"))
        assertFalse(isHttpsUrl(""))
    }
}
