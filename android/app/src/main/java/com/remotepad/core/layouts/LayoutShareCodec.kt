package com.remotepad.core.layouts

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.Inflater

object LayoutShareCodec {
    const val PREFIX = "remotepad://layout/v1/"
    const val MAX_URL_LENGTH = 8192
    private const val MAX_INFLATED_BYTES = 65536
    private val HEX_COLOR = Regex("^#[0-9A-Fa-f]{6}$")

    fun encode(layout: Layout): String {
        val root = JSONObject()
            .put("v", layout.schemaVersion)
            .put("n", layout.name.take(48))
            .put("g", if (layout.gyroEnabled) 1 else 0)
            .put("ga", layout.gyroMaxAngleDeg.toDouble())

        val arr = JSONArray()
        for (c in layout.controls) {
            arr.put(
                JSONObject()
                    .put("t", c.controlType.wireName)
                    .put("b", c.binding.wireName)
                    .put("x", round3(c.xPct))
                    .put("y", round3(c.yPct))
                    .put("w", round3(c.widthPct))
                    .put("h", round3(c.heightPct))
                    .put("s", c.shape.wireName)
                    .put("r", round3(c.cornerRadius))
                    .put("c", c.colorHex)
                    .put("o", round3(c.opacity))
                    .put("l", c.label.take(16))
                    .put("z", c.zIndex)
            )
        }
        root.put("c", arr)

        val raw = root.toString().toByteArray(Charsets.UTF_8)
        val compressed = deflate(raw)
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(compressed)
        val url = PREFIX + encoded
        require(url.length <= MAX_URL_LENGTH) { "Layout exceeds $MAX_URL_LENGTH character share limit" }
        return url
    }

    fun decode(urlOrPayload: String): Result<Layout> = runCatching {
        val trimmed = urlOrPayload.trim()
        require(trimmed.length <= MAX_URL_LENGTH) { "Share link exceeds $MAX_URL_LENGTH chars" }
        val payload = if (trimmed.startsWith(PREFIX)) {
            trimmed.removePrefix(PREFIX)
        } else {
            require(!trimmed.contains("://")) { "Unsupported share link scheme" }
            trimmed
        }
        require(payload.isNotBlank()) { "Empty layout payload" }

        val compressed = Base64.getUrlDecoder().decode(payload)
        val inflated = inflateBounded(compressed)
        val root = JSONObject(String(inflated, Charsets.UTF_8))

        val version = root.optInt("v", 1)
        require(version == 1) { "Unsupported layout schema version $version" }
        val name = root.optString("n", "").trim().ifBlank { "Shared Layout" }.take(48)
        val gyroEnabled = root.optInt("g", 0) == 1
        val gyroMax = root.optDouble("ga", 45.0).toFloat().coerceIn(15f, 180f)

        val arr = root.getJSONArray("c")
        require(arr.length() in 1..64) { "Layout must contain 1 to 64 controls" }

        val layoutId = "imp-" + UUID.randomUUID().toString().take(8)
        val controls = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val binding = ControlBinding.fromWire(obj.getString("b"))
                    ?: error("Unknown control binding at index $i")
                val hex = obj.optString("c", "#60A5FA")
                require(HEX_COLOR.matches(hex)) { "Invalid color hex at index $i" }

                add(
                    LayoutControl(
                        id = "$layoutId-$i",
                        layoutId = layoutId,
                        controlType = ControlType.fromWire(obj.optString("t", "button")),
                        binding = binding,
                        xPct = obj.getDouble("x").toFloat().coerceIn(0f, 0.95f),
                        yPct = obj.getDouble("y").toFloat().coerceIn(0f, 0.95f),
                        widthPct = obj.getDouble("w").toFloat().coerceIn(0.04f, 0.8f),
                        heightPct = obj.getDouble("h").toFloat().coerceIn(0.05f, 0.8f),
                        shape = ControlShape.fromWire(obj.optString("s", "circle")),
                        cornerRadius = obj.optDouble("r", 0.5).toFloat().coerceIn(0f, 1f),
                        colorHex = hex,
                        opacity = obj.optDouble("o", 0.85).toFloat().coerceIn(0.1f, 1f),
                        label = obj.optString("l", binding.wireName).take(16),
                        zIndex = obj.optInt("z", i)
                    )
                )
            }
        }

        Layout(
            id = layoutId,
            name = name,
            category = "imported",
            gyroEnabled = gyroEnabled,
            gyroMaxAngleDeg = gyroMax,
            schemaVersion = version,
            isDefault = false,
            controls = controls
        )
    }

    fun payloadHash(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun renderQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) Color.rgb(11, 14, 20) else Color.WHITE)
            }
        }
        return bmp
    }

    private fun round3(v: Float): Double = kotlin.math.round(v * 1000.0) / 1000.0

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            out.write(buf, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun inflateBounded(input: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(input)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        var total = 0
        try {
            while (!inflater.finished()) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                }
                total += count
                require(total <= MAX_INFLATED_BYTES) { "Decompressed layout exceeds 64 KB limit" }
                out.write(buf, 0, count)
            }
        } finally {
            inflater.end()
        }
        return out.toByteArray()
    }
}
