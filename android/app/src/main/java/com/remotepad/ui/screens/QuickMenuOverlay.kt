package com.remotepad.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.remotepad.core.layouts.AppSettings
import com.remotepad.core.layouts.Layout
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton
import com.remotepad.ui.components.RpToggleRow

@Composable
fun QuickMenuOverlay(
    layouts: List<Layout>,
    activeLayout: Layout,
    settings: AppSettings,
    onSelectLayout: (Layout) -> Unit,
    onRecenterGyro: () -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onOpenEditor: (Layout) -> Unit,
    onDisconnect: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RemotePadColors.Bg.copy(alpha = 0.72f))
            .clickable(onClick = onClose)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .widthIn(min = 280.dp, max = 360.dp)
                .background(RemotePadColors.SurfaceElevated)
                .border(1.dp, RemotePadColors.Border)
                .clickable(enabled = false) {}
                .padding(RemotePadSpace.Space4),
            verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quick Menu (S06)", color = RemotePadColors.Text, fontSize = RemotePadType.LgSize, fontWeight = FontWeight.Bold)
                RpSecondaryButton("Resume", onClick = onClose)
            }

            if (activeLayout.gyroEnabled) {
                RpPrimaryButton("Recenter Gyro Wheel", onClick = {
                    onRecenterGyro()
                    onClose()
                }, modifier = Modifier.fillMaxWidth())
            }

            RpToggleRow(
                label = "Touch Haptics",
                checked = settings.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Switch Layout", color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
            ) {
                items(layouts, key = { it.id }) { item ->
                    val selected = item.id == activeLayout.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(RemotePadRadius.Md))
                            .background(if (selected) RemotePadColors.Surface else RemotePadColors.Bg)
                            .border(1.dp, if (selected) RemotePadColors.Accent else RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Md))
                            .clickable {
                                onSelectLayout(item)
                                onClose()
                            }
                            .padding(RemotePadSpace.Space3),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.name, color = RemotePadColors.Text, fontWeight = FontWeight.SemiBold)
                        Text(if (selected) "ACTIVE" else item.category.uppercase(), color = if (selected) RemotePadColors.Accent else RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2), modifier = Modifier.fillMaxWidth()) {
                RpSecondaryButton("Edit Layout", onClick = { onOpenEditor(activeLayout) }, modifier = Modifier.weight(1f))
                RpPrimaryButton("Disconnect", onClick = onDisconnect, danger = true, modifier = Modifier.weight(1f))
            }
        }
    }
}
