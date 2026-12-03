package com.remotepad.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Design tokens for Fulcrum Android (Arcade Violet palette, 1:1 with replica/design/tokens.json). */
object RemotePadColors {
    val Bg = Color(0xFF0B0A14)
    val Surface = Color(0xFF141224)
    val SurfaceElevated = Color(0xFF1F1C34)
    val Border = Color(0xFF2E2A4A)
    val BorderInput = Color(0xFF756E9E)
    val Text = Color(0xFFF5F3FF)
    val TextMuted = Color(0xFFACA6C8)
    val Accent = Color(0xFFA78BFA)
    val OnAccent = Color(0xFF0B0A14)
    val Danger = Color(0xFFFB7185)
    val OnDanger = Color(0xFF0B0A14)
    val Success = Color(0xFF34D399)
    val OnSuccess = Color(0xFF0B0A14)
    val Warning = Color(0xFFFBBF24)
    val OnWarning = Color(0xFF0B0A14)
    val PadCanvas = Color(0xFF06050B)
    val PadControl = Color(0xFF1B1830)
    val PadControlActive = Color(0xFF312B54)
    val PadStroke = Color(0xFF8B82B8)
    val QrBg = Color(0xFFFFFFFF)
    val QrFg = Color(0xFF0B0A14)
    val BtnA = Color(0xFF34D399)
    val BtnB = Color(0xFFFB7185)
    val BtnX = Color(0xFF60A5FA)
    val BtnY = Color(0xFFFBBF24)
    val Slot1 = Color(0xFFA78BFA)
    val Slot2 = Color(0xFF34D399)
    val Slot3 = Color(0xFFFBBF24)
    val Slot4 = Color(0xFF38BDF8)
}

object RemotePadSpace {
    val Space0 = 0.dp
    val Space1 = 4.dp
    val Space2 = 8.dp
    val Space3 = 12.dp
    val Space4 = 16.dp
    val Space5 = 24.dp
    val Space6 = 32.dp
    val Space7 = 48.dp
    val Space8 = 64.dp
    val MinTouchTarget = 48.dp
    val LandscapeSafePadding = 16.dp
}

object RemotePadRadius {
    val Sm = 6.dp
    val Md = 10.dp
    val Lg = 16.dp
    val Pill = 999.dp
}

object RemotePadType {
    val XsSize = 12.sp
    val XsLine = 16.sp
    val SmSize = 14.sp
    val SmLine = 20.sp
    val BaseSize = 16.sp
    val BaseLine = 24.sp
    val LgSize = 20.sp
    val LgLine = 28.sp
    val XlSize = 28.sp
    val XlLine = 34.sp
    val DisplaySize = 40.sp
    val DisplayLine = 44.sp
}

object RemotePadMotion {
    const val FastMs = 100
    const val BaseMs = 180
}
