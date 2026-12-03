package com.remotepad.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import com.remotepad.core.layouts.Layout
import com.remotepad.design.RemotePadColors
import com.remotepad.design.RemotePadRadius
import com.remotepad.design.RemotePadSpace
import com.remotepad.design.RemotePadType
import com.remotepad.ui.components.RpPrimaryButton
import com.remotepad.ui.components.RpSecondaryButton

@Composable
fun LayoutLibraryScreen(
    layouts: List<Layout>,
    activeLayoutId: String,
    onActivateLayout: (Layout) -> Unit,
    onCreateNew: () -> Unit,
    onDuplicateLayout: (Layout) -> Unit,
    onEditLayout: (Layout) -> Unit,
    onShareLayout: (Layout) -> Unit,
    onOpenImport: () -> Unit,
    onDeleteLayout: (Layout) -> Unit,
    onBack: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<Layout?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RemotePadColors.Bg)
            .padding(RemotePadSpace.Space4),
        verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space3)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Layout Library (S07)", color = RemotePadColors.Text, fontSize = RemotePadType.XlSize, fontWeight = FontWeight.Bold)
            RpSecondaryButton("Back", onClick = onBack)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2), modifier = Modifier.fillMaxWidth()) {
            RpPrimaryButton("New Layout", onClick = onCreateNew, modifier = Modifier.weight(1f))
            RpSecondaryButton("Import Link", onClick = onOpenImport, modifier = Modifier.weight(1f))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
        ) {
            items(layouts, key = { it.id }) { layout ->
                val isActive = layout.id == activeLayoutId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(RemotePadRadius.Md))
                        .background(RemotePadColors.Surface)
                        .border(1.dp, if (isActive) RemotePadColors.Accent else RemotePadColors.Border, RoundedCornerShape(RemotePadRadius.Md))
                        .padding(RemotePadSpace.Space4),
                    verticalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(layout.name, color = RemotePadColors.Text, fontWeight = FontWeight.SemiBold, fontSize = RemotePadType.BaseSize)
                            Text(
                                "${layout.category.uppercase()} · ${layout.controls.size} controls${if (layout.gyroEnabled) " · Gyro" else ""}",
                                color = RemotePadColors.TextMuted,
                                fontSize = RemotePadType.XsSize
                            )
                        }
                        if (isActive) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("ACTIVE", color = RemotePadColors.Success, fontWeight = FontWeight.Bold, fontSize = RemotePadType.XsSize)
                                RpPrimaryButton("Play", onClick = { onActivateLayout(layout) })
                            }
                        } else {
                            RpPrimaryButton("Use", onClick = { onActivateLayout(layout) })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(RemotePadSpace.Space2)) {
                        RpSecondaryButton("Edit", onClick = { onEditLayout(layout) })
                        RpSecondaryButton("Duplicate", onClick = { onDuplicateLayout(layout) })
                        RpSecondaryButton("Share", onClick = { onShareLayout(layout) })
                        if (layout.category != "builtin") {
                            RpPrimaryButton("Delete", onClick = { pendingDelete = layout }, danger = true)
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Layout?") },
            text = { Text("Remove \"${target.name}\" from your custom layouts?") },
            confirmButton = {
                RpPrimaryButton("Delete", onClick = {
                    onDeleteLayout(target)
                    pendingDelete = null
                }, danger = true)
            },
            dismissButton = {
                RpSecondaryButton("Cancel", onClick = { pendingDelete = null })
            }
        )
    }
}
