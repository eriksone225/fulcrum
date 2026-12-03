package com.remotepad.core.layouts

object DefaultPresets {
    const val XBOX_STANDARD_ID = "preset-xbox-standard"
    const val RACING_WHEEL_ID = "preset-racing-wheel"
    const val RETRO_DPAD_ID = "preset-retro-dpad"

    fun all(): List<Layout> = listOf(
        xboxStandard(),
        racingWheel(),
        retroDpad()
    )

    /**
     * Standard Xbox controller layout mapped to landscape touch:
     * - Top-left: LT, LB
     * - Top-center: BACK, GUIDE, START
     * - Top-right: RB, RT
     * - Left half: Left Stick upper-left, D-Pad lower-left/inner, LS bottom-left
     * - Right half: ABXY diamond upper-right, Right Stick lower-right/inner, RS bottom-right
     */
    fun xboxStandard(): Layout = Layout(
        id = XBOX_STANDARD_ID,
        name = "Xbox Standard",
        category = "builtin",
        gyroEnabled = false,
        gyroMaxAngleDeg = 45f,
        isDefault = true,
        controls = listOf(
            // Shoulder Triggers & Bumpers
            LayoutControl("xb-lt", XBOX_STANDARD_ID, ControlType.TRIGGER, ControlBinding.LT, 0.04f, 0.05f, 0.09f, 0.12f, ControlShape.PILL, 0.8f, "#60A5FA", 0.9f, "LT", 1),
            LayoutControl("xb-lb", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.LB, 0.14f, 0.05f, 0.09f, 0.12f, ControlShape.PILL, 0.8f, "#94A3B8", 0.9f, "LB", 1),
            LayoutControl("xb-rb", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.RB, 0.76f, 0.05f, 0.09f, 0.12f, ControlShape.PILL, 0.8f, "#94A3B8", 0.9f, "RB", 1),
            LayoutControl("xb-rt", XBOX_STANDARD_ID, ControlType.TRIGGER, ControlBinding.RT, 0.86f, 0.05f, 0.09f, 0.12f, ControlShape.PILL, 0.8f, "#60A5FA", 0.9f, "RT", 1),

            // Center View / Guide / Menu
            LayoutControl("xb-back", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.BACK, 0.38f, 0.06f, 0.08f, 0.10f, ControlShape.PILL, 0.8f, "#94A3B8", 0.85f, "VIEW", 1),
            LayoutControl("xb-guide", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.GUIDE, 0.47f, 0.05f, 0.07f, 0.12f, ControlShape.CIRCLE, 1.0f, "#60A5FA", 0.9f, "HOME", 1),
            LayoutControl("xb-start", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.START, 0.56f, 0.06f, 0.08f, 0.10f, ControlShape.PILL, 0.8f, "#94A3B8", 0.85f, "MENU", 1),

            // Left Half: Left Stick upper-left, D-Pad lower-left/inner, LS bottom-left
            LayoutControl("xb-ls-stick", XBOX_STANDARD_ID, ControlType.STICK, ControlBinding.LS, 0.06f, 0.25f, 0.20f, 0.38f, ControlShape.CIRCLE, 1.0f, "#60A5FA", 0.88f, "LS", 2),
            LayoutControl("xb-dpad", XBOX_STANDARD_ID, ControlType.DPAD, ControlBinding.DPAD, 0.23f, 0.56f, 0.18f, 0.36f, ControlShape.RECT, 0.3f, "#94A3B8", 0.88f, "D-PAD", 2),
            LayoutControl("xb-ls-click", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.LS, 0.04f, 0.78f, 0.08f, 0.13f, ControlShape.CIRCLE, 1.0f, "#64748B", 0.82f, "L3", 1),

            // Right Half: ABXY diamond upper-right, Right Stick lower-right/inner, RS bottom-right
            LayoutControl("xb-y", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.Y, 0.80f, 0.22f, 0.08f, 0.14f, ControlShape.CIRCLE, 1.0f, "#FBBF24", 0.92f, "Y", 3),
            LayoutControl("xb-x", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.X, 0.72f, 0.36f, 0.08f, 0.14f, ControlShape.CIRCLE, 1.0f, "#60A5FA", 0.92f, "X", 3),
            LayoutControl("xb-b", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.B, 0.88f, 0.36f, 0.08f, 0.14f, ControlShape.CIRCLE, 1.0f, "#F87171", 0.92f, "B", 3),
            LayoutControl("xb-a", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.A, 0.80f, 0.50f, 0.08f, 0.14f, ControlShape.CIRCLE, 1.0f, "#34D399", 0.92f, "A", 3),
            LayoutControl("xb-rs-stick", XBOX_STANDARD_ID, ControlType.STICK, ControlBinding.RS, 0.59f, 0.56f, 0.20f, 0.38f, ControlShape.CIRCLE, 1.0f, "#34D399", 0.88f, "RS", 2),
            LayoutControl("xb-rs-click", XBOX_STANDARD_ID, ControlType.BUTTON, ControlBinding.RS, 0.88f, 0.78f, 0.08f, 0.13f, ControlShape.CIRCLE, 1.0f, "#64748B", 0.82f, "R3", 1)
        )
    )

