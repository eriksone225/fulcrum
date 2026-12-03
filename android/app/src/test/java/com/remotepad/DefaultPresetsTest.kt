package com.remotepad

import com.remotepad.core.layouts.ControlBinding
import com.remotepad.core.layouts.ControlType
import com.remotepad.core.layouts.DefaultPresets
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultPresetsTest {
    @Test
    fun xboxStandardIsDefaultAndHasConfirmedQuadrants() {
        val preset = DefaultPresets.xboxStandard()
        assertTrue(preset.isDefault)

        val byBinding = preset.controls.groupBy { it.binding }
        val expectedBindings = listOf(
            ControlBinding.LT, ControlBinding.LB, ControlBinding.RT, ControlBinding.RB,
            ControlBinding.BACK, ControlBinding.GUIDE, ControlBinding.START,
            ControlBinding.DPAD, ControlBinding.LS, ControlBinding.RS,
            ControlBinding.A, ControlBinding.B, ControlBinding.X, ControlBinding.Y
        )
        expectedBindings.forEach { b ->
            assertTrue("Missing binding $b", byBinding.containsKey(b))
        }

        val lt = preset.controls.first { it.binding == ControlBinding.LT }
        val rt = preset.controls.first { it.binding == ControlBinding.RT }
        val leftStick = preset.controls.first { it.binding == ControlBinding.LS && it.controlType == ControlType.STICK }
        val dpad = preset.controls.first { it.binding == ControlBinding.DPAD }
        val yBtn = preset.controls.first { it.binding == ControlBinding.Y }
        val rightStick = preset.controls.first { it.binding == ControlBinding.RS && it.controlType == ControlType.STICK }

        assertTrue(lt.xPct < 0.25f && lt.yPct < 0.2f)
        assertTrue(rt.xPct > 0.75f && rt.yPct < 0.2f)
        assertTrue(leftStick.xPct < 0.3f && leftStick.yPct < dpad.yPct)
        assertTrue(dpad.xPct < 0.4f && dpad.yPct > 0.45f)
        assertTrue(yBtn.xPct > 0.65f && yBtn.yPct < rightStick.yPct)
        assertTrue(rightStick.xPct > 0.5f && rightStick.yPct > 0.45f)
    }
}
