package com.remotepad

import com.remotepad.core.layouts.ControlBinding
import com.remotepad.core.layouts.ControlType
import com.remotepad.core.layouts.DefaultPresets
import com.remotepad.core.layouts.Layout
import com.remotepad.core.layouts.LayoutControl
import com.remotepad.core.layouts.LayoutShareCodec
import com.remotepad.core.network.ConnectionPhase
import com.remotepad.core.network.PairUriParser
import com.remotepad.core.network.RemotePadClient
import com.remotepad.core.protocol.ButtonsMask
import com.remotepad.core.protocol.GamepadPacket
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class FlowIntegrationTests {

    @Test
    fun f02_pairAndSendInputFrameOffCallerThread() = runBlocking {
        val udpReceiver = DatagramSocket(0)
        udpReceiver.soTimeout = 2500
        val tcpServer = ServerSocket(0)
        val serverReady = CountDownLatch(1)

        val serverThread = Thread {
            serverReady.countDown()
            val sock = tcpServer.accept()
            sock.use { s ->
                val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream()))
                val pairLine = reader.readLine()
                val req = JSONObject(pairLine)
                assertEquals("pair", req.getString("cmd"))
                val resp = JSONObject()
                    .put("ok", true)
                    .put("session_id", "sess-1")
                    .put("player_slot", 1)
                    .put("udp_port", udpReceiver.localPort)
                    .put("session_key", "test-session-key")
                    .put("emulation_mode", "xbox360")
                    .toString()
                writer.write(resp)
                writer.newLine()
                writer.flush()
            }
        }
        serverThread.start()
        serverReady.await(1, TimeUnit.SECONDS)

        val client = RemotePadClient(clientId = "jvm-test-client", deviceName = "JVM Test Phone")
        try {
            val res = client.connect("127.0.0.1", tcpServer.localPort, "123456", "Stub PC", "wifi")
            assertTrue("Expected pairing success, got ${res.exceptionOrNull()}", res.isSuccess)
            assertEquals(ConnectionPhase.CONNECTED, res.getOrThrow().phase)

            // Invoke from caller thread (simulates Compose Main thread without blocking or throwing)
            client.sendInputFrame(
                GamepadPacket(
                    buttons = ButtonsMask.A or ButtonsMask.RB,
                    rightTrigger = 255,
                    gyroSteer = 12000
                )
            )

            val buf = ByteArray(64)
            val dgram = DatagramPacket(buf, buf.size)
            udpReceiver.receive(dgram)
            assertEquals(32, dgram.length)
            assertEquals('R'.code.toByte(), buf[0])
            assertEquals('P'.code.toByte(), buf[1])
            assertEquals(1.toByte(), buf[3])
        } finally {
            client.disconnect()
            udpReceiver.close()
            tcpServer.close()
        }
    }

    @Test
    fun f02_pairUriParser_ExtractsAndValidates() {
        val ok = PairUriParser.parse("remotepad://pair?ip=192.168.1.42&port=47901&pin=482910").getOrThrow()
        assertEquals("192.168.1.42", ok.ip)
        assertEquals(47901, ok.port)
        assertEquals("482910", ok.pin)

        assertTrue(PairUriParser.parse("https://remotegamepad.com/?pin=123456").isFailure)
        assertTrue(PairUriParser.parse("remotepad://pair?ip=192.168.1.42&port=80&pin=482910").isFailure)
        assertTrue(PairUriParser.parse("remotepad://pair?ip=192.168.1.42&port=47901&pin=12").isFailure)
    }

    @Test
    fun f04_pureGyroSteeringPacketEncodesWithoutTouchButtons() {
        val pkt = GamepadPacket(playerSlot = 1, sequence = 9, timestampMs = 500, buttons = ButtonsMask.NONE, gyroSteer = -18000)
        val raw = pkt.encode("test-session-key")
        assertEquals(32, raw.size)
        // Little endian -18000 = 0xB9B0 -> [24]=0xB0, [25]=0xB9
        assertEquals(0xB0.toByte(), raw[24])
        assertEquals(0xB9.toByte(), raw[25])
    }

    @Test
    fun f05_f06_layoutShareCodec_EmojiLongNameAnd64ControlsEdgeCases() {
        val longEmojiName = "Drift 🏎️ Café — Custom Ultra Long Name Over Sixty Characters Long For Testing"
        val sixtyFourControls = (0 until 64).map { idx ->
            LayoutControl(
                id = "c-$idx",
                layoutId = "big",
                controlType = ControlType.BUTTON,
                binding = ControlBinding.entries[idx % ControlBinding.entries.size],
                xPct = (idx % 8) * 0.1f,
                yPct = (idx / 8) * 0.1f,
                widthPct = 0.08f,
                heightPct = 0.09f,
                label = "B$idx"
            )
        }
        val bigLayout = Layout(id = "big", name = longEmojiName, gyroEnabled = true, controls = sixtyFourControls)
        val link = LayoutShareCodec.encode(bigLayout)
        assertTrue(link.length <= LayoutShareCodec.MAX_URL_LENGTH)

        val decoded = LayoutShareCodec.decode(link).getOrThrow()
        assertEquals(longEmojiName.take(48), decoded.name)
        assertEquals(64, decoded.controls.size)
        assertTrue(decoded.gyroEnabled)

        // 0-control layout must fail
        val emptyLayout = DefaultPresets.xboxStandard().copy(controls = emptyList())
        val emptyUrl = LayoutShareCodec.encode(emptyLayout)
        assertTrue(LayoutShareCodec.decode(emptyUrl).isFailure)
    }
}
