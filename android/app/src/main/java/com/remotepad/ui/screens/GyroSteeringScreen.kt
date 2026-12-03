package com.remotepad.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.remotepad.core.layouts.AppSettings
import com.remotepad.core.layouts.Layout
import com.remotepad.core.network.ConnectionStatus
import com.remotepad.core.protocol.GamepadPacket
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.RpPrimaryButton
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GyroSteeringScreen(
    layout: Layout,
    status: ConnectionStatus,
    settings: AppSettings,
    sensorAvailable: Boolean,
    steeringAngleDeg: Float,
    gyroSteerAxis: Short,
    onRecenter: () -> Unit,
    onPacketUpdate: (GamepadPacket) -> Unit,
    onOpenQuickMenu: () -> Unit,
    onRetryReconnect: () -> Unit,
    onBackHome: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Underlying touch pedals, shift paddles, and buttons
        GamepadPlayScreen(
            layout = layout,
            status = status,
            settings = settings,
            gyroSteerAxis = gyroSteerAxis,
            onPacketUpdate = onPacketUpdate,
            onOpenQuickMenu = onOpenQuickMenu,
            onRetryReconnect = onRetryReconnect,
            onBackHome = onBackHome
        )

        // Center Gyro Steering Gauge + 1-Tap Recenter
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(RemotePadRadius.Lg))
                .background(RemotePadColors.Surface.copy(alpha = 0.88f))
                .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Lg))
                .padding(RemotePadSpace.Space4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
        ) {
            if (!sensorAvailable) {
                Text(
                    "Gyroscope sensor unavailable on this device",
                    color = RemotePadColors.Danger,
                    fontSize = RemotePadType.SmSize,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Canvas(modifier = Modifier.size(130.dp)) {
                    val stroke = Stroke(width = 12f, cap = StrokeCap.Round)
                    drawArc(
                        color = RemotePadColors.Border,
                        startAngle = 160f,
                        sweepAngle = 220f,
                        useCenter = false,
                        style = stroke
                    )
                    val norm = (steeringAngleDeg / layout.gyroMaxAngleDeg.coerceAtLeast(15f)).coerceIn(-1f, 1f)
                    val rad = Math.toRadians((270.0 + norm * 90.0))
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.38f
                    drawLine(
                        color = RemotePadColors.Accent,
                        start = Offset(cx, cy),
                        end = Offset(cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat()),
                        strokeWidth = 8f,
                        cap = StrokeCap.Round
                    )
                }
                Text(
                    text = "Steer: ${"%.1f".format(steeringAngleDeg)}°",
                    color = RemotePadColors.Text,
                    fontFamily = FontFamily.Monospace,
                    fontSize = RemotePadType.BaseSize,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth(0.28f)) {
                    RpPrimaryButton("Recenter Wheel", onClick = onRecenter)
                }
            }
        }
    }
}
