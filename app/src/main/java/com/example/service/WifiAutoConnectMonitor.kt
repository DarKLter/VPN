package com.example.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.AppSettings
import com.example.model.AutoConnectTargetMode
import com.example.model.WifiNetworkSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MatchedAutoConnectAction(
    val ruleId: String,
    val ruleLabel: String,
    val isUntrustedFallback: Boolean,
    val targetMode: AutoConnectTargetMode,
    val targetServerId: String?,
    val triggerDescription: String
)

/**
 * Lifecycle-bound Android Wi-Fi & public-network monitor.
 *
 * Play-Policy Compliant:
 * - Zero-permission ConnectivityManager.NetworkCallback detects Wi-Fi connectivity,
 *   captive portals, and unvalidated/untrusted networks automatically.
 * - Opt-in foreground location permission (never ACCESS_BACKGROUND_LOCATION) is used solely
 *   to resolve live Wi-Fi SSID names on Android 10+ when granted by the user.
 */
class WifiAutoConnectMonitor(
    private val appContext: Context
) {
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager =
        appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private val _snapshot = MutableStateFlow(WifiNetworkSnapshot())
    val snapshot: StateFlow<WifiNetworkSnapshot> = _snapshot.asStateFlow()

    private var isStarted = false
    private var activeWifiNetwork: Network? = null
    private var activeWifiCaps: NetworkCapabilities? = null

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            activeWifiNetwork = network
            activeWifiCaps = connectivityManager?.getNetworkCapabilities(network)
            emitCurrentSnapshot()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            activeWifiNetwork = network
            activeWifiCaps = networkCapabilities
            emitCurrentSnapshot()
        }

        override fun onLost(network: Network) {
            if (activeWifiNetwork == network) {
                activeWifiNetwork = null
                activeWifiCaps = null
            }
            emitCurrentSnapshot()
        }
    }

    fun start() {
        if (isStarted) {
            refreshNow()
            return
        }
        isStarted = true
        runCatching {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(request, wifiCallback)
        }
        refreshNow()
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        runCatching {
            connectivityManager?.unregisterNetworkCallback(wifiCallback)
        }
    }

    fun refreshNow() {
        val cm = connectivityManager
        if (cm != null && activeWifiNetwork == null) {
            val active = cm.activeNetwork
            val caps = active?.let { cm.getNetworkCapabilities(it) }
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                activeWifiNetwork = active
                activeWifiCaps = caps
            }
        }
        emitCurrentSnapshot()
    }

    fun updateLastMatchSummary(summary: String) {
        _snapshot.value = _snapshot.value.copy(
            lastMatchSummary = summary,
            lastEvaluatedAtMs = System.currentTimeMillis()
        )
    }

    private fun hasLocationPermissionForSsid(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun readSsidSafely(caps: NetworkCapabilities?): String? {
        if (!hasLocationPermissionForSsid()) return null
        var rawSsid: String? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val info = runCatching { caps?.transportInfo as? WifiInfo }.getOrNull()
            if (info != null) {
                rawSsid = info.ssid
            }
        }
        if (rawSsid.isNullOrBlank() || rawSsid == UNKNOWN_SSID) {
            @Suppress("DEPRECATION")
            rawSsid = runCatching { wifiManager?.connectionInfo?.ssid }.getOrNull()
        }
        val cleaned = rawSsid?.trim()?.removeSurrounding("\"")?.trim()
        return if (cleaned.isNullOrBlank() || cleaned.equals(UNKNOWN_SSID, ignoreCase = true)) {
            null
        } else {
            cleaned
        }
    }

    private fun emitCurrentSnapshot() {
        val permGranted = hasLocationPermissionForSsid()
        val caps = activeWifiCaps ?: connectivityManager?.activeNetwork?.let {
            connectivityManager.getNetworkCapabilities(it)
        }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        if (!isWifi) {
            _snapshot.value = _snapshot.value.copy(
                isWifiConnected = false,
                detectedSsid = null,
                isCaptivePortal = false,
                isUntrustedPublic = false,
                ssidPermissionGranted = permGranted,
                networkSessionKey = "",
                lastEvaluatedAtMs = System.currentTimeMillis()
            )
            return
        }

        val ssid = readSsidSafely(caps)
        val isCaptive = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
        val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val looksPublicByName = ssid != null && PUBLIC_WIFI_KEYWORDS.any { keyword ->
            ssid.contains(keyword, ignoreCase = true)
        }
        val isUntrusted = isCaptive || !isValidated || looksPublicByName
        val netHandle = activeWifiNetwork?.toString() ?: "wifi"
        val sessionKey = "${netHandle}|${ssid ?: "hidden"}|${if (isUntrusted) "pub" else "std"}"

        _snapshot.value = _snapshot.value.copy(
            isWifiConnected = true,
            detectedSsid = ssid,
            isCaptivePortal = isCaptive,
            isUntrustedPublic = isUntrusted,
            ssidPermissionGranted = permGranted,
            networkSessionKey = sessionKey,
            lastEvaluatedAtMs = System.currentTimeMillis()
        )
    }

    companion object {
        private const val UNKNOWN_SSID = "<unknown ssid>"
        private val PUBLIC_WIFI_KEYWORDS = listOf(
            "free",
            "guest",
            "public",
            "airport",
            "hotel",
            "cafe",
            "coffee",
            "starbucks",
            "mall",
            "lobby",
            "hotspot",
            "open",
            "lounge",
            "station"
        )

        /**
         * Matches a live Wi-Fi SSID against a user-defined pattern supporting `*` wildcards
         * (case-insensitive, trimmed).
         */
        fun matchesSsidPattern(ssid: String, pattern: String): Boolean {
            val cleanSsid = ssid.trim()
            val cleanPattern = pattern.trim()
            if (cleanSsid.isEmpty() || cleanPattern.isEmpty()) return false
            if (!cleanPattern.contains("*")) {
                return cleanSsid.equals(cleanPattern, ignoreCase = true)
            }
            val regexBuilder = StringBuilder("^")
            cleanPattern.forEach { ch ->
                if (ch == '*') {
                    regexBuilder.append(".*")
                } else {
                    regexBuilder.append(Regex.escape(ch.toString()))
                }
            }
            regexBuilder.append("$")
            return runCatching {
                Regex(regexBuilder.toString(), RegexOption.IGNORE_CASE).matches(cleanSsid)
            }.getOrDefault(false)
        }

        /**
         * Evaluates enabled custom SSID rules first, then falls back to the Untrusted / Public Wi-Fi rule.
         */
        fun evaluateRules(
            snapshot: WifiNetworkSnapshot,
            settings: AppSettings
        ): MatchedAutoConnectAction? {
            if (!settings.autoConnectRulesEnabled || !snapshot.isWifiConnected) return null

            val ssid = snapshot.detectedSsid
            if (!ssid.isNullOrBlank()) {
                val matchedRule = settings.autoConnectRules.firstOrNull { rule ->
                    rule.enabled && matchesSsidPattern(ssid, rule.ssidPattern)
                }
                if (matchedRule != null) {
                    return MatchedAutoConnectAction(
                        ruleId = matchedRule.id,
                        ruleLabel = matchedRule.ssidPattern,
                        isUntrustedFallback = false,
                        targetMode = matchedRule.targetMode,
                        targetServerId = matchedRule.targetServerId,
                        triggerDescription = "Matched Wi-Fi SSID '$ssid' (rule '${matchedRule.ssidPattern}')"
                    )
                }
            }

            if (settings.autoConnectUntrustedWifi && snapshot.isUntrustedPublic) {
                val reason = when {
                    snapshot.isCaptivePortal -> "Captive-portal public Wi-Fi detected"
                    !ssid.isNullOrBlank() -> "Untrusted public Wi-Fi '$ssid' detected"
                    else -> "Unvalidated / public Wi-Fi network detected"
                }
                return MatchedAutoConnectAction(
                    ruleId = "untrusted-wifi",
                    ruleLabel = "Untrusted / Public Wi-Fi",
                    isUntrustedFallback = true,
                    targetMode = settings.untrustedWifiTargetMode,
                    targetServerId = settings.untrustedWifiTargetServerId,
                    triggerDescription = reason
                )
            }

            return null
        }
    }
}
