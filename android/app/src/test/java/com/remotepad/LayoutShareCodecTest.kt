package com.remotepad

import com.remotepad.core.layouts.DefaultPresets
import com.remotepad.core.layouts.LayoutShareCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutShareCodecTest {
    @Test
    fun roundTripXboxLayoutLinkAndRejectInvalidInputs() {
        val original = DefaultPresets.xboxStandard().copy(name = "My Arena Pad", category = "custom")
        val url = LayoutShareCodec.encode(original)
        assertTrue(url.startsWith(LayoutShareCodec.PREFIX))
        assertTrue(url.length <= LayoutShareCodec.MAX_URL_LENGTH)

        val decoded = LayoutShareCodec.decode(url).getOrThrow()
        assertEquals("My Arena Pad", decoded.name)
        assertEquals(original.controls.size, decoded.controls.size)
        assertEquals(original.controls.first().binding, decoded.controls.first().binding)

        assertTrue(LayoutShareCodec.decode("https://evil.example/foo").isFailure)
        assertTrue(LayoutShareCodec.decode("remotepad://layout/v1/!!!notbase64!!!").isFailure)
        assertTrue(LayoutShareCodec.decode(LayoutShareCodec.PREFIX + "A".repeat(9000)).isFailure)
    }
}
