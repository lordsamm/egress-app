package com.he.egress.core

import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

data class ProxyHealth(val ok: Boolean, val ip: String?, val city: String?, val country: String?, val ms: Long)

object HealthChecker {
    suspend fun checkProxy(proxyConfig: ProxyConfig): ProxyHealth = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        var relay: LocalSocks5Relay? = null
        try {
            val proxy = if (proxyConfig.type == ProxyType.HTTP) {
                Proxy(Proxy.Type.HTTP, InetSocketAddress(proxyConfig.host, proxyConfig.port))
            } else {
                if (proxyConfig.hasAuth) {
                    relay = LocalSocks5Relay(proxyConfig).also { it.start() }
                    Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", relay.port))
                } else {
                    Proxy(Proxy.Type.SOCKS, InetSocketAddress(proxyConfig.host, proxyConfig.port))
                }
            }

            val builder = OkHttpClient.Builder()
                .proxy(proxy)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)

            if (proxyConfig.hasAuth && proxyConfig.type == ProxyType.HTTP) {
                builder.proxyAuthenticator { _, response ->
                    if (response.request.header("Proxy-Authorization") != null) null
                    else response.request.newBuilder()
                        .header("Proxy-Authorization", Credentials.basic(proxyConfig.username, proxyConfig.password))
                        .build()
                }
            }

            // Try ip-api.com (HTTP) first, it rarely blocks proxies
            try {
                val req = Request.Builder().url("http://ip-api.com/json").build()
                builder.build().newCall(req).execute().use { resp ->
                    val ms = (System.nanoTime() - start) / 1_000_000
                    if (resp.isSuccessful) {
                        val json = JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject
                        if (json.get("status")?.asString == "success") {
                            return@withContext ProxyHealth(
                                ok = true,
                                ip = json.get("query")?.asString,
                                city = json.get("city")?.asString,
                                country = json.get("country")?.asString,
                                ms = ms
                            )
                        }
                    }
                }
            } catch (_: Exception) { }

            // Fallback to ipwho.is (HTTPS)
            val req2 = Request.Builder().url("https://ipwho.is/").build()
            builder.build().newCall(req2).execute().use { resp ->
                val ms = (System.nanoTime() - start) / 1_000_000
                if (!resp.isSuccessful) return@withContext ProxyHealth(false, null, null, null, ms)
                val json = JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject
                ProxyHealth(
                    ok = json.get("success")?.asBoolean == true,
                    ip = json.get("ip")?.asString,
                    city = json.get("city")?.asString,
                    country = json.get("country")?.asString,
                    ms = ms
                )
            }
        } catch (e: Exception) {
            ProxyHealth(false, null, null, null, 0)
        } finally {
            relay?.stop()
        }
    }
}
