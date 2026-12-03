package com.he.egress.core

import java.util.UUID

enum class ProxyType { SOCKS5, HTTP }

data class ProxyConfig(
    val type: ProxyType,
    val host: String,
    val port: Int,
    val username: String = "",
    val password: String = ""
) {
    val hasAuth: Boolean get() = username.isNotBlank()
    val endpoint: String get() = "$host:$port"
    val label: String get() = "${type.name} · $endpoint"
}

data class LocationConfig(
    val latitude: Double,
    val longitude: Double,
    val cityName: String = "",
    val countryCode: String = "",
    val timezoneHint: String = ""
) {
    val hasCoords: Boolean get() = latitude != 0.0 && longitude != 0.0
    val label: String get() = if (cityName.isNotBlank()) cityName else "%.4f, %.4f".format(latitude, longitude)
}

data class IdentityProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val proxy: ProxyConfig? = null,
    val location: LocationConfig? = null,
    val appAllowlist: Set<String> = emptySet()
) {
    val hasProxy: Boolean get() = proxy != null && proxy.host.isNotBlank() && proxy.port > 0
    val hasLocation: Boolean get() = location != null && location.hasCoords
    val summary: String get() {
        val parts = mutableListOf<String>()
        proxy?.let { parts.add(it.label) }
        location?.let { parts.add(it.label) }
        return if (parts.isEmpty()) "empty profile" else parts.joinToString(" · ")
    }
}
