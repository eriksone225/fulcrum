package com.remotepad.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

@Composable
fun UsbConnectSheet(
    onConnectUsb: (port: Int, pin: String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var port by remember { mutableStateOf("47901") }
    var pin by remember { mutableStateOf("") }
    var bridgeCheckText by remember { mutableStateOf("Not checked yet") }
    var bridgeReady by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemotePadColors.Bg)
            .padding(RemotePadSpace.Space4),
        verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3)
    ) {
        Text("USB Setup & Connect (S03)", color = RemotePadColors.Text, fontSize = RemotePadType.XlSize, fontWeight = FontWeight.Bold)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RemotePadRadius.Md))
                .background(RemotePadColors.Surface)
                .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Md))
                .padding(RemotePadSpace.Space4),
            verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
        ) {
            Text("Checklist", color = RemotePadColors.Text, fontWeight = FontWeight.SemiBold)
            Text("1. Plug a data-capable USB cable between phone and PC.", color = RemotePadColors.TextMuted, fontSize = RemotePadType.SmSize)
            Text("2. Enable Developer Options -> USB Debugging on Android.", color = RemotePadColors.TextMuted, fontSize = RemotePadType.SmSize)
            Text("3. Accept the RSA prompt and wait for PC Receiver 'Bridged' status.", color = RemotePadColors.TextMuted, fontSize = RemotePadType.SmSize)
            Text(
                bridgeCheckText,
                color = if (bridgeReady) RemotePadColors.Success else RemotePadColors.Warning,
                fontSize = RemotePadType.XsSize,
                fontFamily = FontFamily.Monospace
            )
        }

        RpSecondaryButton(
            text = "Test Localhost USB Bridge (127.0.0.1)",
            onClick = {
                val p = port.toIntOrNull() ?: 47901
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        runCatching {
                            Socket().use { it.connect(InetSocketAddress("127.0.0.1", p), 700) }
                            true
                        }.getOrDefault(false)
                    }
                    bridgeReady = ok
                    bridgeCheckText = if (ok) "Bridge reachable on 127.0.0.1:$p" else "Bridge unreachable on 127.0.0.1:$p"
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("Port") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = pin, onValueChange = { pin = it.take(6) }, label = { Text("6-digit PIN") }, modifier = Modifier.weight(1.5f), singleLine = true)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2), modifier = Modifier.fillMaxWidth()) {
            RpSecondaryButton("Back", onClick = onBack, modifier = Modifier.weight(1f))
            RpPrimaryButton(
                text = "Connect USB",
                onClick = { onConnectUsb(port.toIntOrNull() ?: 47901, pin.trim()) },
                enabled = pin.trim().length == 6,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
