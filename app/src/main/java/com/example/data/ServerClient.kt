package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class ServerResponse(
    val ok: Boolean,
    val statusCode: Int,
    val body: String,
    val latencyMs: Long,
    val error: String? = null,
)

class ServerClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    suspend fun get(baseUrl: String, path: String): ServerResponse = withContext(Dispatchers.IO) {
        val url = normalizeBaseUrl(baseUrl)
        if (url.isEmpty()) {
            return@withContext ServerResponse(false, 0, "", 0, "No server URL configured.")
        }
        val fullUrl = "$url/${path.trimStart('/')}"
        val start = System.currentTimeMillis()
        try {
            val request = Request.Builder().url(fullUrl).get().build()
            client.newCall(request).execute().use { response ->
                val elapsed = System.currentTimeMillis() - start
                val bodyStr = response.body?.string().orEmpty()
                ServerResponse(
                    ok = response.isSuccessful,
                    statusCode = response.code,
                    body = bodyStr,
                    latencyMs = elapsed,
                    error = if (response.isSuccessful) null else "HTTP ${response.code}",
                )
            }
        } catch (e: Exception) {
            val elapsed = System.currentTimeMillis() - start
            ServerResponse(
                ok = false,
                statusCode = 0,
                body = "",
                latencyMs = elapsed,
                error = e.message ?: "Connection failed",
            )
        }
    }

    suspend fun postJson(baseUrl: String, path: String, jsonBody: String = "{}"): ServerResponse =
        withContext(Dispatchers.IO) {
            val url = normalizeBaseUrl(baseUrl)
            if (url.isEmpty()) {
                return@withContext ServerResponse(false, 0, "", 0, "No server URL configured.")
            }
            val fullUrl = "$url/${path.trimStart('/')}"
            val start = System.currentTimeMillis()
            try {
                val request = Request.Builder()
                    .url(fullUrl)
                    .post(jsonBody.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { response ->
                    val elapsed = System.currentTimeMillis() - start
                    val bodyStr = response.body?.string().orEmpty()
                    ServerResponse(
                        ok = response.isSuccessful,
                        statusCode = response.code,
                        body = bodyStr,
                        latencyMs = elapsed,
                        error = if (response.isSuccessful) null else "HTTP ${response.code}",
                    )
                }
            } catch (e: Exception) {
                val elapsed = System.currentTimeMillis() - start
                ServerResponse(
                    ok = false,
                    statusCode = 0,
                    body = "",
                    latencyMs = elapsed,
                    error = e.message ?: "Connection failed",
                )
            }
        }

    suspend fun ping(baseUrl: String): ServerResponse = get(baseUrl, "/api/ping")
    suspend fun stats(baseUrl: String): ServerResponse = get(baseUrl, "/api/stats")
    suspend fun state(baseUrl: String): ServerResponse = get(baseUrl, "/api/state")
    suspend fun teams(baseUrl: String): ServerResponse = get(baseUrl, "/api/teams")
    suspend fun clearRemoteLogs(baseUrl: String): ServerResponse = postJson(baseUrl, "/api/logs/clear")
    suspend fun pauseAll(baseUrl: String, pause: Boolean): ServerResponse =
        postJson(baseUrl, "/api/account/pause_all", """{"pause":$pause}""")
    suspend fun restartAccount(baseUrl: String): ServerResponse =
        postJson(baseUrl, "/api/account/restart", "{}")
    suspend fun adminStats(baseUrl: String): ServerResponse = get(baseUrl, "/api/admin/stats")
    suspend fun adminUsers(baseUrl: String): ServerResponse = get(baseUrl, "/api/admin/users")
    suspend fun adminLogs(baseUrl: String): ServerResponse = get(baseUrl, "/api/admin/logs")
    suspend fun notices(baseUrl: String): ServerResponse = get(baseUrl, "/api/notices")
}
