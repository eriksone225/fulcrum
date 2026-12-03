package com.remotepad.core.network

import java.net.URI
import java.net.URLDecoder

data class ParsedPairUri(val ip: String, val port: Int, val pin: String)

object PairUriParser {
    fun parse(raw: String): Result<ParsedPairUri> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.startsWith("remotepad://pair")) { "Not a remotepad://pair URI" }
        val uri = URI(trimmed)
        val query = uri.rawQuery ?: error("Missing pairing query parameters")
        val params = query.split("&").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null
            else URLDecoder.decode(part.substring(0, idx), "UTF-8") to
                URLDecoder.decode(part.substring(idx + 1), "UTF-8")
        }.toMap()

        val ip = params["ip"]?.trim().orEmpty()
        val port = params["port"]?.trim()?.toIntOrNull() ?: 47901
        val pin = params["pin"]?.trim().orEmpty()
        require(ip.isNotBlank()) { "Missing host IP" }
        require(port in 1024..65535) { "Invalid port $port" }
        require(pin.length == 6 && pin.all { it.isDigit() }) { "PIN must be 6 digits" }
        ParsedPairUri(ip, port, pin)
    }
}
