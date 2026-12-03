package com.remotepad.core.network

import com.remotepad.core.protocol.GamepadPacket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Base64
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

enum class ConnectionPhase {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

data class ConnectionStatus(
    val phase: ConnectionPhase = ConnectionPhase.DISCONNECTED,
    val hostName: String = "",
    val hostIp: String = "",
    val transport: String = "wifi",
    val playerSlot: Int = 1,
    val pingMs: Int = 0,
    val emulationMode: String = "xbox360",
    val errorMessage: String? = null
)

data class RumbleEvent(val largeMotor: Int, val smallMotor: Int, val durationMs: Int)

class RemotePadClient(
    private val clientId: String,
    private val deviceName: String
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inputDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val inputScope = CoroutineScope(SupervisorJob() + inputDispatcher)
    private val seq = AtomicLong(1L)

    private val _status = MutableStateFlow(ConnectionStatus())
    val status: StateFlow<ConnectionStatus> = _status

    private val _rumbleEvents = MutableSharedFlow<RumbleEvent>(extraBufferCapacity = 8)
    val rumbleEvents: SharedFlow<RumbleEvent> = _rumbleEvents

    private var tcpSocket: Socket? = null
    private var tcpWriter: BufferedWriter? = null
    private var udpSocket: DatagramSocket? = null
    private var targetInet: InetAddress? = null
    private var udpPort: Int = 47902
    private var sessionId: String? = null
    private var sessionKey: String? = null
    private var transportMode: String = "wifi"
    private var readerJob: Job? = null
    private var heartbeatJob: Job? = null
    private val writeLock = Any()

    private var lastIp: String = ""
    private var lastPort: Int = 47901
    private var lastPin: String = ""
    private var lastHostName: String = ""
    private var lastPreferredSlot: Int? = null

    suspend fun connect(
        hostIp: String,
        tcpPort: Int,
        pin: String,
        hostName: String,
        transport: String,
        preferredSlot: Int? = null
    ): Result<ConnectionStatus> = withContext(Dispatchers.IO) {
        disconnectInternal(sendBye = false)
        lastIp = hostIp
        lastPort = tcpPort
        lastPin = pin
        lastHostName = hostName
        lastPreferredSlot = preferredSlot
        transportMode = transport

        _status.value = ConnectionStatus(
            phase = ConnectionPhase.CONNECTING,
            hostName = hostName,
            hostIp = hostIp,
            transport = transport
        )

        runCatching {
            val socket = Socket()
            socket.tcpNoDelay = true
            socket.connect(InetSocketAddress(hostIp, tcpPort), 3000)
            tcpSocket = socket

            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            tcpWriter = writer

            val pairReq = JSONObject()
                .put("cmd", "pair")
                .put("client_id", clientId)
                .put("device_name", deviceName)
                .put("pair_token", pin)
                .put("transport", transport)
            if (preferredSlot != null) pairReq.put("preferred_slot", preferredSlot)

            synchronized(writeLock) {
                writer.write(pairReq.toString())
                writer.newLine()
                writer.flush()
            }

            val respLine = reader.readLine() ?: error("Host closed connection")
            val resp = JSONObject(respLine)
            if (!resp.optBoolean("ok", false)) {
                error(resp.optString("error", "Pairing rejected"))
            }

            sessionId = resp.getString("session_id")
            sessionKey = resp.getString("session_key")
            udpPort = resp.optInt("udp_port", 47902)
            val slot = resp.optInt("player_slot", 1)
            val mode = resp.optString("emulation_mode", "xbox360")

            targetInet = InetAddress.getByName(hostIp)
            udpSocket = DatagramSocket()

            val connected = ConnectionStatus(
                phase = ConnectionPhase.CONNECTED,
                hostName = hostName,
                hostIp = hostIp,
                transport = transport,
                playerSlot = slot,
                pingMs = 0,
                emulationMode = mode
            )
            _status.value = connected
            startReaderLoop(reader)
            startHeartbeatLoop()
            connected
        }.onFailure { err ->
            disconnectInternal(sendBye = false)
            _status.value = ConnectionStatus(
                phase = ConnectionPhase.ERROR,
                hostName = hostName,
                hostIp = hostIp,
                transport = transport,
                errorMessage = err.message ?: "Connection failed"
            )
        }
    }

    fun sendInputFrame(packet: GamepadPacket) {
        val key = sessionKey ?: return
        val st = _status.value
        if (st.phase != ConnectionPhase.CONNECTED) return

        val framed = packet.copy(
            playerSlot = st.playerSlot,
            sequence = seq.getAndIncrement(),
            timestampMs = System.currentTimeMillis() and 0xFFFFFFFFL
        )
        val raw = framed.encode(key)

        if (transportMode == "usb") {
            val b64 = Base64.getEncoder().encodeToString(raw)
            val msg = JSONObject()
                .put("cmd", "input_frame")
                .put("frame_b64", b64)
                .toString()
            inputScope.launch {
                runCatching {
                    val w = tcpWriter ?: return@runCatching
                    synchronized(writeLock) {
                        w.write(msg)
                        w.newLine()
                        w.flush()
                    }
                }
            }
        } else {
            val addr = targetInet ?: return
            val sock = udpSocket ?: return
            inputScope.launch {
                runCatching {
                    sock.send(DatagramPacket(raw, raw.size, addr, udpPort))
                }
            }
        }
    }

    fun setEmulationMode(mode: String) {
        val sid = sessionId ?: return
        val msg = JSONObject()
            .put("cmd", "session_config")
            .put("session_id", sid)
            .put("emulation_mode", mode)
            .toString()
        scope.launch {
            runCatching {
                val w = tcpWriter ?: return@runCatching
                synchronized(writeLock) {
                    w.write(msg)
                    w.newLine()
                    w.flush()
                }
            }
        }
    }

    fun retryLast() {
        if (lastIp.isBlank()) return
        scope.launch {
            connect(lastIp, lastPort, lastPin, lastHostName, transportMode, lastPreferredSlot)
        }
    }

    fun disconnect() {
        scope.launch {
            disconnectInternal(sendBye = true)
            _status.value = ConnectionStatus(phase = ConnectionPhase.DISCONNECTED)
        }
    }

    private fun startReaderLoop(reader: BufferedReader) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                while (isActive) {
                    val line = reader.readLine() ?: break
                    val json = JSONObject(line)
                    when {
                        json.optString("event") == "rumble" -> {
                            _rumbleEvents.tryEmit(
                                RumbleEvent(
                                    largeMotor = json.optInt("large_motor", 0),
                                    smallMotor = json.optInt("small_motor", 0),
                                    durationMs = json.optInt("duration_ms", 120)
                                )
                            )
                        }
                        json.optString("event") == "slot_revoked" -> {
                            disconnectInternal(sendBye = false)
                            _status.value = ConnectionStatus(
                                phase = ConnectionPhase.DISCONNECTED,
                                errorMessage = json.optString("reason", "Disconnected by PC host")
                            )
                            break
                        }
                        json.has("server_ts_ms") -> {
                            val sent = json.optLong("server_ts_ms", 0L)
                            if (sent > 0L) {
                                val rtt = (System.currentTimeMillis() - sent).toInt().coerceIn(0, 999)
                                _status.value = _status.value.copy(pingMs = rtt)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                if (_status.value.phase == ConnectionPhase.CONNECTED) {
                    _status.value = _status.value.copy(phase = ConnectionPhase.RECONNECTING)
                    delay(1000)
                    retryLast()
                }
            }
        }
    }

    private fun startHeartbeatLoop() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive) {
                delay(1000)
                val sid = sessionId ?: continue
                val msg = JSONObject()
                    .put("cmd", "heartbeat")
                    .put("session_id", sid)
                    .put("client_ts_ms", System.currentTimeMillis())
                    .put("ping_ms", _status.value.pingMs)
                    .toString()
                val ok = runCatching {
                    val w = tcpWriter ?: error("no writer")
                    synchronized(writeLock) {
                        w.write(msg)
                        w.newLine()
                        w.flush()
                    }
                }.isSuccess
                if (!ok && _status.value.phase == ConnectionPhase.CONNECTED) {
                    _status.value = _status.value.copy(phase = ConnectionPhase.RECONNECTING)
                }
            }
        }
    }

    private fun disconnectInternal(sendBye: Boolean) {
        heartbeatJob?.cancel()
        readerJob?.cancel()
        if (sendBye) {
            sessionId?.let { sid ->
                runCatching {
                    val w = tcpWriter
                    if (w != null) {
                        synchronized(writeLock) {
                            w.write(JSONObject().put("cmd", "disconnect").put("session_id", sid).put("reason", "user").toString())
                            w.newLine()
                            w.flush()
                        }
                    }
                }
            }
        }
        runCatching { tcpSocket?.close() }
        runCatching { udpSocket?.close() }
        tcpSocket = null
        tcpWriter = null
        udpSocket = null
        sessionId = null
        sessionKey = null
    }
}
