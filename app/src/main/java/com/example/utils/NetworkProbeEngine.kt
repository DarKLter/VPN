package com.example.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

enum class DohProvider(val label: String, val endpoint: String) {
    CLOUDFLARE("Cloudflare DoH", "https://cloudflare-dns.com/dns-query"),
    GOOGLE("Google DoH", "https://dns.google/resolve")
}

enum class HostProbeStatus(val label: String) {
    ALIVE_CDN("ALIVE / CDN READY"),
    TLS_OK("TLS OK"),
    UNREACHABLE("UNREACHABLE / TIMEOUT")
}

data class SniProbeResult(
    val hostname: String,
    val resolvedIps: List<String>,
    val cnames: List<String>,
    val cdnDetected: String,
    val tlsReachable: Boolean,
    val latencyMs: Int?,
    val status: HostProbeStatus,
    val errorNote: String? = null
)

data class LiveIpProbeResult(
    val success: Boolean,
    val publicIp: String,
    val ispOrOrg: String,
    val location: String,
    val errorMessage: String? = null
)

object NetworkProbeEngine {

    private val validHostRegex = Regex("^[a-zA-Z0-9._-]+$")

    fun sanitizeHost(raw: String): String {
        return raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore(":")
            .trim()
    }

    suspend fun probeHost(
        rawHost: String,
        provider: DohProvider
    ): SniProbeResult = withContext(Dispatchers.IO) {
        val host = sanitizeHost(rawHost)
        if (host.isBlank() || !validHostRegex.matches(host)) {
            return@withContext SniProbeResult(
                hostname = rawHost.trim().ifBlank { "(empty)" },
                resolvedIps = emptyList(),
                cnames = emptyList(),
                cdnDetected = "Invalid",
                tlsReachable = false,
                latencyMs = null,
                status = HostProbeStatus.UNREACHABLE,
                errorNote = "Invalid hostname syntax"
            )
        }

        val aRecords = mutableListOf<String>()
        val cnameRecords = mutableListOf<String>()
        var dohError: String? = null

        runCatching {
            val encoded = URLEncoder.encode(host, "UTF-8")
            val aJson = fetchJson("${provider.endpoint}?name=$encoded&type=A")
            extractDohRecords(aJson, 1, aRecords)
            extractDohRecords(aJson, 5, cnameRecords)

            val cJson = fetchJson("${provider.endpoint}?name=$encoded&type=CNAME")
            extractDohRecords(cJson, 5, cnameRecords)
        }.onFailure { err ->
            dohError = err.message ?: err.javaClass.simpleName
        }

        val uniqueIps = aRecords.distinct()
        val uniqueCnames = cnameRecords.distinct()
        val cdn = detectCdnSignature(host, uniqueIps, uniqueCnames)

        // Timed HTTPS reachability probe (4-second timeout)
        var tlsReachable = false
        var latencyMs: Int? = null
        var httpsError: String? = null

        runCatching {
            val startNs = System.nanoTime()
            val conn = (URL("https://$host/").openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 4000
                readTimeout = 4000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "OmniTunnel-Probe/1.0")
            }
            try {
                val code = conn.responseCode
                val elapsed = ((System.nanoTime() - startNs) / 1_000_000.0).roundToInt().coerceAtLeast(1)
                if (code in 100..599) {
                    tlsReachable = true
                    latencyMs = elapsed
                }
            } finally {
                conn.disconnect()
            }
        }.onFailure { err ->
            httpsError = err.message ?: err.javaClass.simpleName
        }

        val status = when {
            tlsReachable && cdn != "Direct" -> HostProbeStatus.ALIVE_CDN
            tlsReachable -> HostProbeStatus.TLS_OK
            else -> HostProbeStatus.UNREACHABLE
        }

        val errorNote = when {
            !tlsReachable && dohError != null -> "Offline / DNS failed: $dohError"
            !tlsReachable && httpsError != null -> "HTTPS timeout/error: $httpsError"
            else -> null
        }

