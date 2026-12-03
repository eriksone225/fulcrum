package com.remotepad.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.remotepad.core.layouts.AppSettings
import com.remotepad.core.layouts.ControlBinding
import com.remotepad.core.layouts.ControlShape
import com.remotepad.core.layouts.ControlType
import com.remotepad.core.layouts.Layout
import com.remotepad.core.layouts.LayoutControl
import com.remotepad.core.network.ConnectionPhase
import com.remotepad.core.network.ConnectionStatus
import com.remotepad.core.protocol.ButtonsMask
import com.remotepad.core.protocol.GamepadPacket
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.PlusDpad
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton
import com.remotepad.ui.components.RpStatusPill
import com.remotepad.ui.components.parseSafeHexColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GamepadPlayScreen(
    layout: Layout,
    status: ConnectionStatus,
    settings: AppSettings,
    gyroSteerAxis: Short,
    onPacketUpdate: (GamepadPacket) -> Unit,
    onOpenQuickMenu: () -> Unit,
    onRetryReconnect: () -> Unit,
    onBackHome: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val activeButtons = remember { mutableStateMapOf<String, Int>() }
    var leftStickX by remember { mutableFloatStateOf(0f) }
    var leftStickY by remember { mutableFloatStateOf(0f) }
    var rightStickX by remember { mutableFloatStateOf(0f) }
    var rightStickY by remember { mutableFloatStateOf(0f) }
    var ltValue by remember { mutableIntStateOf(0) }
    var rtValue by remember { mutableIntStateOf(0) }

    val latestGyro by rememberUpdatedState(gyroSteerAxis)
    val latestStatus by rememberUpdatedState(status)

    fun buildPacket(): GamepadPacket {
        var mask = 0
        activeButtons.values.forEach { mask = mask or it }
        return GamepadPacket(
            buttons = mask,
            leftStickX = toStickShort(applyDeadzone(leftStickX, settings.stickDeadzone, settings.stickSensitivity)),
            leftStickY = toStickShort(applyDeadzone(leftStickY, settings.stickDeadzone, settings.stickSensitivity)),
            rightStickX = toStickShort(applyDeadzone(rightStickX, settings.stickDeadzone, settings.stickSensitivity)),
            rightStickY = toStickShort(applyDeadzone(rightStickY, settings.stickDeadzone, settings.stickSensitivity)),
            leftTrigger = ltValue,
            rightTrigger = rtValue,
            gyroSteer = if (layout.gyroEnabled) latestGyro else 0
        )
    }

    fun emitPacket() {
        onPacketUpdate(buildPacket())
    }

    // Reset transient input state and stream at ~60Hz while connected so held buttons
    // never hit the 250ms watchdog and tilt-only gyro steering updates continuously.
    LaunchedEffect(layout.id) {
        activeButtons.clear()
        leftStickX = 0f
        leftStickY = 0f
        rightStickX = 0f
        rightStickY = 0f
        ltValue = 0
        rtValue = 0
    }

    LaunchedEffect(status.phase, layout.id) {
        while (isActive && latestStatus.phase == ConnectionPhase.CONNECTED) {
            emitPacket()
            delay(16L)
        }
    }

    LaunchedEffect(gyroSteerAxis) {
        if (layout.gyroEnabled && latestStatus.phase == ConnectionPhase.CONNECTED) {
            emitPacket()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RemotePadColors.PadCanvas)
            .padding(RemotePadSpace.Space2)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val canvasW = with(density) { maxWidth.toPx() }
            val canvasH = with(density) { maxHeight.toPx() }

            layout.controls.forEach { control ->
                val xPx = (control.xPct * canvasW).roundToInt()
                val yPx = (control.yPct * canvasH).roundToInt()
                val wDp = maxWidth * control.widthPct
                val hDp = maxHeight * control.heightPct

                val isPressed = activeButtons.containsKey(control.id) ||
                    (control.binding == ControlBinding.LT && ltValue > 0) ||
                    (control.binding == ControlBinding.RT && rtValue > 0)

                val shape = when (control.shape) {
                    ControlShape.CIRCLE -> CircleShape
                    ControlShape.PILL -> RoundedCornerShape(RemotePadRadius.Pill)
                    ControlShape.RECT -> RoundedCornerShape(RemotePadRadius.Md)
                }
                val accent = parseSafeHexColor(control.colorHex)

                when (control.controlType) {
                    ControlType.STICK -> {
                        val isLeft = control.binding == ControlBinding.LS
                        val curX = if (isLeft) leftStickX else rightStickX
                        val curY = if (isLeft) leftStickY else rightStickY
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(xPx, yPx) }
                                .size(wDp, hDp)
                                .alpha(control.opacity)
                                .clip(CircleShape)
                                .background(RemotePadColors.PadControl)
                                .border(1.5.dp, RemotePadColors.PadStroke, CircleShape)
                                .pointerInput(control.id) {
                                    awaitPointerEventScope {
                                        var trackedId: Long? = null
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = if (trackedId == null) {
                                                event.changes.firstOrNull { it.pressed }?.also { trackedId = it.id.value }
                                            } else {
                                                event.changes.firstOrNull { it.id.value == trackedId }
                                            }
                                            if (change != null) {
                                                if (!change.pressed) {
                                                    trackedId = null
                                                    if (isLeft) { leftStickX = 0f; leftStickY = 0f } else { rightStickX = 0f; rightStickY = 0f }
                                                } else {
                                                    val cx = size.width / 2f
                                                    val cy = size.height / 2f
                                                    val maxR = minOf(cx, cy) * 0.72f
                                                    var dx = change.position.x - cx
                                                    var dy = change.position.y - cy
                                                    val dist = hypot(dx, dy)
                                                    if (dist > maxR && dist > 0f) {
                                                        dx = dx / dist * maxR
                                                        dy = dy / dist * maxR
                                                    }
                                                    val nx = (dx / maxR).coerceIn(-1f, 1f)
                                                    val ny = (-dy / maxR).coerceIn(-1f, 1f)
                                                    if (isLeft) { leftStickX = nx; leftStickY = ny } else { rightStickX = nx; rightStickY = ny }
                                                }
                                                change.consume()
                                                emitPacket()
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val knobX = size.width / 2f + curX * (size.width * 0.24f)
                                val knobY = size.height / 2f - curY * (size.height * 0.24f)
                                drawCircle(
                                    color = accent,
                                    radius = minOf(size.width, size.height) * 0.24f,
                                    center = Offset(knobX, knobY)
                                )
                            }
                            Text(control.label, color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize)
                        }
                    }

                    ControlType.DPAD -> {
                        val dpadMask = activeButtons[control.id] ?: 0
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(xPx, yPx) }
                                .size(wDp, hDp)
                                .alpha(control.opacity)
                                .pointerInput(control.id) {
                                    awaitPointerEventScope {
                                        var trackedId: Long? = null
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = if (trackedId == null) {
                                                event.changes.firstOrNull { it.pressed }?.also {
                                                    trackedId = it.id.value
                                                    if (settings.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            } else {
                                                event.changes.firstOrNull { it.id.value == trackedId }
                                            }
                                            if (change != null) {
                                                if (!change.pressed) {
                                                    trackedId = null
                                                    activeButtons.remove(control.id)
                                                } else {
                                                    val dx = (change.position.x - size.width / 2f) / (size.width / 2f)
                                                    val dy = (change.position.y - size.height / 2f) / (size.height / 2f)
                                                    var dMask = 0
                                                    if (dy < -0.25f) dMask = dMask or ButtonsMask.DPAD_UP
                                                    if (dy > 0.25f) dMask = dMask or ButtonsMask.DPAD_DOWN
                                                    if (dx < -0.25f) dMask = dMask or ButtonsMask.DPAD_LEFT
                                                    if (dx > 0.25f) dMask = dMask or ButtonsMask.DPAD_RIGHT
                                                    activeButtons[control.id] = dMask
                                                }
                                                change.consume()
                                                emitPacket()
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            PlusDpad(activeMask = dpadMask, accentColor = accent)
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(xPx, yPx) }
                                .size(wDp, hDp)
                                .alpha(control.opacity)
                                .clip(shape)
                                .background(if (isPressed) RemotePadColors.PadControlActive else RemotePadColors.PadControl)
                                .border(1.5.dp, if (isPressed) accent else RemotePadColors.PadStroke, shape)
                                .pointerInput(control.id) {
                                    awaitPointerEventScope {
                                        var trackedId: Long? = null
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = if (trackedId == null) {
                                                event.changes.firstOrNull { it.pressed }?.also {
                                                    trackedId = it.id.value
                                                    if (settings.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            } else {
                                                event.changes.firstOrNull { it.id.value == trackedId }
                                            }
                                            if (change != null) {
                                                val down = change.pressed
                                                if (!down) trackedId = null
                                                when (control.binding) {
                                                    ControlBinding.LT -> ltValue = if (down) 255 else 0
                                                    ControlBinding.RT -> rtValue = if (down) 255 else 0
                                                    else -> {
                                                        val bit = bindingToBit(control.binding)
                                                        if (down) activeButtons[control.id] = bit else activeButtons.remove(control.id)
                                                    }
                                                }
                                                change.consume()
                                                emitPacket()
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = control.label.ifBlank { control.binding.wireName },
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = RemotePadType.SmSize
                            )
                        }
                    }
                }
            }
        }

        // Top compact status + quick menu bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = RemotePadSpace.Space1),
            horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RpStatusPill(status)
            RpSecondaryButton("Menu", onClick = onOpenQuickMenu)
        }

        if (status.phase == ConnectionPhase.RECONNECTING || status.phase == ConnectionPhase.ERROR) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(RemotePadRadius.Md))
                    .background(RemotePadColors.SurfaceElevated)
                    .border(1.dp, RemotePadColors.Warning, RoundedCornerShape(RemotePadRadius.Md))
                    .padding(RemotePadSpace.Space3),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status.errorMessage ?: "Signal dropped — holding neutral while reconnecting...",
                    color = RemotePadColors.Warning,
                    fontSize = RemotePadType.SmSize,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)) {
                    RpPrimaryButton("Retry", onClick = onRetryReconnect)
                    RpSecondaryButton("Home", onClick = onBackHome)
                }
            }
        }
    }
}

private fun bindingToBit(binding: ControlBinding): Int = when (binding) {
    ControlBinding.A -> ButtonsMask.A
    ControlBinding.B -> ButtonsMask.B
    ControlBinding.X -> ButtonsMask.X
    ControlBinding.Y -> ButtonsMask.Y
    ControlBinding.LB -> ButtonsMask.LB
    ControlBinding.RB -> ButtonsMask.RB
    ControlBinding.BACK -> ButtonsMask.BACK
    ControlBinding.START -> ButtonsMask.START
    ControlBinding.GUIDE -> ButtonsMask.GUIDE
    ControlBinding.LS -> ButtonsMask.LS
    ControlBinding.RS -> ButtonsMask.RS
    else -> 0
}

private fun applyDeadzone(raw: Float, deadzone: Float, sensitivity: Float): Float {
    val a = abs(raw)
    if (a <= deadzone) return 0f
    val scaled = ((a - deadzone) / (1f - deadzone).coerceAtLeast(0.1f)) * sensitivity
    return (if (raw < 0f) -scaled else scaled).coerceIn(-1f, 1f)
}

private fun toStickShort(norm: Float): Short =
    (norm * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
