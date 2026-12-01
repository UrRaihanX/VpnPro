package com.urrh.vpnpro.data

data class Server(
    val id: String, val ip: String, val port: Int, val country: String, val city: String,
    val protocol: String, val pingMs: Int, val speedMbps: Double, val source: String,
    val configPath: String, val username: String, val password: String
) {
    val flag: String get() = countryFlags[country] ?: "🌐"
    companion object {
        val countryFlags = mapOf(
            "Canada" to "🇨🇦", "France" to "🇫🇷", "Indonesia" to "🇮🇩",
            "Japan" to "🇯🇵", "Mexico" to "🇲🇽", "New Zealand" to "🇳🇿",
            "Russia" to "🇷🇺", "South Korea" to "🇰🇷", "Thailand" to "🇹🇭",
            "The Netherlands" to "🇳🇱", "Ukraine" to "🇺🇦", "United States" to "🇺🇸"
        )
    }
}
