package com.remotepad.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException

data class DiscoveredHost(
    val hostId: String,
    val name: String,
    val ip: String,
    val tcpPort: Int,
    val udpPort: Int,
    val freeSlots: Int,
    val supportsXInput: Boolean,
    val supportsDs4: Boolean
)

class LanDiscoveryClient {
    suspend fun discover(clientId: String, discoveryPort: Int = 47900, timeoutMs: Int = 1200): List<DiscoveredHost> =
        withContext(Dispatchers.IO) {
            val found = linkedMapOf<String, DiscoveredHost>()
            val req = JSONObject()
                .put("type", "DISCOVER_REQ")
                .put("proto_v", 1)
                .put("client_id", clientId)
                .toString()
                .toByteArray(Charsets.UTF_8)

            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 350
                val targets = listOf(
                    InetAddress.getByName("255.255.255.255"),
                    InetAddress.getByName("10.0.2.2")
                )
                for (target in targets) {
                    runCatching {
                        socket.send(DatagramPacket(req, req.size, target, discoveryPort))
                    }
                }

                val deadline = System.currentTimeMillis() + timeoutMs
                val buf = ByteArray(2048)
                while (System.currentTimeMillis() < deadline) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        socket.receive(packet)
                        val json = JSONObject(String(packet.data, 0, packet.length, Charsets.UTF_8))
                        if (json.optString("type") == "DISCOVER_RES") {
                            val ip = packet.address.hostAddress ?: continue
                            val host = DiscoveredHost(
                                hostId = json.optString("host_id", ip),
                                name = json.optString("name", ip),
                                ip = ip,
                                tcpPort = json.optInt("tcp_port", 47901),
                                udpPort = json.optInt("udp_port", 47902),
                                freeSlots = json.optInt("free_slots", 4),
                                supportsXInput = json.optBoolean("supports_xinput", true),
                                supportsDs4 = json.optBoolean("supports_ds4", true)
                            )
                            found[host.hostId] = host
                        }
                    } catch (_: SocketTimeoutException) {
                        // keep polling until overall deadline
                    }
                }
            }
            found.values.toList()
        }
}
