package com.remotepad

import com.remotepad.core.layouts.ControlBinding
import com.remotepad.core.layouts.ControlType
import com.remotepad.core.layouts.DefaultPresets
import com.remotepad.core.layouts.Layout
import com.remotepad.core.layouts.LayoutControl
import com.remotepad.core.layouts.LayoutPersistence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutPersistenceTest {

    @Test
    fun prepareForSave_builtinForksNewCustomIdWithZeroControlIdOverlap() {
        val preset = DefaultPresets.xboxStandard()
        val movedControls = preset.controls.mapIndexed { idx, c ->
            if (idx == 0) c.copy(xPct = 0.25f, yPct = 0.30f, label = "L-TRIG") else c
        }
        val editedDraft = preset.copy(controls = movedControls)

        val saved = LayoutPersistence.prepareForSave(
            draft = editedDraft,
            originalName = preset.name,
            makeDefault = true,
            idGenerator = { "custom-abc12345" }
        )

        assertEquals("custom-abc12345", saved.id)
        assertEquals("Xbox Standard (Custom)", saved.name)
        assertEquals("custom", saved.category)
        assertTrue(saved.isDefault)
        assertEquals(preset.controls.size, saved.controls.size)

        val originalIds = preset.controls.map { it.id }.toSet()
        val savedIds = saved.controls.map { it.id }.toSet()
        assertEquals(preset.controls.size, savedIds.size)
        assertTrue("Forked controls must not reuse builtin IDs", (originalIds intersect savedIds).isEmpty())
        assertTrue(saved.controls.all { it.layoutId == "custom-abc12345" })

        assertEquals(0.25f, saved.controls[0].xPct, 0.0001f)
        assertEquals(0.30f, saved.controls[0].yPct, 0.0001f)
        assertEquals("L-TRIG", saved.controls[0].label)
    }

    @Test
    fun normalizeControls_deduplicatesCollidingIdsWithinCustomLayout() {
        val dupA = LayoutControl("shared-id", "other", ControlType.BUTTON, ControlBinding.A, 0.2f, 0.3f, 0.1f, 0.1f)
        val dupB = LayoutControl("shared-id", "other", ControlType.BUTTON, ControlBinding.B, 0.4f, 0.3f, 0.1f, 0.1f)
        val custom = Layout(
            id = "custom-9999",
            name = "My Fighter Pad",
            category = "custom",
            controls = listOf(dupA, dupB)
        )

        val normalized = LayoutPersistence.normalizeControls(custom)
        assertEquals(2, normalized.controls.map { it.id }.toSet().size)
        assertEquals("custom-9999-c0", normalized.controls[0].id)
        assertEquals("custom-9999-c1", normalized.controls[1].id)
        assertTrue(normalized.controls.all { it.layoutId == "custom-9999" })
    }

    @Test
    fun resolveActiveLayout_restoresPersistedDefaultAndHandlesFallbacks() {
        val xbox = DefaultPresets.xboxStandard().copy(isDefault = false)
        val racing = DefaultPresets.racingWheel().copy(isDefault = false)
        val custom = Layout(id = "custom-1", name = "My Saved Layout", category = "custom", isDefault = true)

        assertEquals("custom-1", LayoutPersistence.resolveActiveLayout(listOf(xbox, racing, custom)).id)
        assertEquals(xbox.id, LayoutPersistence.resolveActiveLayout(listOf(xbox, racing)).id)
        assertEquals(DefaultPresets.XBOX_STANDARD_ID, LayoutPersistence.resolveActiveLayout(emptyList()).id)
    }
}
