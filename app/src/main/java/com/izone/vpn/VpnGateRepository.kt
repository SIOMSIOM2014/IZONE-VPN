package com.izone.vpn

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class VpnGateServer(
    val host: String,
    val ip: String,
    val country: String,
    val countryCode: String,
    val sessions: Int,
    val pingMs: Long,
    val speedMbps: Double,
    val config: String
)

object VpnGateRepository {
    private const val API_URL = "https://www.vpngate.net/api/iphone/"

    fun fetchServers(): List<VpnGateServer> {
        val connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "IZONE-VPN-Android")
            setRequestProperty("Accept", "text/csv,text/plain,*/*")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw IllegalStateException("VPN Gate returned HTTP $status")
            val bytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 8 * 1024 * 1024) throw IllegalStateException("VPN Gate response is larger than 8 MB")
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            val csv = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
            val lines = csv.lineSequence().filter { it.isNotBlank() }.toList()
            val headerIndex = lines.indexOfFirst { it.trimStart().removePrefix("\uFEFF").startsWith("#HostName", ignoreCase = true) }
            if (headerIndex < 0) throw IllegalStateException("VPN Gate CSV header was not found")

            val headers = parseCsvLine(lines[headerIndex]).map {
                it.trim().removePrefix("#").removePrefix("*").lowercase()
            }
            fun column(name: String, fallback: Int = -1): Int =
                headers.indexOf(name.lowercase()).takeIf { it >= 0 } ?: fallback

            val hostCol = column("hostname", 0)
            val ipCol = column("ip", 1)
            val pingCol = column("ping", 3)
            val speedCol = column("speed", 4)
            val countryCol = column("countrylong", 5)
            val countryCodeCol = column("countryshort", 6)
            val sessionsCol = column("numvpnsessions", 7)
            val configCol = column("openvpn_configdata_base64", headers.indexOfFirst { it.contains("base64") })

            if (configCol < 0) throw IllegalStateException("VPN Gate OpenVPN config column is missing")

            val result = mutableListOf<VpnGateServer>()
            for (line in lines.drop(headerIndex + 1)) {
                if (line.startsWith("*") || line.startsWith("#")) continue
                val fields = parseCsvLine(line)
                fun value(index: Int): String = fields.getOrNull(index)?.trim().orEmpty()
                val host = value(hostCol)
                val ip = value(ipCol)
                val encoded = value(configCol)
                if (host.isBlank() || ip.isBlank() || encoded.isBlank()) continue

                val config = try {
                    Base64.decode(encoded, Base64.DEFAULT).toString(Charsets.UTF_8)
                } catch (_: Exception) {
                    continue
                }
                if (!config.contains("client") || !config.contains("remote ")) continue

                result += VpnGateServer(
                    host = host,
                    ip = ip,
                    country = value(countryCol).ifBlank { "Unknown" },
                    countryCode = value(countryCodeCol),
                    sessions = value(sessionsCol).toIntOrNull() ?: 0,
                    pingMs = value(pingCol).toLongOrNull() ?: -1L,
                    speedMbps = (value(speedCol).toDoubleOrNull() ?: 0.0) / 1_000_000.0,
                    config = config
                )
            }
            return result.distinctBy { it.host }.sortedWith(
                compareBy<VpnGateServer> { it.pingMs < 0 }.thenBy { if (it.pingMs < 0) Long.MAX_VALUE else it.pingMs }
                    .thenByDescending { it.speedMbps }
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val values = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                    current.append('"')
                    index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    values += current.toString()
                    current.setLength(0)
                }
                else -> current.append(char)
            }
            index++
        }
        values += current.toString()
        return values
    }
}
