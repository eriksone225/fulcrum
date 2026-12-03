package com.remotepad.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.remotepad.core.layouts.ControlBinding
import com.remotepad.core.layouts.ControlShape
import com.remotepad.core.layouts.ControlType
import com.remotepad.core.layouts.Layout
import com.remotepad.core.layouts.LayoutControl
import com.remotepad.core.layouts.LayoutPersistence
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.PlusDpad
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton
import com.remotepad.ui.components.RpSliderField
import com.remotepad.ui.components.RpToggleRow
import com.remotepad.ui.components.parseSafeHexColor
import java.util.UUID
import kotlin.math.roundToInt

private val SWATCH_HEXES = listOf("#A78BFA", "#34D399", "#FB7185", "#FBBF24", "#38BDF8", "#ACA6C8")

@Composable
fun LayoutEditorScreen(
    initialLayout: Layout,
    onSave: (Layout) -> Unit,
    onCancel: () -> Unit
) {
    val density = LocalDensity.current
    var draft by remember(initialLayout.id) { mutableStateOf(initialLayout) }
    var selectedId by remember { mutableStateOf(initialLayout.controls.firstOrNull()?.id) }
    val undoStack = remember { mutableStateListOf<Layout>() }
    val redoStack = remember { mutableStateListOf<Layout>() }
    var dirty by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        when {
            showDiscardConfirm -> showDiscardConfirm = false
            dirty -> showDiscardConfirm = true
            else -> onCancel()
        }
    }

    fun pushEdit(next: Layout) {
        undoStack.add(draft)
        redoStack.clear()
        draft = next
        dirty = true
    }

    val selected = draft.controls.firstOrNull { it.id == selectedId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemotePadColors.Bg)
            .padding(RemotePadSpace.Space2)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = RemotePadSpace.Space2),
            horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RpSecondaryButton("Back", onClick = {
                if (dirty) showDiscardConfirm = true else onCancel()
            })
            OutlinedTextField(
                value = draft.name,
                onValueChange = { pushEdit(draft.copy(name = it.take(40))) },
                singleLine = true,
                label = { Text("Layout Name") },
                modifier = Modifier.weight(1f)
            )
            RpSecondaryButton("Undo", enabled = undoStack.isNotEmpty(), onClick = {
                val prev = undoStack.removeAt(undoStack.lastIndex)
                redoStack.add(draft)
                draft = prev
            })
            RpSecondaryButton("Redo", enabled = redoStack.isNotEmpty(), onClick = {
                val next = redoStack.removeAt(redoStack.lastIndex)
                undoStack.add(draft)
                draft = next
            })
            RpPrimaryButton("+ Button", onClick = {
                val cid = "ctrl-" + UUID.randomUUID().toString().take(6)
                val added = LayoutControl(
                    id = cid,
                    layoutId = draft.id,
                    controlType = ControlType.BUTTON,
                    binding = ControlBinding.A,
                    xPct = 0.45f,
                    yPct = 0.45f,
                    widthPct = 0.09f,
                    heightPct = 0.15f,
                    label = "A"
                )
                pushEdit(draft.copy(controls = draft.controls + added))
                selectedId = cid
            })
            RpPrimaryButton("Save", onClick = {
                val saved = LayoutPersistence.prepareForSave(
                    draft = draft,
                    originalName = initialLayout.name,
                    makeDefault = true
                )
                onSave(saved)
            })
        }

        // Main Split: Canvas + Inspector
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)) {
            // Freeform Landscape Canvas
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(RemotePadRadius.Md))
                    .background(RemotePadColors.PadCanvas)
                    .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Md))
            ) {
                val canvasW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val canvasH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                if (draft.controls.isEmpty()) {
                    Text(
                        "Blank canvas — tap + Button to add controls",
                        color = RemotePadColors.TextMuted,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                draft.controls.forEach { ctrl ->
                    val isSel = ctrl.id == selectedId
                    val outOfBounds = ctrl.xPct < 0.02f || ctrl.yPct < 0.02f || (ctrl.xPct + ctrl.widthPct) > 0.98f || (ctrl.yPct + ctrl.heightPct) > 0.98f
                    val borderCol = when {
                        outOfBounds -> RemotePadColors.Danger
                        isSel -> RemotePadColors.Accent
                        else -> RemotePadColors.PadStroke
                    }
                    val shape = when (ctrl.shape) {
                        ControlShape.CIRCLE -> CircleShape
                        ControlShape.PILL -> RoundedCornerShape(RemotePadRadius.Pill)
                        ControlShape.RECT -> RoundedCornerShape(RemotePadRadius.Md)
                    }
                    val tint = parseSafeHexColor(ctrl.colorHex)

                    Box(
                        modifier = Modifier
                            .offset { IntOffset((ctrl.xPct * canvasW).roundToInt(), (ctrl.yPct * canvasH).roundToInt()) }
                            .size(maxWidth * ctrl.widthPct, maxHeight * ctrl.heightPct)
                            .alpha(ctrl.opacity)
                            .clip(shape)
                            .background(RemotePadColors.PadControl)
                            .border(if (isSel) 2.dp else 1.5.dp, borderCol, shape)
                            .clickable { selectedId = ctrl.id }
                            .pointerInput(ctrl.id, canvasW, canvasH) {
                                detectDragGestures(
                                    onDragStart = {
                                        undoStack.add(draft)
                                        redoStack.clear()
                                        selectedId = ctrl.id
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val dx = dragAmount.x / canvasW
                                        val dy = dragAmount.y / canvasH
                                        val nextControls = draft.controls.map { c ->
                                            if (c.id == ctrl.id) {
                                                c.copy(
                                                    xPct = (c.xPct + dx).coerceIn(0f, (1f - c.widthPct).coerceAtLeast(0f)),
                                                    yPct = (c.yPct + dy).coerceIn(0f, (1f - c.heightPct).coerceAtLeast(0f))
                                                )
                                            } else c
                                        }
                                        draft = draft.copy(controls = nextControls)
                                        dirty = true
                                    },
                                    onDragEnd = {
                                        val snappedControls = draft.controls.map { c ->
                                            if (c.id == ctrl.id) {
                                                c.copy(xPct = snap(c.xPct), yPct = snap(c.yPct))
                                            } else c
                                        }
                                        draft = draft.copy(controls = snappedControls)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (ctrl.controlType == ControlType.DPAD) {
                            PlusDpad(activeMask = 0, accentColor = tint)
                        } else {
                            Text(ctrl.label.ifBlank { ctrl.binding.wireName }, color = tint, fontWeight = FontWeight.Bold, fontSize = RemotePadType.XsSize)
                        }
                    }
                }
            }

            // Right Property Inspector
            Column(
                modifier = Modifier
                    .width(280.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(RemotePadRadius.Md))
                    .background(RemotePadColors.Surface)
                    .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Md))
                    .padding(RemotePadSpace.Space3)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
            ) {
                Text("Inspector (S08)", color = RemotePadColors.Text, fontWeight = FontWeight.Bold, fontSize = RemotePadType.BaseSize)
                RpToggleRow("Gyro Steering", draft.gyroEnabled, onCheckedChange = {
                    pushEdit(draft.copy(gyroEnabled = it))
                })

                if (selected == null) {
                    Text("Tap a control on the canvas to customize size, shape, color, and XInput binding.", color = RemotePadColors.TextMuted, fontSize = RemotePadType.SmSize)
                } else {
                    fun updateSelected(transform: (LayoutControl) -> LayoutControl) {
                        pushEdit(draft.copy(controls = draft.controls.map { if (it.id == selected.id) transform(it) else it }))
                    }

                    OutlinedTextField(
                        value = selected.label,
                        onValueChange = { txt -> updateSelected { it.copy(label = txt.take(12)) } },
                        label = { Text("Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Binding: ${selected.binding.wireName}", color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize)
                    Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space1), modifier = Modifier.fillMaxWidth()) {
                        val bindings = ControlBinding.entries
                        val nextIdx = (bindings.indexOf(selected.binding) + 1) % bindings.size
                        RpSecondaryButton("Cycle Binding", onClick = {
                            val b = bindings[nextIdx]
                            updateSelected { it.copy(binding = b, label = b.wireName) }
                        }, modifier = Modifier.weight(1f))
                        val types = ControlType.entries
                        val nextType = types[(types.indexOf(selected.controlType) + 1) % types.size]
                        RpSecondaryButton(selected.controlType.wireName, onClick = {
                            updateSelected { it.copy(controlType = nextType) }
                        }, modifier = Modifier.weight(1f))
                    }

                    Text("Shape", color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize)
                    Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space1)) {
                        ControlShape.entries.forEach { sh ->
                            RpSecondaryButton(sh.wireName, onClick = { updateSelected { it.copy(shape = sh) } })
                        }
                    }

                    Text("Color", color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize)
                    Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)) {
                        SWATCH_HEXES.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseSafeHexColor(hex))
                                    .border(if (selected.colorHex == hex) 2.dp else 1.dp, RemotePadColors.Text, CircleShape)
                                    .clickable { updateSelected { it.copy(colorHex = hex) } }
                            )
                        }
                    }

                    RpSliderField("Width", "${(selected.widthPct * 100).roundToInt()}%", selected.widthPct, 0.05f..0.40f) { v ->
                        updateSelected { it.copy(widthPct = v) }
                    }
                    RpSliderField("Height", "${(selected.heightPct * 100).roundToInt()}%", selected.heightPct, 0.08f..0.60f) { v ->
                        updateSelected { it.copy(heightPct = v) }
                    }
                    RpSliderField("Opacity", "${(selected.opacity * 100).roundToInt()}%", selected.opacity, 0.2f..1.0f) { v ->
                        updateSelected { it.copy(opacity = v) }
                    }

                    RpPrimaryButton("Remove Control", danger = true, onClick = {
                        pushEdit(draft.copy(controls = draft.controls.filterNot { it.id == selected.id }))
                        selectedId = null
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard unsaved edits?") },
            text = { Text("You have unsaved changes to \"${draft.name}\".") },
            confirmButton = { RpPrimaryButton("Discard", onClick = onCancel, danger = true) },
            dismissButton = { RpSecondaryButton("Keep Editing", onClick = { showDiscardConfirm = false }) }
        )
    }
}

private fun snap(value: Float): Float = (value * 100f).roundToInt() / 100f
