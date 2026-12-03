package com.remotepad.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.remotepad.core.layouts.Layout
import com.remotepad.core.layouts.LayoutShareCodec
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton

@Composable
fun ShareImportLayoutSheet(
    layoutToShare: Layout?,
    initialImportUrl: String?,
    onImportSaved: (Layout, String) -> Unit,
    onExportRecorded: (Layout, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val shareResult = remember(layoutToShare?.id) {
        layoutToShare?.let { runCatching { LayoutShareCodec.encode(it) } }
    }
    val shareUrl = shareResult?.getOrNull()
    val qrBmp = remember(shareUrl) {
        shareUrl?.let { LayoutShareCodec.renderQrBitmap(it, 360) }
    }

    var importInput by remember(initialImportUrl) { mutableStateOf(initialImportUrl ?: "") }
    val previewResult = remember(importInput) {
        if (importInput.isBlank()) null else LayoutShareCodec.decode(importInput)
    }
    var statusBanner by remember { mutableStateOf<String?>(null) }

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
            Text("Share & Import Layout (S09)", color = RemotePadColors.Text, fontSize = RemotePadType.XlSize, fontWeight = FontWeight.Bold)
            RpSecondaryButton("Back", onClick = onBack)
        }

        if (layoutToShare != null && shareUrl != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(RemotePadRadius.Lg))
                    .background(RemotePadColors.Surface)
                    .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Lg))
                    .padding(RemotePadSpace.Space4),
                verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Share \"${layoutToShare.name}\"", color = RemotePadColors.Text, fontWeight = FontWeight.SemiBold)
                if (qrBmp != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(RemotePadRadius.Sm))
                            .background(RemotePadColors.QrBg)
                            .padding(RemotePadSpace.Space2)
                    ) {
                        Image(bitmap = qrBmp.asImageBitmap(), contentDescription = "Shared layout QR code", modifier = Modifier.size(180.dp))
                    }
                }
                Text(
                    shareUrl.take(120) + if (shareUrl.length > 120) "..." else "",
                    color = RemotePadColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = RemotePadType.XsSize
                )
                Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2), modifier = Modifier.fillMaxWidth()) {
                    RpSecondaryButton("Copy Link", onClick = {
                        clipboard.setText(AnnotatedString(shareUrl))
                        onExportRecorded(layoutToShare, shareUrl)
                        statusBanner = "Copied share link (${shareUrl.length} chars)."
                    }, modifier = Modifier.weight(1f))
                    RpPrimaryButton("Share", onClick = {
                        onExportRecorded(layoutToShare, shareUrl)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareUrl)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share RemotePad Layout"))
                    }, modifier = Modifier.weight(1f))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RemotePadRadius.Lg))
                .background(RemotePadColors.Surface)
                .border(1.dp, RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Lg))
                .padding(RemotePadSpace.Space4),
            verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3)
        ) {
            Text("Import from Link", color = RemotePadColors.Text, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = importInput,
                onValueChange = { importInput = it },
                label = { Text("Paste remotepad://layout/v1/...") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4
            )
            previewResult?.onSuccess { decoded ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(RemotePadRadius.Md))
                        .background(RemotePadColors.SurfaceElevated)
                        .border(1.dp, RemotePadColors.Success, RoundedCornerShape(RemotePadRadius.Md))
                        .padding(RemotePadSpace.Space3),
                    verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
                ) {
                    Text("Preview: ${decoded.name}", color = RemotePadColors.Success, fontWeight = FontWeight.Bold)
                    Text("${decoded.controls.size} controls · Gyro: ${if (decoded.gyroEnabled) "On" else "Off"}", color = RemotePadColors.TextMuted, fontSize = RemotePadType.SmSize)
                    RpPrimaryButton("Save to My Layouts", onClick = {
                        onImportSaved(decoded, importInput.trim())
                        statusBanner = "Imported \"${decoded.name}\"."
                    }, modifier = Modifier.fillMaxWidth())
                }
            }?.onFailure { err ->
                Text(
                    "Invalid layout link: ${err.message}",
                    color = RemotePadColors.Danger,
                    fontSize = RemotePadType.SmSize
                )
            }
        }

        statusBanner?.let {
            Text(it, color = RemotePadColors.Success, fontSize = RemotePadType.SmSize)
        }
    }
}
