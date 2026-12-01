package com.urrh.vpnpro.data

import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class ServerRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // Raw GitHub avoids a stale CDN edge when the data branch is updated.
    private val base = "https://raw.githubusercontent.com/UrRaihanX/OneVpnServer/data/"

    fun fetchServers(): List<Server> {
        val request = Request.Builder()
            .url(base + "servers_meta.json")
            .header("Cache-Control", "no-cache")
            .cacheControl(CacheControl.FORCE_NETWORK)
            .build()

        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Server repository returned HTTP ${response.code}" }
            val body = requireNotNull(response.body) { "Server list response was empty" }.string()
            val root = JSONObject(body)
            val array = root.optJSONArray("servers")
                ?: error("Invalid server metadata: 'servers' array is missing")

            val unique = linkedMapOf<String, Server>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val server = runCatching {
                    Server(
                        id = o.optString("id").trim(),
                        ip = o.optString("ip").trim(),
                        port = o.optInt("port", -1),
                        country = o.optString("country", "Unknown").ifBlank { "Unknown" },
                        city = o.optString("city", "Unknown").ifBlank { "Unknown" },
                        protocol = o.optString("protocol").lowercase(),
                        pingMs = o.optInt("ping_ms", -1).takeIf { it >= 0 } ?: -1,
                        speedMbps = o.optDouble("speed_mbps", 0.0).coerceAtLeast(0.0),
                        source = o.optString("source"),
                        configPath = o.optString("config_path").trim(),
                        username = o.optString("username"),
                        password = o.optString("password")
                    )
                }.getOrNull() ?: continue

                val safeConfig = server.configPath.startsWith("configs/") &&
                    !server.configPath.contains("..") &&
                    !server.configPath.startsWith("/") &&
                    server.configPath.endsWith(".ovpn", ignoreCase = true)

                if (server.id.matches(Regex("[A-Za-z0-9_-]{1,120}")) &&
                    server.ip.isNotBlank() &&
                    server.port in 1..65535 &&
                    server.protocol in setOf("tcp", "udp") &&
                    safeConfig
                ) {
                    unique[server.id] = server
                }
            }
            return unique.values.toList()
        }
    }

    fun measureTcpLatency(server: Server): Int {
        if (server.protocol != "tcp") return -1
        val start = System.nanoTime()
        Socket().use { it.connect(InetSocketAddress(server.ip, server.port), 2500) }
        return ((System.nanoTime() - start) / 1_000_000).toInt()
    }

    fun downloadProfile(server: Server): String {
        require(server.configPath.startsWith("configs/") &&
            !server.configPath.contains("..") &&
            !server.configPath.startsWith("/")
        ) { "Unsafe profile path" }

        val encodedPath = server.configPath.split("/")
            .joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val request = Request.Builder()
            .url(base + encodedPath)
            .header("Cache-Control", "no-cache")
            .cacheControl(CacheControl.FORCE_NETWORK)
            .build()

        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Profile download failed: HTTP ${response.code}" }
            val text = requireNotNull(response.body) { "Profile response was empty" }.string()
            require(text.length in 100..2_000_000) { "Profile size is invalid" }
            require(Regex("(?m)^\\s*client\\s*$").containsMatchIn(text) &&
                text.contains("<ca>") &&
                Regex("(?m)^\\s*remote\\s+\\S+\\s+\\d+").containsMatchIn(text)
            ) { "Downloaded profile is incomplete or unsupported" }
            return text
        }
    }
}
