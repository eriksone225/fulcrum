package com.remotepad

import com.remotepad.core.protocol.ButtonsMask
import com.remotepad.core.protocol.GamepadPacket
import org.junit.Assert.assertEquals
import org.junit.Test

class GamepadPacketTest {
    @Test
    fun encodeMatchesWindowsWireVector() {
        val key = "test-session-key"
        val packet = GamepadPacket(
            version = GamepadPacket.CURRENT_VERSION,
            playerSlot = 1,
            sequence = 42L,
            timestampMs = 123456L,
            buttons = ButtonsMask.A or ButtonsMask.RB or ButtonsMask.DPAD_UP,
            leftStickX = 16384,
            leftStickY = -8192,
            rightStickX = -32767,
            rightStickY = 32767,
            leftTrigger = 128,
            rightTrigger = 255,
            gyroSteer = -4096
        )

        val bytes = packet.encode(key)
        assertEquals(32, bytes.size)
        val prefixHex = bytes.sliceArray(0 until 26).joinToString("") { "%02X".format(it) }
        assertEquals("525001012A00000040E201002108004000E00180FF7F80FF00F0", prefixHex)
    }
}
