package com.example.utils

import com.example.model.ProbeTransportMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

data class ActiveProbeOutcome(
    val targetHost: String,
    val latencyMs: Float?,
    val mode: ProbeTransportMode
)

object ActiveIcmpProbeEngine {

    private val safeHostRegex = Regex("^[a-zA-Z0-9.:_-]+$")
    private val pingTimeRegex = Regex("time=([0-9]+(?:\\.[0-9]+)?)\\s*ms")
    private const val FALLBACK_PUBLIC_HOST = "1.1.1.1"

    /**
     * Executes a real active ICMP echo probe via /system/bin/ping (-c 1 -W 2).
     * When the selected server is unreachable or ICMP is filtered by a carrier/firewall,
     * transparently falls back to a timed TCP socket handshake RTT (443 / 53) so real
     * network latency is measured reliably without fabricating synthetic values.
     */
    suspend fun probe(
        preferredHost: String?,
        preferredPort: Int = 443,
        forceCloudflare: Boolean = false
    ): ActiveProbeOutcome = withContext(Dispatchers.IO) {
        val sanitizedPreferred = sanitizeTarget(preferredHost)
        val primaryTarget = if (forceCloudflare || sanitizedPreferred == null) {
            FALLBACK_PUBLIC_HOST
        } else {
            sanitizedPreferred
        }

        // 1. Try active ICMP ping against primary target
        val primaryIcmp = runIcmpPing(primaryTarget)
        if (primaryIcmp != null) {
            return@withContext ActiveProbeOutcome(
                targetHost = primaryTarget,
                latencyMs = primaryIcmp,
                mode = ProbeTransportMode.ICMP
            )
        }

        // 2. Try timed TCP socket RTT against primary target (handles ICMP-filtered firewalls)
        val primaryTcpPort = if (primaryTarget == FALLBACK_PUBLIC_HOST) 443 else preferredPort.coerceIn(1, 65535)
        val primaryTcp = runTcpRtt(primaryTarget, primaryTcpPort)
        if (primaryTcp != null) {
            return@withContext ActiveProbeOutcome(
                targetHost = primaryTarget,
                latencyMs = primaryTcp,
                mode = ProbeTransportMode.TCP_FALLBACK
            )
        }

        // 3. If primary was a starter/private server host, retry real ICMP + TCP against 1.1.1.1
        if (primaryTarget != FALLBACK_PUBLIC_HOST) {
            val cfIcmp = runIcmpPing(FALLBACK_PUBLIC_HOST)
            if (cfIcmp != null) {
                return@withContext ActiveProbeOutcome(
                    targetHost = FALLBACK_PUBLIC_HOST,
                    latencyMs = cfIcmp,
                    mode = ProbeTransportMode.ICMP
                )
            }
            val cfTcp = runTcpRtt(FALLBACK_PUBLIC_HOST, 443) ?: runTcpRtt(FALLBACK_PUBLIC_HOST, 53)
            if (cfTcp != null) {
                return@withContext ActiveProbeOutcome(
                    targetHost = FALLBACK_PUBLIC_HOST,
                    latencyMs = cfTcp,
                    mode = ProbeTransportMode.TCP_FALLBACK
                )
            }
        } else {
            // Secondary port 53 check for 1.1.1.1 when 443 is blocked
            val cfDnsTcp = runTcpRtt(FALLBACK_PUBLIC_HOST, 53)
            if (cfDnsTcp != null) {
                return@withContext ActiveProbeOutcome(
                    targetHost = FALLBACK_PUBLIC_HOST,
                    latencyMs = cfDnsTcp,
                    mode = ProbeTransportMode.TCP_FALLBACK
                )
            }
        }

        // Real timeout / packet loss
        ActiveProbeOutcome(
            targetHost = primaryTarget,
            latencyMs = null,
            mode = ProbeTransportMode.TIMEOUT
        )
    }

    private fun sanitizeTarget(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .trim()
        if (cleaned.isBlank() || cleaned.length > 128) return null
        if (!safeHostRegex.matches(cleaned)) return null
        // Skip placeholder domains that do not exist publicly so probes hit live 1.1.1.1 fast
        if (cleaned.endsWith(".omnitunnel.net", ignoreCase = true)) return null
        return cleaned
    }

    private fun runIcmpPing(target: String): Float? {
        if (!safeHostRegex.matches(target)) return null
        var process: Process? = null
        return try {
            val startNs = System.nanoTime()
            process = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", target)
                .redirectErrorStream(true)
                .start()
            val finished = waitForProcessWithTimeout(process, 2400L)
            if (!finished) {
                terminateProcessSafely(process)
                return null
            }
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            if (process.exitValue() != 0) return null
            val match = pingTimeRegex.find(output)
            val parsedMs = match?.groupValues?.getOrNull(1)?.toFloatOrNull()
            if (parsedMs != null && parsedMs > 0f) {
                parsedMs
            } else {
                ((System.nanoTime() - startNs) / 1_000_000f).coerceAtLeast(1f)
            }
        } catch (_: Exception) {
            null
        } finally {
            try {
                process?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    private fun waitForProcessWithTimeout(process: Process, timeoutMs: Long): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            return process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        }
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            try {
                process.exitValue()
                return true
            } catch (_: IllegalThreadStateException) {
                Thread.sleep(35L)
            }
        }
        return false
    }

    private fun terminateProcessSafely(process: Process) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            process.destroyForcibly()
        } else {
            process.destroy()
        }
    }

    private fun runTcpRtt(target: String, port: Int): Float? {
        if (!safeHostRegex.matches(target)) return null
        return try {
            val startNs = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(target, port), 1600)
            }
            ((System.nanoTime() - startNs) / 1_000_000f).coerceAtLeast(1f)
        } catch (_: Exception) {
            null
        }
    }
}