        SniProbeResult(
            hostname = host,
            resolvedIps = uniqueIps,
            cnames = uniqueCnames,
            cdnDetected = cdn,
            tlsReachable = tlsReachable,
            latencyMs = latencyMs,
            status = status,
            errorNote = errorNote
        )
    }

    suspend fun fetchLivePublicIp(): LiveIpProbeResult = withContext(Dispatchers.IO) {
        val ipResult = runCatching {
            val obj = fetchJson("https://api.ipify.org?format=json")
            obj.optString("ip", "")
        }
        val ip = ipResult.getOrNull().orEmpty()
        if (ip.isBlank()) {
            val reason = ipResult.exceptionOrNull()?.message ?: "Device offline or api.ipify.org unreachable"
            return@withContext LiveIpProbeResult(
                success = false,
                publicIp = "Unavailable (Offline)",
                ispOrOrg = "No internet connection",
                location = "Local interface only",
                errorMessage = reason
            )
        }

        var isp = "Public ISP Network"
        var loc = "Detected via api.ipify.org"
        runCatching {
            val geo = fetchJson("https://ipwho.is/$ip")
            if (geo.optBoolean("success", false)) {
                val city = geo.optString("city", "")
                val country = geo.optString("country", "")
                val conn = geo.optJSONObject("connection")
                val org = conn?.optString("isp", "")?.ifBlank { conn.optString("org", "") } ?: ""
                if (org.isNotBlank()) isp = org
                if (city.isNotBlank() || country.isNotBlank()) {
                    loc = listOf(city, country).filter { it.isNotBlank() }.joinToString(", ")
                }
            }
        }

        LiveIpProbeResult(
            success = true,
            publicIp = ip,
            ispOrOrg = isp,
            location = loc
        )
    }

    private fun fetchJson(urlStr: String): JSONObject {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("Accept", "application/dns-json, application/json")
            setRequestProperty("User-Agent", "OmniTunnel-Ultra/1.0")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                error("HTTP $code")
            }
            JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun extractDohRecords(json: JSONObject, expectedType: Int, target: MutableList<String>) {
        val answers = json.optJSONArray("Answer") ?: return
        for (i in 0 until answers.length()) {
            val item = answers.optJSONObject(i) ?: continue
            if (item.optInt("type", -1) == expectedType) {
                val data = item.optString("data", "").trim().trimEnd('.')
                if (data.isNotBlank()) target += data
            }
        }
    }

    private fun detectCdnSignature(host: String, ips: List<String>, cnames: List<String>): String {
        val combined = (listOf(host) + cnames).joinToString(" ").lowercase()
        return when {
            combined.contains("cloudflare") || combined.contains("workers.dev") || combined.contains("pages.dev") ||
                ips.any { isCloudflareIp(it) } -> "Cloudflare"
            combined.contains("cloudfront") || combined.contains("amazonaws") ||
                ips.any { it.startsWith("13.32.") || it.startsWith("13.224.") || it.startsWith("13.225.") || it.startsWith("18.64.") } -> "CloudFront"
            combined.contains("fastly") || combined.contains("githubassets") ||
                ips.any { it.startsWith("151.101.") || it.startsWith("199.232.") } -> "Fastly"
            combined.contains("akamai") || combined.contains("edgekey") || combined.contains("edgesuite") || combined.contains("jsdelivr") -> "Akamai"
            combined.contains("google") || combined.contains("gstatic") || combined.contains("1e100") ||
                ips.any { it.startsWith("142.250.") || it.startsWith("172.217.") || it.startsWith("216.58.") } -> "Google"
            else -> "Direct"
        }
    }

    private fun isCloudflareIp(ip: String): Boolean {
        if (ip == "1.1.1.1" || ip == "1.0.0.1") return true
        val parts = ip.split(".")
        if (parts.size != 4) return false
        val a = parts[0].toIntOrNull() ?: return false
        val b = parts[1].toIntOrNull() ?: return false
        return (a == 104 && b in 16..31) || (a == 172 && b in 64..71) || (a == 162 && b == 159)
    }
}
