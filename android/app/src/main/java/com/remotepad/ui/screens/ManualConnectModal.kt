package com.remotepad.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.remotepad.core.network.PairUriParser
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.QrCameraScanner
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton

@Composable
fun ManualConnectModal(
    initialIp: String,
    initialPort: Int,
    initialName: String,
    initialPin: String = "",
    isConnecting: Boolean = false,
    connectionError: String? = null,
    onConnect: (ip: String, port: Int, pin: String, name: String) -> Unit,
    onBack: () -> Unit
) {
    var ip by remember(initialIp) { mutableStateOf(initialIp.ifBlank { "192.168.1.10" }) }
    var port by remember(initialPort) { mutableStateOf(initialPort.toString()) }
    var pin by remember(initialPin) { mutableStateOf(initialPin) }
    var qrUri by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var errorText by remember(connectionError) { mutableStateOf(connectionError) }

    BackHandler(enabled = showScanner) {
        showScanner = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemotePadColors.Bg)
            .padding(RemotePadSpace.Space4)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3)
    ) {
        Text("Connect by QR or IP (S02)", color = RemotePadColors.Text, fontSize = RemotePadType.XlSize, fontWeight = FontWeight.Bold)
        Text("Point at the QR code in Fulcrum Receiver, or enter the IP and 6-digit PIN.", color = RemotePadColors.TextMuted, fontSize = RemotePadType.SmSize)

        RpPrimaryButton(
            text = if (showScanner) "Close Camera Scanner" else "Scan PC QR Code",
            onClick = { showScanner = !showScanner },
            modifier = Modifier.fillMaxWidth()
        )

        if (showScanner) {
            QrCameraScanner(
                onQrScanned = { raw ->
                    qrUri = raw
                    PairUriParser.parse(raw).onSuccess { parsed ->
                        ip = parsed.ip
                        port = parsed.port.toString()
                        pin = parsed.pin
                        errorText = null
                        showScanner = false
                        onConnect(parsed.ip, parsed.port, parsed.pin, initialName.ifBlank { parsed.ip })
                    }.onFailure { err ->
                        errorText = "Scanned QR invalid: ${err.message}"
                        showScanner = false
                    }
                }
            )
        }

        OutlinedTextField(
            value = qrUri,
            onValueChange = { raw ->
                qrUri = raw
                if (raw.startsWith("remotepad://pair")) {
                    PairUriParser.parse(raw).onSuccess { parsed ->
                        ip = parsed.ip
                        port = parsed.port.toString()
                        pin = parsed.pin
                        errorText = null
                    }.onFailure { err ->
                        errorText = err.message
                    }
                }
            },
            label = { Text("Paste remotepad://pair?... QR payload (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = ip,
                onValueChange = { ip = it },
                label = { Text("PC LAN IP") },
                modifier = Modifier.weight(2f),
                singleLine = true
            )
            OutlinedTextField(
                value = port,
                onValueChange = { port = it },
                label = { Text("TCP Port") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.take(6) },
            label = { Text("6-digit Pairing PIN") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText!!,
                color = RemotePadColors.Danger,
                fontSize = RemotePadType.SmSize,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(RemotePadRadius.Sm))
                    .background(RemotePadColors.SurfaceElevated)
                    .border(1.dp, RemotePadColors.Danger, RoundedCornerShape(RemotePadRadius.Sm))
                    .padding(RemotePadSpace.Space3)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2), modifier = Modifier.fillMaxWidth()) {
            RpSecondaryButton("Back", onClick = onBack, modifier = Modifier.weight(1f))
            RpPrimaryButton(
                text = if (isConnecting) "Pairing..." else "Pair & Play",
                enabled = !isConnecting,
                onClick = {
                    val p = port.toIntOrNull()
                    when {
                        ip.isBlank() -> errorText = "Enter a valid IPv4 address."
                        p == null || p !in 1024..65535 -> errorText = "Port must be between 1024 and 65535."
                        pin.trim().length != 6 -> errorText = "Enter the 6-digit PIN from the PC Receiver."
                        else -> {
                            errorText = null
                            onConnect(ip.trim(), p, pin.trim(), initialName.ifBlank { ip.trim() })
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
