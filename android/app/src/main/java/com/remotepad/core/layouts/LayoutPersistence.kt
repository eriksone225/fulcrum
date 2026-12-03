package com.remotepad.core.layouts

import java.util.UUID

/**
 * Pure helpers for preparing layouts to persist safely in SQLite without global control ID collisions
 * and resolving the persisted active default layout across sessions.
 */
object LayoutPersistence {

    /**
     * Rewrites every control's [LayoutControl.id] and [LayoutControl.layoutId] so they are
     * scoped uniquely to [layout.id], preventing primary-key collisions in `layout_controls`.
     */
    fun normalizeControls(layout: Layout): Layout =
        layout.copy(
            controls = layout.controls.mapIndexed { index, control ->
                control.copy(
                    id = "${layout.id}-c$index",
                    layoutId = layout.id
                )
            }
        )

    /**
     * Converts a draft layout from the editor into a normalized, persistence-ready [Layout].
     * Editing a built-in preset forks it into a new `"custom"` layout with fresh control IDs.
     */
    fun prepareForSave(
        draft: Layout,
        originalName: String,
        makeDefault: Boolean = true,
        idGenerator: () -> String = { "custom-" + UUID.randomUUID().toString().take(8) }
    ): Layout {
        val base = if (draft.category == "builtin") {
            val newId = idGenerator()
            val resolvedName = if (draft.name.trim() == originalName.trim() || draft.name.isBlank()) {
                "${originalName.trim()} (Custom)"
            } else {
                draft.name.trim()
            }
            draft.copy(
                id = newId,
                name = resolvedName,
                category = "custom",
                isDefault = makeDefault
            )
        } else {
            draft.copy(
                name = draft.name.trim().ifBlank { "My Custom Pad" },
                isDefault = makeDefault
            )
        }
        return normalizeControls(base)
    }

    /**
     * Returns the persisted default layout if present, otherwise the first stored layout,
     * falling back to [fallback] when storage is empty.
     */
    fun resolveActiveLayout(
        layouts: List<Layout>,
        fallback: Layout = DefaultPresets.xboxStandard()
    ): Layout = layouts.firstOrNull { it.isDefault } ?: layouts.firstOrNull() ?: fallback
}
