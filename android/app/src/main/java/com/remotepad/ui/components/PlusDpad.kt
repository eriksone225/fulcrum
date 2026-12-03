package com.remotepad.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.remotepad.core.protocol.ButtonsMask
import com.remotepad.design.RemotePadColors

/**
 * Xbox-style plus-shaped (+) D-Pad rendered with design tokens only.
 */
@Composable
fun PlusDpad(
    activeMask: Int,
    accentColor: Color = RemotePadColors.Accent,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val armThickness = minOf(w, h) * 0.34f
        val armX = (w - armThickness) / 2f
        val armY = (h - armThickness) / 2f
        val r = minOf(w, h) * 0.08f
        val strokePx = 1.5.dp.toPx()

        // Plus silhouette path (clean continuous cross outline)
        val crossPath = Path().apply {
            moveTo(armX + r, 0f)
            lineTo(armX + armThickness - r, 0f)
            quadraticTo(armX + armThickness, 0f, armX + armThickness, r)
            lineTo(armX + armThickness, armY)
            lineTo(w - r, armY)
            quadraticTo(w, armY, w, armY + r)
            lineTo(w, armY + armThickness - r)
            quadraticTo(w, armY + armThickness, w - r, armY + armThickness)
            lineTo(armX + armThickness, armY + armThickness)
            lineTo(armX + armThickness, h - r)
            quadraticTo(armX + armThickness, h, armX + armThickness - r, h)
            lineTo(armX + r, h)
            quadraticTo(armX, h, armX, h - r)
            lineTo(armX, armY + armThickness)
            lineTo(r, armY + armThickness)
            quadraticTo(0f, armY + armThickness, 0f, armY + armThickness - r)
            lineTo(0f, armY + r)
            quadraticTo(0f, armY, r, armY)
            lineTo(armX, armY)
            lineTo(armX, r)
            quadraticTo(armX, 0f, armX + r, 0f)
            close()
        }

        drawPath(crossPath, color = RemotePadColors.PadControl)

        // Highlight pressed arms
        if ((activeMask and ButtonsMask.DPAD_UP) != 0) {
            drawRoundRect(
                color = RemotePadColors.PadControlActive,
                topLeft = Offset(armX, 0f),
                size = Size(armThickness, armY + armThickness * 0.2f),
                cornerRadius = CornerRadius(r, r)
            )
        }
        if ((activeMask and ButtonsMask.DPAD_DOWN) != 0) {
            drawRoundRect(
                color = RemotePadColors.PadControlActive,
                topLeft = Offset(armX, armY + armThickness * 0.8f),
                size = Size(armThickness, h - (armY + armThickness * 0.8f)),
                cornerRadius = CornerRadius(r, r)
            )
        }
        if ((activeMask and ButtonsMask.DPAD_LEFT) != 0) {
            drawRoundRect(
                color = RemotePadColors.PadControlActive,
                topLeft = Offset(0f, armY),
                size = Size(armX + armThickness * 0.2f, armThickness),
                cornerRadius = CornerRadius(r, r)
            )
        }
        if ((activeMask and ButtonsMask.DPAD_RIGHT) != 0) {
            drawRoundRect(
                color = RemotePadColors.PadControlActive,
                topLeft = Offset(armX + armThickness * 0.8f, armY),
                size = Size(w - (armX + armThickness * 0.8f), armThickness),
                cornerRadius = CornerRadius(r, r)
            )
        }

        drawPath(
            crossPath,
            color = if (activeMask != 0) accentColor else RemotePadColors.PadStroke,
            style = Stroke(width = strokePx)
        )

        // Concave center pivot circle
        val center = Offset(w / 2f, h / 2f)
        drawCircle(
            color = RemotePadColors.PadCanvas,
            radius = armThickness * 0.28f,
            center = center
        )
        drawCircle(
            color = RemotePadColors.PadStroke,
            radius = armThickness * 0.28f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        // Directional chevron/triangles on each arm
        val tri = armThickness * 0.18f
        drawDirectionTriangle(
            center = Offset(w / 2f, armY * 0.45f),
            dx = 0f, dy = -1f, size = tri,
            color = if ((activeMask and ButtonsMask.DPAD_UP) != 0) accentColor else RemotePadColors.TextMuted
        )
        drawDirectionTriangle(
            center = Offset(w / 2f, h - armY * 0.45f),
            dx = 0f, dy = 1f, size = tri,
            color = if ((activeMask and ButtonsMask.DPAD_DOWN) != 0) accentColor else RemotePadColors.TextMuted
        )
        drawDirectionTriangle(
            center = Offset(armX * 0.45f, h / 2f),
            dx = -1f, dy = 0f, size = tri,
            color = if ((activeMask and ButtonsMask.DPAD_LEFT) != 0) accentColor else RemotePadColors.TextMuted
        )
        drawDirectionTriangle(
            center = Offset(w - armX * 0.45f, h / 2f),
            dx = 1f, dy = 0f, size = tri,
            color = if ((activeMask and ButtonsMask.DPAD_RIGHT) != 0) accentColor else RemotePadColors.TextMuted
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDirectionTriangle(
    center: Offset,
    dx: Float,
    dy: Float,
    size: Float,
    color: Color
) {
    val px = -dy
    val py = dx
    val path = Path().apply {
        moveTo(center.x + dx * size, center.y + dy * size)
        lineTo(center.x - dx * size * 0.6f + px * size * 0.85f, center.y - dy * size * 0.6f + py * size * 0.85f)
        lineTo(center.x - dx * size * 0.6f - px * size * 0.85f, center.y - dy * size * 0.6f - py * size * 0.85f)
        close()
    }
    drawPath(path, color = color)
}
