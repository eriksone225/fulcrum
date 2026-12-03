package com.remotepad.core.storage

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.remotepad.core.layouts.AppSettings
import com.remotepad.core.layouts.ControlBinding
import com.remotepad.core.layouts.ControlShape
import com.remotepad.core.layouts.ControlType
import com.remotepad.core.layouts.DefaultPresets
import com.remotepad.core.layouts.Layout
import com.remotepad.core.layouts.LayoutControl
import com.remotepad.core.layouts.LayoutPersistence
import com.remotepad.core.layouts.SavedHost

class RemotePadDatabase(context: Context) : SQLiteOpenHelper(context, "remotepad_android.db", null, 1) {

    companion object {
        const val PROFILE_ID = "android-local"
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        val statements = listOf(
            """
            create table local_profiles (
              id text primary key,
              role text not null check (role in ('android_client', 'windows_host')),
              display_name text not null,
              pairing_secret_hash text not null,
              created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
            )
            """.trimIndent(),
            """
            create table host_devices (
              id text primary key,
              profile_id text not null references local_profiles(id) on delete cascade,
              name text not null,
              lan_ip text,
              tcp_port integer not null default 47901,
              udp_port integer not null default 47902,
              usb_serial text,
              pairing_token text,
              supports_xinput integer not null default 1,
              supports_ds4 integer not null default 0,
              is_trusted integer not null default 0,
              last_seen_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
            )
            """.trimIndent(),
            """
            create table layouts (
              id text primary key,
              profile_id text not null references local_profiles(id) on delete cascade,
              name text not null,
              category text not null default 'custom' check (category in ('builtin', 'custom', 'imported')),
              orientation text not null default 'landscape',
              gyro_enabled integer not null default 0,
              gyro_max_angle_deg real not null default 45.0,
              schema_version integer not null default 1,
              is_default integer not null default 0,
              created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
            )
            """.trimIndent(),
            """
            create unique index ux_layouts_single_default on layouts (profile_id) where is_default = 1
            """.trimIndent(),
            """
            create table layout_controls (
              id text primary key,
              layout_id text not null references layouts(id) on delete cascade,
              control_type text not null,
              binding text not null,
              x_pct real not null,
              y_pct real not null,
              width_pct real not null,
              height_pct real not null,
              shape text not null default 'circle',
              corner_radius real not null default 0.5,
              color_hex text not null default '#60A5FA',
              opacity real not null default 0.85,
              label text not null default '',
              z_index integer not null default 0,
              config_json text not null default '{}',
              created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
            )
            """.trimIndent(),
            """
            create table shared_layout_history (
              id text primary key,
              profile_id text not null references local_profiles(id) on delete cascade,
              layout_id text references layouts(id) on delete set null,
              direction text not null check (direction in ('exported', 'imported')),
              schema_version integer not null,
              payload_hash text not null,
              share_url text not null,
              created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
            )
            """.trimIndent(),
            """
            create unique index ux_shared_layout_history_dedup on shared_layout_history (profile_id, direction, payload_hash)
            """.trimIndent(),
            """
            create table pairing_sessions (
              id text primary key,
              profile_id text not null references local_profiles(id) on delete cascade,
              host_id text references host_devices(id) on delete set null,
              client_device_id text not null,
              client_device_name text not null,
              transport text not null,
              player_slot integer not null,
              emulation_mode text not null default 'xbox360',
              status text not null default 'pairing',
              ping_ms integer not null default 0,
              packet_rate_hz integer not null default 0,
              connected_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              disconnected_at text,
              created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
            )
            """.trimIndent(),
            """
            create table app_settings (
              id text primary key,
              profile_id text not null unique references local_profiles(id) on delete cascade,
              haptics_enabled integer not null default 1,
              haptics_strength real not null default 0.7,
              stick_deadzone real not null default 0.08,
              stick_sensitivity real not null default 1.0,
              gyro_sensitivity real not null default 1.0,
              gyro_deadzone_deg real not null default 2.0,
              gyro_invert integer not null default 0,
              keep_screen_awake integer not null default 1,
              immersive_mode integer not null default 1,
              preferred_slot integer,
              pc_tcp_port integer not null default 47901,
              pc_udp_port integer not null default 47902,
              pc_minimize_to_tray integer not null default 1,
              pc_auto_start integer not null default 0,
              pc_emulation_mode text not null default 'xbox360',
              pc_usb_bridge_enabled integer not null default 1,
              created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
              updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
            )
            """.trimIndent()
        )
        statements.forEach { db.execSQL(it) }

        db.execSQL(
            "INSERT INTO local_profiles (id, role, display_name, pairing_secret_hash) VALUES (?, 'android_client', 'Android Phone', 'local')",
            arrayOf(PROFILE_ID)
        )
        db.execSQL(
            "INSERT INTO app_settings (id, profile_id) VALUES ('settings-android-local', ?)",
            arrayOf(PROFILE_ID)
        )
        DefaultPresets.all().forEach { insertLayoutInternal(db, it) }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun getAllLayouts(): List<Layout> {
        val db = readableDatabase
        val layouts = mutableListOf<Layout>()
        db.rawQuery(
            "SELECT id, name, category, gyro_enabled, gyro_max_angle_deg, schema_version, is_default FROM layouts WHERE profile_id = ? ORDER BY is_default DESC, updated_at DESC",
            arrayOf(PROFILE_ID)
        ).use { cur ->
            while (cur.moveToNext()) {
                val id = cur.getString(0)
                layouts += Layout(
                    id = id,
                    name = cur.getString(1),
                    category = cur.getString(2),
                    gyroEnabled = cur.getInt(3) == 1,
                    gyroMaxAngleDeg = cur.getFloat(4),
                    schemaVersion = cur.getInt(5),
                    isDefault = cur.getInt(6) == 1,
                    controls = getControlsForLayout(db, id)
                )
            }
        }
        return layouts
    }

    fun saveLayout(layout: Layout) {
        val normalized = LayoutPersistence.normalizeControls(layout)
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (normalized.isDefault) {
                db.execSQL("UPDATE layouts SET is_default = 0 WHERE profile_id = ?", arrayOf(PROFILE_ID))
            }
            db.delete("layout_controls", "layout_id = ?", arrayOf(normalized.id))
            db.delete("layouts", "id = ?", arrayOf(normalized.id))
            insertLayoutInternal(db, normalized)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Persists [layoutId] as the sole active default layout across app restarts and sessions. */
    fun setDefaultLayout(layoutId: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val exists = db.rawQuery(
                "SELECT 1 FROM layouts WHERE id = ? AND profile_id = ? LIMIT 1",
                arrayOf(layoutId, PROFILE_ID)
            ).use { it.moveToFirst() }
            if (exists) {
                db.execSQL("UPDATE layouts SET is_default = 0 WHERE profile_id = ?", arrayOf(PROFILE_ID))
                db.execSQL(
                    "UPDATE layouts SET is_default = 1, updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now') WHERE id = ? AND profile_id = ?",
                    arrayOf(layoutId, PROFILE_ID)
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteLayout(layoutId: String) {
        writableDatabase.delete("layouts", "id = ? AND category != 'builtin'", arrayOf(layoutId))
    }

    fun recordSharedHistory(layoutId: String?, direction: String, shareUrl: String, hash: String) {
        val cv = ContentValues().apply {
            put("id", "${direction}-${hash.take(12)}")
            put("profile_id", PROFILE_ID)
            put("layout_id", layoutId)
            put("direction", direction)
            put("schema_version", 1)
            put("payload_hash", hash)
            put("share_url", shareUrl)
        }
        writableDatabase.insertWithOnConflict("shared_layout_history", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun getSettings(): AppSettings {
        readableDatabase.rawQuery(
            "SELECT haptics_enabled, haptics_strength, stick_deadzone, stick_sensitivity, gyro_sensitivity, gyro_deadzone_deg, gyro_invert, keep_screen_awake, immersive_mode, preferred_slot FROM app_settings WHERE profile_id = ?",
            arrayOf(PROFILE_ID)
        ).use { cur ->
            if (!cur.moveToFirst()) return AppSettings()
            return AppSettings(
                hapticsEnabled = cur.getInt(0) == 1,
                hapticsStrength = cur.getFloat(1),
                stickDeadzone = cur.getFloat(2),
                stickSensitivity = cur.getFloat(3),
                gyroSensitivity = cur.getFloat(4),
                gyroDeadzoneDeg = cur.getFloat(5),
                gyroInvert = cur.getInt(6) == 1,
                keepScreenAwake = cur.getInt(7) == 1,
                immersiveMode = cur.getInt(8) == 1,
                preferredSlot = if (cur.isNull(9)) null else cur.getInt(9)
            )
        }
    }

    fun saveSettings(s: AppSettings) {
        val cv = ContentValues().apply {
            put("haptics_enabled", if (s.hapticsEnabled) 1 else 0)
            put("haptics_strength", s.hapticsStrength)
            put("stick_deadzone", s.stickDeadzone)
            put("stick_sensitivity", s.stickSensitivity)
            put("gyro_sensitivity", s.gyroSensitivity)
            put("gyro_deadzone_deg", s.gyroDeadzoneDeg)
            put("gyro_invert", if (s.gyroInvert) 1 else 0)
            put("keep_screen_awake", if (s.keepScreenAwake) 1 else 0)
            put("immersive_mode", if (s.immersiveMode) 1 else 0)
            if (s.preferredSlot == null) putNull("preferred_slot") else put("preferred_slot", s.preferredSlot)
        }
        writableDatabase.update("app_settings", cv, "profile_id = ?", arrayOf(PROFILE_ID))
    }

    fun upsertHost(host: SavedHost) {
        val cv = ContentValues().apply {
            put("id", host.id)
            put("profile_id", PROFILE_ID)
            put("name", host.name)
            put("lan_ip", host.lanIp)
            put("tcp_port", host.tcpPort)
            put("udp_port", host.udpPort)
        }
        writableDatabase.insertWithOnConflict("host_devices", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getRecentHosts(): List<SavedHost> {
        val list = mutableListOf<SavedHost>()
        readableDatabase.rawQuery(
            "SELECT id, name, lan_ip, tcp_port, udp_port FROM host_devices WHERE profile_id = ? ORDER BY last_seen_at DESC LIMIT 8",
            arrayOf(PROFILE_ID)
        ).use { cur ->
            while (cur.moveToNext()) {
                list += SavedHost(
                    id = cur.getString(0),
                    name = cur.getString(1),
                    lanIp = cur.getString(2) ?: "",
                    tcpPort = cur.getInt(3),
                    udpPort = cur.getInt(4)
                )
            }
        }
        return list
    }

    private fun insertLayoutInternal(db: SQLiteDatabase, layout: Layout) {
        val lcv = ContentValues().apply {
            put("id", layout.id)
            put("profile_id", PROFILE_ID)
            put("name", layout.name)
            put("category", layout.category)
            put("orientation", "landscape")
            put("gyro_enabled", if (layout.gyroEnabled) 1 else 0)
            put("gyro_max_angle_deg", layout.gyroMaxAngleDeg)
            put("schema_version", layout.schemaVersion)
            put("is_default", if (layout.isDefault) 1 else 0)
        }
        db.insertOrThrow("layouts", null, lcv)
        layout.controls.forEach { c ->
            val ccv = ContentValues().apply {
                put("id", c.id)
                put("layout_id", layout.id)
                put("control_type", c.controlType.wireName)
                put("binding", c.binding.wireName)
                put("x_pct", c.xPct)
                put("y_pct", c.yPct)
                put("width_pct", c.widthPct)
                put("height_pct", c.heightPct)
                put("shape", c.shape.wireName)
                put("corner_radius", c.cornerRadius)
                put("color_hex", c.colorHex)
                put("opacity", c.opacity)
                put("label", c.label)
                put("z_index", c.zIndex)
            }
            db.insertOrThrow("layout_controls", null, ccv)
        }
    }

    private fun getControlsForLayout(db: SQLiteDatabase, layoutId: String): List<LayoutControl> {
        val list = mutableListOf<LayoutControl>()
        db.rawQuery(
            "SELECT id, control_type, binding, x_pct, y_pct, width_pct, height_pct, shape, corner_radius, color_hex, opacity, label, z_index FROM layout_controls WHERE layout_id = ? ORDER BY z_index ASC",
            arrayOf(layoutId)
        ).use { cur ->
            while (cur.moveToNext()) {
                val binding = ControlBinding.fromWire(cur.getString(2)) ?: ControlBinding.A
                list += LayoutControl(
                    id = cur.getString(0),
                    layoutId = layoutId,
                    controlType = ControlType.fromWire(cur.getString(1)),
                    binding = binding,
                    xPct = cur.getFloat(3),
                    yPct = cur.getFloat(4),
                    widthPct = cur.getFloat(5),
                    heightPct = cur.getFloat(6),
                    shape = ControlShape.fromWire(cur.getString(7)),
                    cornerRadius = cur.getFloat(8),
                    colorHex = cur.getString(9),
                    opacity = cur.getFloat(10),
                    label = cur.getString(11),
                    zIndex = cur.getInt(12)
                )
            }
        }
        return list
    }
}