    fun racingWheel(): Layout = Layout(
        id = RACING_WHEEL_ID,
        name = "Racing Wheel (Gyro)",
        category = "builtin",
        gyroEnabled = true,
        gyroMaxAngleDeg = 45f,
        isDefault = false,
        controls = listOf(
            LayoutControl("rw-back", RACING_WHEEL_ID, ControlType.BUTTON, ControlBinding.BACK, 0.38f, 0.05f, 0.09f, 0.11f, ControlShape.PILL, 0.8f, "#94A3B8", 0.85f, "VIEW", 1),
            LayoutControl("rw-start", RACING_WHEEL_ID, ControlType.BUTTON, ControlBinding.START, 0.53f, 0.05f, 0.09f, 0.11f, ControlShape.PILL, 0.8f, "#94A3B8", 0.85f, "MENU", 1),
            LayoutControl("rw-paddle-l", RACING_WHEEL_ID, ControlType.PADDLE, ControlBinding.LB, 0.05f, 0.14f, 0.14f, 0.18f, ControlShape.RECT, 0.3f, "#60A5FA", 0.9f, "SHIFT -", 2),
            LayoutControl("rw-paddle-r", RACING_WHEEL_ID, ControlType.PADDLE, ControlBinding.RB, 0.81f, 0.14f, 0.14f, 0.18f, ControlShape.RECT, 0.3f, "#60A5FA", 0.9f, "SHIFT +", 2),
            LayoutControl("rw-brake", RACING_WHEEL_ID, ControlType.PEDAL, ControlBinding.LT, 0.05f, 0.42f, 0.16f, 0.48f, ControlShape.RECT, 0.25f, "#F87171", 0.92f, "BRAKE", 2),
            LayoutControl("rw-gas", RACING_WHEEL_ID, ControlType.PEDAL, ControlBinding.RT, 0.79f, 0.42f, 0.16f, 0.48f, ControlShape.RECT, 0.25f, "#34D399", 0.92f, "THROTTLE", 2),
            LayoutControl("rw-handbrake", RACING_WHEEL_ID, ControlType.BUTTON, ControlBinding.B, 0.25f, 0.68f, 0.11f, 0.19f, ControlShape.CIRCLE, 1.0f, "#FBBF24", 0.9f, "E-BRAKE", 2),
            LayoutControl("rw-nitro", RACING_WHEEL_ID, ControlType.BUTTON, ControlBinding.A, 0.64f, 0.68f, 0.11f, 0.19f, ControlShape.CIRCLE, 1.0f, "#60A5FA", 0.9f, "NITRO", 2)
        )
    )

    fun retroDpad(): Layout = Layout(
        id = RETRO_DPAD_ID,
        name = "Retro D-Pad",
        category = "builtin",
        gyroEnabled = false,
        gyroMaxAngleDeg = 45f,
        isDefault = false,
        controls = listOf(
            LayoutControl("rt-lb", RETRO_DPAD_ID, ControlType.BUTTON, ControlBinding.LB, 0.04f, 0.06f, 0.12f, 0.13f, ControlShape.PILL, 0.8f, "#94A3B8", 0.9f, "L", 1),
            LayoutControl("rt-rb", RETRO_DPAD_ID, ControlType.BUTTON, ControlBinding.RB, 0.84f, 0.06f, 0.12f, 0.13f, ControlShape.PILL, 0.8f, "#94A3B8", 0.9f, "R", 1),
            LayoutControl("rt-back", RETRO_DPAD_ID, ControlType.BUTTON, ControlBinding.BACK, 0.37f, 0.78f, 0.11f, 0.12f, ControlShape.PILL, 0.8f, "#94A3B8", 0.88f, "SELECT", 1),
            LayoutControl("rt-start", RETRO_DPAD_ID, ControlType.BUTTON, ControlBinding.START, 0.52f, 0.78f, 0.11f, 0.12f, ControlShape.PILL, 0.8f, "#94A3B8", 0.88f, "START", 1),
            LayoutControl("rt-dpad", RETRO_DPAD_ID, ControlType.DPAD, ControlBinding.DPAD, 0.07f, 0.30f, 0.25f, 0.50f, ControlShape.RECT, 0.3f, "#94A3B8", 0.92f, "D-PAD", 2),
            LayoutControl("rt-y", RETRO_DPAD_ID, ControlType.BUTTON, ControlBinding.Y, 0.76f, 0.28f, 0.09f, 0.16f, ControlShape.CIRCLE, 1.0f, "#FBBF24", 0.92f, "Y", 3),
            LayoutControl("rt-x", RETRO_DPAD_ID, ControlType.BUTTON, ControlBinding.X, 0.66f, 0.44f, 0.09f, 0.16f, ControlShape.CIRCLE, 1.0f, "#60A5FA", 0.92f, "X", 3),
            LayoutControl("rt-b", RETRO_DPAD_ID, ControlType.BUTTON, ControlBinding.B, 0.86f, 0.44f, 0.09f, 0.16f, ControlShape.CIRCLE, 1.0f, "#F87171", 0.92f, "B", 3),
            LayoutControl("rt-a", RETRO_DPAD_ID, ControlType.BUTTON, ControlBinding.A, 0.76f, 0.60f, 0.09f, 0.16f, ControlShape.CIRCLE, 1.0f, "#34D399", 0.92f, "A", 3)
        )
    )
}
