package com.sentinelguard.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.ArrayDeque

/**
 * Real VirusTotal API v3 client with strict free-tier rate limiting (4 requests / 60s).
 */
class VirusTotalClient {

    private val requestTimestamps = ArrayDeque<Long>()

    @Synchronized
    private fun checkAndRecordRateLimit(): Long {
        val now = System.currentTimeMillis()
        while (requestTimestamps.isNotEmpty() && now - requestTimestamps.first() >= WINDOW_MS) {
            requestTimestamps.removeFirst()
        }
        if (requestTimestamps.size >= MAX_REQUESTS_PER_WINDOW) {
            val oldest = requestTimestamps.first()
            return ((WINDOW_MS - (now - oldest)) / 1000L).coerceAtLeast(1L)
        }
        requestTimestamps.addLast(now)
        return 0L
    }

    suspend fun lookupFileHash(sha256: String, apiKey: String): VirusTotalResult =
        withContext(Dispatchers.IO) {
            val normalizedHash = sha256.trim().lowercase()
            val permalink = browserUrl(normalizedHash)
            val cleanKey = apiKey.trim()

            if (cleanKey.isEmpty()) {
                return@withContext VirusTotalResult(
                    sha256 = normalizedHash,
                    permalink = permalink,
                    error = "No API key configured. Use 'Open in Browser' to view on VirusTotal."
                )
            }
            if (normalizedHash.length != 64) {
                return@withContext VirusTotalResult(
                    sha256 = normalizedHash,
                    permalink = permalink,
                    error = "Invalid SHA-256 hash."
                )
            }

            val waitSeconds = checkAndRecordRateLimit()
            if (waitSeconds > 0L) {
                return@withContext VirusTotalResult(
                    sha256 = normalizedHash,
                    permalink = permalink,
                    rateLimited = true,
                    error = "Free tier rate limit (4 req/min). Wait ${waitSeconds}s and retry."
                )
            }

            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://www.virustotal.com/api/v3/files/$normalizedHash")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("x-apikey", cleanKey)
                    setRequestProperty("Accept", "application/json")
                }

                val code = connection.responseCode
                when (code) {
                    HttpURLConnection.HTTP_OK -> {
                        val body = readStream(connection.inputStream)
                        val root = JSONObject(body)
                        val stats = root
                            .getJSONObject("data")
                            .getJSONObject("attributes")
                            .getJSONObject("last_analysis_stats")
                        VirusTotalResult(
                            sha256 = normalizedHash,
                            malicious = stats.optInt("malicious", 0),
                            suspicious = stats.optInt("suspicious", 0),
                            harmless = stats.optInt("harmless", 0),
                            undetected = stats.optInt("undetected", 0),
                            permalink = permalink
                        )
                    }
                    HttpURLConnection.HTTP_NOT_FOUND -> {
                        VirusTotalResult(
                            sha256 = normalizedHash,
                            permalink = permalink,
                            notFound = true,
                            error = "File hash not yet present in VirusTotal database."
                        )
                    }
                    HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN -> {
                        VirusTotalResult(
                            sha256 = normalizedHash,
                            permalink = permalink,
                            error = "VirusTotal rejected the API key (HTTP $code). Verify key in Settings."
                        )
                    }
                    429 -> {
                        VirusTotalResult(
                            sha256 = normalizedHash,
                            permalink = permalink,
                            rateLimited = true,
                            error = "VirusTotal rate limit hit (HTTP 429). Wait 60s and retry."
                        )
                    }
                    else -> {
                        val errBody = connection.errorStream?.let { readStream(it) }.orEmpty()
                        VirusTotalResult(
                            sha256 = normalizedHash,
                            permalink = permalink,
                            error = "VirusTotal error (HTTP $code)${if (errBody.isNotBlank()) ": ${errBody.take(120)}" else ""}"
                        )
                    }
                }
            } catch (e: Exception) {
                VirusTotalResult(
                    sha256 = normalizedHash,
                    permalink = permalink,
                    error = "Network error: ${e.localizedMessage ?: "Unable to reach VirusTotal"}"
                )
            } finally {
                connection?.disconnect()
            }
        }

    private fun readStream(stream: java.io.InputStream): String {
        return BufferedReader(InputStreamReader(stream)).use { it.readText() }
    }

    companion object {
        private const val MAX_REQUESTS_PER_WINDOW = 4
        private const val WINDOW_MS = 60_000L

        fun browserUrl(sha256: String): String =
            "https://www.virustotal.com/gui/file/${sha256.trim().lowercase()}"
    }
}
