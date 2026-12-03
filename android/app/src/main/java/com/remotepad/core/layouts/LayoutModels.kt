package com.remotepad.core.layouts

enum class ControlType(val wireName: String) {
    STICK("stick"),
    DPAD("dpad"),
    BUTTON("button"),
    TRIGGER("trigger"),
    PEDAL("pedal"),
    PADDLE("paddle"),
    TOGGLE("toggle"),
    SLIDER("slider");

    companion object {
        fun fromWire(value: String): ControlType =
            entries.firstOrNull { it.wireName == value } ?: BUTTON
    }
}

enum class ControlBinding(val wireName: String) {
    A("A"),
    B("B"),
    X("X"),
    Y("Y"),
    LB("LB"),
    RB("RB"),
    LT("LT"),
    RT("RT"),
    LS("LS"),
    RS("RS"),
    DPAD("DPAD"),
    START("START"),
    BACK("BACK"),
    GUIDE("GUIDE"),
    STEER("STEER"),
    AUX1("AUX1"),
    AUX2("AUX2");

    companion object {
        fun fromWire(value: String): ControlBinding? =
            entries.firstOrNull { it.wireName == value }
    }
}

enum class ControlShape(val wireName: String) {
    CIRCLE("circle"),
    RECT("rect"),
    PILL("pill");

    companion object {
        fun fromWire(value: String): ControlShape =
            entries.firstOrNull { it.wireName == value } ?: CIRCLE
    }
}

data class LayoutControl(
    val id: String,
    val layoutId: String,
    val controlType: ControlType,
    val binding: ControlBinding,
    val xPct: Float,
    val yPct: Float,
    val widthPct: Float,
    val heightPct: Float,
    val shape: ControlShape = ControlShape.CIRCLE,
    val cornerRadius: Float = 0.5f,
    val colorHex: String = "#60A5FA",
    val opacity: Float = 0.85f,
    val label: String = binding.wireName,
    val zIndex: Int = 0
)

data class Layout(
    val id: String,
    val name: String,
    val category: String = "custom",
    val gyroEnabled: Boolean = false,
    val gyroMaxAngleDeg: Float = 45f,
    val schemaVersion: Int = 1,
    val isDefault: Boolean = false,
    val controls: List<LayoutControl> = emptyList()
)

data class AppSettings(
    val hapticsEnabled: Boolean = true,
    val hapticsStrength: Float = 0.7f,
    val stickDeadzone: Float = 0.08f,
    val stickSensitivity: Float = 1.0f,
    val gyroSensitivity: Float = 1.0f,
    val gyroDeadzoneDeg: Float = 2.0f,
    val gyroInvert: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val immersiveMode: Boolean = true,
    val preferredSlot: Int? = null
)

data class SavedHost(
    val id: String,
    val name: String,
    val lanIp: String,
    val tcpPort: Int,
    val udpPort: Int
)
