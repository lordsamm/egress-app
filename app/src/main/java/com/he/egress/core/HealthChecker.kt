package com.he.egress.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class HealthResult(
    val ok: Boolean,
    val ip: String?,
    val country: String?,
    val ms: Long
)

object HealthChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun checkDirect(): HealthResult = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        try {
            val req = Request.Builder()
                .url("https://ipinfo.io/json")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                val ms = (System.nanoTime() - start) / 1_000_000
                if (!resp.isSuccessful) return@withContext HealthResult(false, null, null, ms)
                val body = resp.body?.string().orEmpty()
                val ip = Regex("\"ip\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
                val country = Regex("\"country\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
                HealthResult(ip != null, ip, country, ms)
            }
        } catch (_: Exception) {
            HealthResult(false, null, null, 0)
        }
    }
}
