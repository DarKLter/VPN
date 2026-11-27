package com.example.utils

import com.example.model.ServerNode
import com.example.model.UserOriginNode
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeodesicMathEngine {

    private const val EARTH_RADIUS_KM = 6371.0

    val originPresets: List<UserOriginNode> = listOf(
        UserOriginNode("Manila, PH", "PH", 14.5995, 120.9842, true, "Manual"),
        UserOriginNode("Singapore, SG", "SG", 1.3521, 103.8198, true, "Manual"),
        UserOriginNode("Tokyo, JP", "JP", 35.6762, 139.6503, true, "Manual"),
        UserOriginNode("Sydney, AU", "AU", -33.8688, 151.2093, true, "Manual"),
        UserOriginNode("Mumbai, IN", "IN", 19.0760, 72.8777, true, "Manual"),
        UserOriginNode("Dubai, AE", "AE", 25.2048, 55.2708, true, "Manual"),
        UserOriginNode("Frankfurt, DE", "DE", 50.1109, 8.6821, true, "Manual"),
        UserOriginNode("London, GB", "GB", 51.5074, -0.1278, true, "Manual"),
        UserOriginNode("New York, US", "US", 40.7128, -74.0060, true, "Manual"),
        UserOriginNode("Los Angeles, US", "US", 34.0522, -118.2437, true, "Manual"),
        UserOriginNode("Sao Paulo, BR", "BR", -23.5505, -46.6333, true, "Manual"),
        UserOriginNode("Johannesburg, ZA", "ZA", -26.2041, 28.0473, true, "Manual")
    )

    fun haversineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLng / 2.0) * sin(dLng / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return (EARTH_RADIUS_KM * c).roundToInt()
    }

    /**
     * Computes true great-circle spherical interpolation (SLERP) waypoints between two
     * coordinates, splitting cleanly across the antimeridian (±180° longitude) so long
     * trans-Pacific arcs never draw horizontal wraparound streaks.
     */
    fun sampleGeodesicArc(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double,
        segments: Int = 28
    ): List<List<Pair<Double, Double>>> {
        val phi1 = Math.toRadians(lat1)
        val lam1 = Math.toRadians(lng1)
        val phi2 = Math.toRadians(lat2)
        val lam2 = Math.toRadians(lng2)

        val x1 = cos(phi1) * cos(lam1)
        val y1 = cos(phi1) * sin(lam1)
        val z1 = sin(phi1)

        val x2 = cos(phi2) * cos(lam2)
        val y2 = cos(phi2) * sin(lam2)
        val z2 = sin(phi2)

        val dot = (x1 * x2 + y1 * y2 + z1 * z2).coerceIn(-1.0, 1.0)
        val omega = acos(dot)
        val sinOmega = sin(omega)

        val allPoints = ArrayList<Pair<Double, Double>>(segments + 1)
        for (i in 0..segments) {
            val t = i.toDouble() / segments.toDouble()
            val x: Double
            val y: Double
            val z: Double
            if (sinOmega < 1e-6) {
                x = x1 * (1.0 - t) + x2 * t
                y = y1 * (1.0 - t) + y2 * t
                z = z1 * (1.0 - t) + z2 * t
            } else {
                val w1 = sin((1.0 - t) * omega) / sinOmega
                val w2 = sin(t * omega) / sinOmega
                x = w1 * x1 + w2 * x2
                y = w1 * y1 + w2 * y2
                z = w1 * z1 + w2 * z2
            }
            val lat = Math.toDegrees(atan2(z, sqrt(x * x + y * y)))
            val lng = Math.toDegrees(atan2(y, x))
            allPoints.add(lat to lng)
        }

        val polylines = mutableListOf<MutableList<Pair<Double, Double>>>()
        var current = mutableListOf<Pair<Double, Double>>()
        for (pt in allPoints) {
            val prev = current.lastOrNull()
            if (prev != null && abs(pt.second - prev.second) > 180.0) {
                if (current.size >= 2) polylines.add(current)
                current = mutableListOf(pt)
            } else {
                current.add(pt)
            }
        }
        if (current.size >= 2) polylines.add(current)
        return polylines
    }

    /**
     * Selects the 3 closest distinct regional server hubs from [origin] using Haversine distance.
     */
    fun findClosestRegionalHubs(
        origin: UserOriginNode,
        servers: List<ServerNode>,
        count: Int = 3
    ): List<Pair<ServerNode, Int>> {
        if (servers.isEmpty()) return emptyList()
        val withDist = servers.map { srv ->
            srv to haversineDistanceKm(origin.lat, origin.lng, srv.lat, srv.lng)
        }.sortedBy { it.second }

        val picked = mutableListOf<Pair<ServerNode, Int>>()
        val usedCities = mutableSetOf<String>()

        for (pair in withDist) {
            val key = "${pair.first.city.lowercase()}|${pair.first.countryCode.lowercase()}"
            if (key !in usedCities) {
                picked.add(pair)
                usedCities.add(key)
                if (picked.size >= count) break
            }
        }
        if (picked.size < count) {
            for (pair in withDist) {
                if (picked.none { it.first.id == pair.first.id }) {
                    picked.add(pair)
                    if (picked.size >= count) break
                }
            }
        }
        return picked
    }

    /**
     * Privacy-first auto-detection of user's current origin node using live IP city (if known)
     * or device TimeZone ID — requires zero Android location permissions.
     */
    fun resolveAutoOriginNode(liveIpLocation: String? = null): UserOriginNode {
        val loc = liveIpLocation?.trim().orEmpty()
        if (loc.isNotBlank() && loc != "—") {
            matchKnownCity(loc)?.let { preset ->
                return preset.copy(isManualOverride = false, sourceLabel = "Live IP")
            }
        }

        val tzId = TimeZone.getDefault().id
        val byTz = when {
            tzId.contains("Manila", true) -> UserOriginNode("Manila, PH", "PH", 14.5995, 120.9842, false, "Timezone")
            tzId.contains("Singapore", true) || tzId.contains("Kuala_Lumpur", true) -> UserOriginNode("Singapore, SG", "SG", 1.3521, 103.8198, false, "Timezone")
            tzId.contains("Tokyo", true) -> UserOriginNode("Tokyo, JP", "JP", 35.6762, 139.6503, false, "Timezone")
            tzId.contains("Seoul", true) -> UserOriginNode("Seoul, KR", "KR", 37.5665, 126.9780, false, "Timezone")
            tzId.contains("Hong_Kong", true) || tzId.contains("Taipei", true) -> UserOriginNode("Hong Kong, HK", "HK", 22.3193, 114.1694, false, "Timezone")
            tzId.contains("Sydney", true) || tzId.contains("Melbourne", true) -> UserOriginNode("Sydney, AU", "AU", -33.8688, 151.2093, false, "Timezone")
            tzId.contains("Kolkata", true) || tzId.contains("Mumbai", true) -> UserOriginNode("Mumbai, IN", "IN", 19.0760, 72.8777, false, "Timezone")
            tzId.contains("Dubai", true) -> UserOriginNode("Dubai, AE", "AE", 25.2048, 55.2708, false, "Timezone")
            tzId.contains("London", true) -> UserOriginNode("London, GB", "GB", 51.5074, -0.1278, false, "Timezone")
            tzId.contains("Berlin", true) || tzId.contains("Paris", true) || tzId.contains("Amsterdam", true) -> UserOriginNode("Frankfurt, DE", "DE", 50.1109, 8.6821, false, "Timezone")
            tzId.contains("Zurich", true) -> UserOriginNode("Zurich, CH", "CH", 47.3769, 8.5417, false, "Timezone")
            tzId.contains("Stockholm", true) -> UserOriginNode("Stockholm, SE", "SE", 59.3293, 18.0686, false, "Timezone")
            tzId.contains("New_York", true) || tzId.contains("Toronto", true) -> UserOriginNode("New York, US", "US", 40.7128, -74.0060, false, "Timezone")
            tzId.contains("Chicago", true) -> UserOriginNode("Chicago, US", "US", 41.8781, -87.6298, false, "Timezone")
            tzId.contains("Los_Angeles", true) || tzId.contains("Vancouver", true) || tzId.contains("Pacific", true) -> UserOriginNode("Los Angeles, US", "US", 34.0522, -118.2437, false, "Timezone")
            tzId.contains("Sao_Paulo", true) -> UserOriginNode("Sao Paulo, BR", "BR", -23.5505, -46.6333, false, "Timezone")
            tzId.contains("Johannesburg", true) -> UserOriginNode("Johannesburg, ZA", "ZA", -26.2041, 28.0473, false, "Timezone")
            else -> {
                // Estimate longitude cleanly from raw UTC offset (15° per hour)
                val offsetHours = TimeZone.getDefault().rawOffset / 3_600_000.0
                val estLng = (offsetHours * 15.0).coerceIn(-165.0, 165.0)
                val estLat = if (offsetHours in 5.0..10.0) 15.0 else 36.0
                val offsetLabel = if (offsetHours >= 0) "UTC+${offsetHours.roundToInt()}" else "UTC${offsetHours.roundToInt()}"
                UserOriginNode("Local ($offsetLabel)", "LOC", estLat, estLng, false, "Timezone")
            }
        }
        return byTz
    }

    private fun matchKnownCity(locationText: String): UserOriginNode? {
        return originPresets.firstOrNull { preset ->
            val city = preset.label.substringBefore(",").trim()
            locationText.contains(city, ignoreCase = true) ||
                locationText.contains(preset.countryCode, ignoreCase = true)
        }
    }

    /**
     * Combines real active probe latency with physical fiber propagation RTT for regional comparison
     * when starter demo hosts fall back to 1.1.1.1 anycast, preserving realistic regional differences.
     */
    fun computeHubProbeRtt(
        measuredMs: Float?,
        distanceKm: Int,
        serverLoadPercent: Int,
        isDirectHostProbe: Boolean
    ): Int {
        val fiberRttFloor = (distanceKm * 0.0115).roundToInt().coerceAtLeast(4)
        val loadPenalty = (serverLoadPercent * 0.14).roundToInt()
        return if (measuredMs != null) {
            if (isDirectHostProbe) {
                measuredMs.roundToInt().coerceAtLeast(1)
            } else {
                // Anchor to live device RTT + physical geodesic distance delta so closest hub metrics reflect reality
                (measuredMs.roundToInt() + fiberRttFloor + loadPenalty).coerceIn(8, 450)
            }
        } else {
            (fiberRttFloor + loadPenalty + 18).coerceIn(14, 480)
        }
    }

    fun formatDistanceKm(km: Int): String {
        return if (km >= 1000) {
            String.format(java.util.Locale.US, "%,d km", km)
        } else {
            "$km km"
        }
    }
}
