package com.urrh.vpnpro.data

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class ServerRepository {
    private val client = OkHttpClient.Builder()
        .callTimeout(25, TimeUnit.SECONDS).build()
    private val base = "https://cdn.jsdelivr.net/gh/UrRaihanX/OneVpnServer@data/"

    fun fetchServers(): List<Server> {
        val request = Request.Builder().url(base + "servers_meta.json").build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Server repository returned HTTP ${response.code}" }
            val root = JSONObject(response.body?.string().orEmpty())
            val array = root.getJSONArray("servers")
            val unique = linkedMapOf<String, Server>()
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                val s = Server(
                    id=o.optString("id"), ip=o.optString("ip"), port=o.optInt("port"),
                    country=o.optString("country", "Unknown"), city=o.optString("city"),
                    protocol=o.optString("protocol").lowercase(), pingMs=o.optInt("ping_ms", -1),
                    speedMbps=o.optDouble("speed_mbps", 0.0), source=o.optString("source"),
                    configPath=o.optString("config_path"), username=o.optString("username"),
                    password=o.optString("password")
                )
                if (s.id.isNotBlank() && s.ip.isNotBlank() && s.port in 1..65535 &&
                    s.configPath.endsWith(".ovpn") && s.protocol in setOf("tcp", "udp")) unique[s.id] = s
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
        val path = server.configPath.removePrefix("/")
        val request = Request.Builder().url(base + path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }).build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Profile download failed: HTTP ${response.code}" }
            val text = response.body?.string().orEmpty()
            require(text.contains("client") && text.contains("<ca>") && text.contains("remote ")) {
                "Downloaded profile is incomplete or unsupported"
            }
            return text
        }
    }
}
