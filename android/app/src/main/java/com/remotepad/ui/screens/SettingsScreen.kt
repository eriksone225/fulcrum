package com.remotepad.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.remotepad.core.layouts.AppSettings
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton
import com.remotepad.ui.components.RpSliderField
import com.remotepad.ui.components.RpToggleRow
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    initial: AppSettings,
    onSave: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    var draft by remember { mutableStateOf(initial) }
    var savedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemotePadColors.Bg)
            .padding(RemotePadSpace.Space4)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Controller Settings (S10)", color = RemotePadColors.Text, fontSize = RemotePadType.XlSize, fontWeight = FontWeight.Bold)
            RpSecondaryButton("Back", onClick = onBack)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RemotePadRadius.Lg))
                .background(RemotePadColors.Surface)
                .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Lg))
                .padding(RemotePadSpace.Space4),
            verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
        ) {
            RpToggleRow("Touch Haptics", draft.hapticsEnabled, onCheckedChange = { draft = draft.copy(hapticsEnabled = it) })
            RpSliderField("Haptic Strength", "${(draft.hapticsStrength * 100).roundToInt()}%", draft.hapticsStrength, 0f..1f) {
                draft = draft.copy(hapticsStrength = it)
            }
            RpSliderField("Stick Deadzone", "${(draft.stickDeadzone * 100).roundToInt()}%", draft.stickDeadzone, 0f..0.35f) {
                draft = draft.copy(stickDeadzone = it)
            }
            RpSliderField("Stick Sensitivity", "${"%.2f".format(draft.stickSensitivity)}x", draft.stickSensitivity, 0.5f..2.0f) {
                draft = draft.copy(stickSensitivity = it)
            }
            RpSliderField("Gyro Sensitivity", "${"%.2f".format(draft.gyroSensitivity)}x", draft.gyroSensitivity, 0.5f..2.5f) {
                draft = draft.copy(gyroSensitivity = it)
            }
            RpSliderField("Gyro Deadzone", "${"%.1f".format(draft.gyroDeadzoneDeg)}°", draft.gyroDeadzoneDeg, 0f..10f) {
                draft = draft.copy(gyroDeadzoneDeg = it)
            }
            RpToggleRow("Invert Gyro Steering", draft.gyroInvert, onCheckedChange = { draft = draft.copy(gyroInvert = it) })
            RpToggleRow("Keep Screen Awake", draft.keepScreenAwake, onCheckedChange = { draft = draft.copy(keepScreenAwake = it) })
            RpToggleRow("Immersive Fullscreen Play", draft.immersiveMode, onCheckedChange = { draft = draft.copy(immersiveMode = it) })

            Text("Preferred Player Slot", color = RemotePadColors.TextMuted, fontSize = RemotePadType.XsSize)
            Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)) {
                listOf<Int?>(null, 1, 2, 3, 4).forEach { slot ->
                    val label = slot?.let { "P$it" } ?: "Auto"
                    if (draft.preferredSlot == slot) {
                        RpPrimaryButton(label, onClick = { draft = draft.copy(preferredSlot = slot) })
                    } else {
                        RpSecondaryButton(label, onClick = { draft = draft.copy(preferredSlot = slot) })
                    }
                }
            }
        }

        RpPrimaryButton("Save Settings", onClick = {
            onSave(draft)
            savedBanner = true
        }, modifier = Modifier.fillMaxWidth())

        if (savedBanner) {
            Text("Settings saved.", color = RemotePadColors.Success, fontSize = RemotePadType.SmSize)
        }
    }
}
