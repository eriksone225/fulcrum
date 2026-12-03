package com.remotepad.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.remotepad.core.network.ConnectionPhase
import com.remotepad.core.network.ConnectionStatus
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType

@Composable
fun RpPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = RemotePadSpace.MinTouchTarget),
        shape = RoundedCornerShape(RemotePadRadius.Md),
        contentPadding = PaddingValues(horizontal = RemotePadSpace.Space4, vertical = RemotePadSpace.Space2),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (danger) RemotePadColors.Danger else RemotePadColors.Accent,
            contentColor = if (danger) RemotePadColors.OnDanger else RemotePadColors.OnAccent
        )
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = RemotePadType.SmSize)
    }
}

@Composable
fun RpSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = RemotePadSpace.MinTouchTarget),
        shape = RoundedCornerShape(RemotePadRadius.Md),
        border = BorderStroke(1.dp, RemotePadColors.BorderInput),
        contentPadding = PaddingValues(horizontal = RemotePadSpace.Space4, vertical = RemotePadSpace.Space2),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = RemotePadColors.SurfaceElevated,
            contentColor = RemotePadColors.Text
        )
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = RemotePadType.SmSize)
    }
}

@Composable
fun RpStatusPill(status: ConnectionStatus, modifier: Modifier = Modifier) {
    val dotColor = when (status.phase) {
        ConnectionPhase.CONNECTED -> if (status.pingMs > 40) RemotePadColors.Warning else RemotePadColors.Success
        ConnectionPhase.CONNECTING, ConnectionPhase.RECONNECTING -> RemotePadColors.Warning
        ConnectionPhase.ERROR -> RemotePadColors.Danger
        ConnectionPhase.DISCONNECTED -> RemotePadColors.TextMuted
    }
    val label = when (status.phase) {
        ConnectionPhase.CONNECTED -> "${status.transport.uppercase()} · P${status.playerSlot} · ${status.pingMs}ms"
        ConnectionPhase.CONNECTING -> "Pairing..."
        ConnectionPhase.RECONNECTING -> "Reconnecting..."
        ConnectionPhase.ERROR -> "Error"
        ConnectionPhase.DISCONNECTED -> "Offline"
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(RemotePadRadius.Pill))
            .background(RemotePadColors.SurfaceElevated)
            .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Pill))
            .padding(horizontal = RemotePadSpace.Space3, vertical = RemotePadSpace.Space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            color = RemotePadColors.Text,
            fontSize = RemotePadType.XsSize,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun RpToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.defaultMinSize(minHeight = RemotePadSpace.MinTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = RemotePadColors.Text, fontSize = RemotePadType.BaseSize, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RemotePadColors.OnAccent,
                checkedTrackColor = RemotePadColors.Accent,
                uncheckedThumbColor = RemotePadColors.Text,
                uncheckedTrackColor = RemotePadColors.SurfaceElevated,
                uncheckedBorderColor = RemotePadColors.BorderInput
            )
        )
    }
}

@Composable
fun RpSliderField(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = RemotePadColors.Text, fontSize = RemotePadType.SmSize, modifier = Modifier.weight(1f))
        Text(valueText, color = RemotePadColors.Accent, fontSize = RemotePadType.SmSize, fontFamily = FontFamily.Monospace)
    }
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = SliderDefaults.colors(
            thumbColor = RemotePadColors.Accent,
            activeTrackColor = RemotePadColors.Accent,
            inactiveTrackColor = RemotePadColors.Border
        )
    )
}

fun parseSafeHexColor(hex: String, fallback: Color = RemotePadColors.Accent): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
