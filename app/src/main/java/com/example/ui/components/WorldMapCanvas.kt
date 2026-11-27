package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ConnectionState
import com.example.model.ProbeTransportMode
import com.example.model.SecureCoreHub
import com.example.model.ServerNode
import com.example.model.SmartConnectState
import com.example.model.UserOriginNode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NordPalette
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.ui.theme.ProtonPalette
import com.example.ui.theme.StrongholdPalette
import com.example.utils.GeodesicMathEngine
import kotlin.math.hypot

enum class WorldMapTheme {
    PROTON, NORD, STRONGHOLD
}

private data class MapPalette(
    val ocean: Color,
    val landFill: Color,
    val landStroke: Color,
    val gridLine: Color,
    val pinIdle: Color,
    val pinActive: Color,
    val arcColor: Color,
    val shieldHubColor: Color
)

private fun paletteFor(theme: WorldMapTheme, isDark: Boolean): MapPalette = when (theme) {
    WorldMapTheme.PROTON -> MapPalette(
        ocean = if (isDark) Color(0xFF100E18) else Color(0xFFE7E2F7),
        landFill = if (isDark) Color(0xFF231E38) else Color(0xFFCBBFF2),
        landStroke = ProtonPalette.RoyalViolet.copy(alpha = 0.45f),
        gridLine = ProtonPalette.RoyalViolet.copy(alpha = 0.14f),
        pinIdle = ProtonPalette.RoyalViolet,
        pinActive = ProtonPalette.CyberMint,
        arcColor = ProtonPalette.CyberMint,
        shieldHubColor = OmniGold
    )
    WorldMapTheme.NORD -> MapPalette(
        ocean = if (isDark) Color(0xFF080E20) else Color(0xFFDFEAFD),
        landFill = if (isDark) Color(0xFF172549) else Color(0xFFBACFF7),
        landStroke = NordPalette.ArcticBlue.copy(alpha = 0.45f),
        gridLine = NordPalette.ArcticBlue.copy(alpha = 0.14f),
        pinIdle = NordPalette.ArcticBlue,
        pinActive = NordPalette.ConnectedEmerald,
        arcColor = NordPalette.ConnectedEmerald,
        shieldHubColor = OmniGold
    )
    WorldMapTheme.STRONGHOLD -> MapPalette(
        ocean = if (isDark) Color(0xFF090D11) else Color(0xFFE2EBE7),
        landFill = if (isDark) Color(0xFF19242E) else Color(0xFFB7D1C6),
        landStroke = StrongholdPalette.ArmoredEmerald.copy(alpha = 0.45f),
        gridLine = StrongholdPalette.ArmoredEmerald.copy(alpha = 0.13f),
        pinIdle = StrongholdPalette.TacticalAmber,
        pinActive = StrongholdPalette.ArmoredEmerald,
        arcColor = StrongholdPalette.ArmoredEmerald,
        shieldHubColor = StrongholdPalette.TacticalAmber
    )
}

private fun latencyTierColor(pingMs: Int?): Color = when {
    pingMs == null -> OmniCyan
    pingMs < 60 -> OmniEmerald
    pingMs < 120 -> OmniCyan
    pingMs < 200 -> OmniGold
    else -> OmniCrimson
}

// Stylized equirectangular continent outlines as (lng, lat) coordinate lists
private val worldContinents: List<List<Pair<Float, Float>>> = listOf(
    // North America
    listOf(
        -165f to 66f, -142f to 70f, -120f to 69f, -95f to 62f, -78f to 58f,
        -60f to 47f, -72f to 40f, -81f to 25f, -88f to 21f, -97f to 26f,
        -105f to 20f, -92f to 14f, -82f to 9f, -98f to 16f, -112f to 24f,
        -122f to 37f, -128f to 52f, -152f to 60f
    ),
    // Greenland
    listOf(-52f to 60f, -40f to 66f, -22f to 76f, -34f to 82f, -58f to 77f, -56f to 66f),
    // South America
    listOf(
        -79f to 10f, -64f to 10f, -50f to 2f, -35f to -6f, -38f to -16f,
        -48f to -28f, -58f to -39f, -67f to -54f, -74f to -49f, -72f to -30f,
        -81f to -6f
    ),
    // Europe
    listOf(
        -9f to 37f, -9f to 43f, -2f to 48f, 6f to 53f, 10f to 58f, 5f to 62f,
        18f to 70f, 32f to 70f, 44f to 66f, 48f to 55f, 38f to 46f, 28f to 41f,
        22f to 37f, 14f to 41f, 8f to 44f, 0f to 39f
    ),
    // UK / Ireland stylized
    listOf(-6f to 50f, 1f to 51f, -2f to 58f, -7f to 56f),
    // Africa
    listOf(
        -16f to 15f, -8f to 34f, 10f to 37f, 25f to 32f, 33f to 31f, 42f to 12f,
        51f to 11f, 41f to -4f, 35f to -24f, 20f to -35f, 14f to -22f,
        10f to -4f, 2f to 6f, -12f to 6f
    ),
    // Asia
    listOf(
        34f to 37f, 44f to 42f, 52f to 55f, 68f to 70f, 105f to 73f, 145f to 70f,
        172f to 64f, 160f to 55f, 140f to 52f, 130f to 41f, 122f to 31f,
        118f to 22f, 108f to 14f, 102f to 2f, 96f to 16f, 88f to 22f,
        78f to 8f, 70f to 23f, 58f to 25f, 48f to 14f, 36f to 28f
    ),
    // Japan stylized
    listOf(130f to 32f, 136f to 34f, 141f to 38f, 145f to 44f, 140f to 42f, 133f to 35f),
    // Oceania / Australia
    listOf(
        114f to -22f, 129f to -13f, 142f to -11f, 153f to -26f, 148f to -38f,
        136f to -35f, 116f to -34f
    )
)

private fun projectLatLng(
    lat: Double,
    lng: Double,
    width: Float,
    height: Float,
    zoom: Float,
    pan: Offset
): Offset {
    val normX = ((lng + 180.0) / 360.0).toFloat()
    val normY = ((84.0 - lat) / 148.0).toFloat().coerceIn(0.03f, 0.97f)
    val baseX = normX * width
    val baseY = normY * height
    val cx = width * 0.5f
    val cy = height * 0.5f
    return Offset(
        x = (baseX - cx) * zoom + cx + pan.x,
        y = (baseY - cy) * zoom + cy + pan.y
    )
}

private fun distancePointToSegment(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1e-4f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * dx
    val projY = a.y + t * dy
    return hypot(p.x - projX, p.y - projY)
}

private fun DrawScope.drawGeodesicPolylines(
    polylines: List<List<Pair<Double, Double>>>,
    width: Float,
    height: Float,
    zoom: Float,
    pan: Offset,
    color: Color,
    strokeWidth: Float,
    glowWidth: Float,
    glowAlpha: Float,
    pathEffect: PathEffect? = null,
    packetPhase: Float? = null
) {
    polylines.forEach { pts ->
        if (pts.size < 2) return@forEach
        val screenPts = pts.map { (lat, lng) -> projectLatLng(lat, lng, width, height, zoom, pan) }
        val path = Path().apply {
            screenPts.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
        }
        drawPath(
            path = path,
            color = color.copy(alpha = glowAlpha),
            style = Stroke(width = glowWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = pathEffect
            )
        )
        if (packetPhase != null && screenPts.size >= 2) {
            val scaled = packetPhase.coerceIn(0f, 0.999f) * (screenPts.size - 1)
            val idx = scaled.toInt().coerceIn(0, screenPts.size - 2)
            val frac = scaled - idx
            val a = screenPts[idx]
            val b = screenPts[idx + 1]
            val bead = Offset(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac)
            drawCircle(color = color.copy(alpha = 0.35f), radius = 8.5f, center = bead)
            drawCircle(color = Color.White, radius = 3.2f, center = bead)
        }
    }
}

@Composable
fun WorldMapCanvas(
    servers: List<ServerNode>,
    activeServer: ServerNode?,
    originServer: ServerNode?,
    connectionState: ConnectionState,
    secureCoreEnabled: Boolean,
    secureCoreHub: SecureCoreHub,
    theme: WorldMapTheme,
    isDark: Boolean,
    onConnectServer: (ServerNode) -> Unit,
    modifier: Modifier = Modifier,
    userOrigin: UserOriginNode? = null,
    smartConnectState: SmartConnectState? = null,
    onSmartConnect: (() -> Unit)? = null,
    onProbeServer: ((ServerNode) -> Unit)? = null
) {
    val palette = paletteFor(theme, isDark)
    var zoom by remember { mutableFloatStateOf(1.15f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var hoveredServerId by remember { mutableStateOf<String?>(null) }
    var pinnedServerId by remember { mutableStateOf<String?>(null) }

    val originLat = userOrigin?.lat ?: originServer?.lat ?: 14.5995
    val originLng = userOrigin?.lng ?: originServer?.lng ?: 120.9842
    val originCode = userOrigin?.countryCode ?: originServer?.countryCode ?: "AUTO"

    val activeInspectedId = hoveredServerId ?: pinnedServerId
    val inspectedServer = remember(activeInspectedId, servers) {
        if (activeInspectedId == null) null else servers.find { it.id == activeInspectedId }
    }

    val candidates = smartConnectState?.candidates.orEmpty()
    val candidateById = remember(candidates) { candidates.associateBy { it.serverId } }

    // Precompute SLERP geodesic arcs for visible candidate hubs & active server for crisp rendering + hit-testing
    val candidateArcs = remember(originLat, originLng, candidates) {
        candidates.map { cand ->
            cand to GeodesicMathEngine.sampleGeodesicArc(originLat, originLng, cand.lat, cand.lng, 28)
        }
    }
    val activeArcSingle = remember(originLat, originLng, activeServer?.id, activeServer?.lat, activeServer?.lng) {
        activeServer?.let { GeodesicMathEngine.sampleGeodesicArc(originLat, originLng, it.lat, it.lng, 32) }
    }
    val activeArcSecureSeg1 = remember(originLat, originLng, secureCoreEnabled, secureCoreHub) {
        if (secureCoreEnabled) {
            GeodesicMathEngine.sampleGeodesicArc(originLat, originLng, secureCoreHub.lat, secureCoreHub.lng, 26)
        } else null
    }
    val activeArcSecureSeg2 = remember(secureCoreEnabled, secureCoreHub, activeServer?.id) {
        if (secureCoreEnabled && activeServer != null) {
            GeodesicMathEngine.sampleGeodesicArc(secureCoreHub.lat, secureCoreHub.lng, activeServer.lat, activeServer.lng, 26)
        } else null
    }
    val inspectedPreviewArc = remember(originLat, originLng, inspectedServer?.id) {
        inspectedServer?.let { srv ->
            GeodesicMathEngine.sampleGeodesicArc(originLat, originLng, srv.lat, srv.lng, 28)
        }
    }

    fun hitTestServerOrArc(pointerPos: Offset): ServerNode? {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return null
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()

        // 1. Check direct server pin hit first (generous 38px touch/hover radius)
        var closestPin: ServerNode? = null
        var bestPinDist = 38f
        servers.forEach { srv ->
            val p = projectLatLng(srv.lat, srv.lng, w, h, zoom, pan)
            val dist = hypot(pointerPos.x - p.x, pointerPos.y - p.y)
            if (dist < bestPinDist) {
                bestPinDist = dist
                closestPin = srv
            }
        }
        if (closestPin != null) return closestPin

        // 2. Hit-test projected geodesic arc polylines (active tunnel + Smart Connect candidates)
        var closestArcServer: ServerNode? = null
        var bestArcDist = 18f

        fun checkArcPolylines(srv: ServerNode?, polylines: List<List<Pair<Double, Double>>>?) {
            if (srv == null || polylines.isNullOrEmpty()) return
            polylines.forEach { pts ->
                for (i in 0 until pts.size - 1) {
                    val a = projectLatLng(pts[i].first, pts[i].second, w, h, zoom, pan)
                    val b = projectLatLng(pts[i + 1].first, pts[i + 1].second, w, h, zoom, pan)
                    val d = distancePointToSegment(pointerPos, a, b)
                    if (d < bestArcDist) {
                        bestArcDist = d
                        closestArcServer = srv
                    }
                }
            }
        }

        if (activeServer != null) {
            if (secureCoreEnabled) {
                checkArcPolylines(activeServer, activeArcSecureSeg1)
                checkArcPolylines(activeServer, activeArcSecureSeg2)
            } else {
                checkArcPolylines(activeServer, activeArcSingle)
            }
        }
        candidateArcs.forEach { (cand, polylines) ->
            val srv = servers.find { it.id == cand.serverId }
            checkArcPolylines(srv, polylines)
        }
        return closestArcServer
    }

    val infiniteTransition = rememberInfiniteTransition(label = "mapAnim")
    val dashPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dashPhase"
    )
    val packetPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "packetPhase"
    )
    val pinPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pinPulse"
    )

    val isTunnelFlowing = connectionState == ConnectionState.CONNECTING ||
        connectionState == ConnectionState.CONNECTED

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.ocean)
            .border(1.dp, palette.landStroke.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .onSizeChanged { canvasSize = it }
            // Non-consuming pointer hover (mouse/trackpad/stylus) + live touch-scrub observer
            .pointerInput(servers, activeServer?.id, candidateArcs, zoom, pan, canvasSize) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Move -> {
                                val isHoverDevice = change.type != PointerType.Touch
                                if (isHoverDevice) {
                                    val hit = hitTestServerOrArc(change.position)
                                    hoveredServerId = hit?.id
                                } else if (event.changes.size == 1 && change.pressed) {
                                    // Single-finger touch scrub over pins & geodesic arcs updates live tooltip
                                    val hit = hitTestServerOrArc(change.position)
                                    if (hit != null) {
                                        hoveredServerId = hit.id
                                        pinnedServerId = hit.id
                                    }
                                }
                            }
                            PointerEventType.Exit -> {
                                hoveredServerId = null
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, gesturePan, gestureZoom, _ ->
                    val newZoom = (zoom * gestureZoom).coerceIn(1.0f, 3.2f)
                    val maxPanX = (canvasSize.width * (newZoom - 1f) * 0.55f).coerceAtLeast(40f)
                    val maxPanY = (canvasSize.height * (newZoom - 1f) * 0.55f).coerceAtLeast(40f)
                    zoom = newZoom
                    pan = Offset(
                        x = (pan.x + gesturePan.x).coerceIn(-maxPanX, maxPanX),
                        y = (pan.y + gesturePan.y).coerceIn(-maxPanY, maxPanY)
                    )
                }
            }
            .pointerInput(servers, activeServer?.id, candidateArcs, zoom, pan, canvasSize) {
                detectTapGestures { tapOffset ->
                    val hit = hitTestServerOrArc(tapOffset)
                    pinnedServerId = hit?.id
                    if (hit == null) hoveredServerId = null
                }
            }
            .testTag("world_map_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // 1. Graticule lat/lng lines
            for (lat in listOf(-30.0, 0.0, 30.0, 60.0)) {
                val p1 = projectLatLng(lat, -180.0, w, h, zoom, pan)
                val p2 = projectLatLng(lat, 180.0, w, h, zoom, pan)
                drawLine(palette.gridLine, p1, p2, strokeWidth = 1f)
            }
            for (lng in listOf(-120.0, -60.0, 0.0, 60.0, 120.0)) {
                val p1 = projectLatLng(80.0, lng, w, h, zoom, pan)
                val p2 = projectLatLng(-55.0, lng, w, h, zoom, pan)
                drawLine(palette.gridLine, p1, p2, strokeWidth = 1f)
            }

            // 2. Stylized Continents
            worldContinents.forEach { poly ->
                val path = Path()
                poly.forEachIndexed { idx, (lng, lat) ->
                    val pt = projectLatLng(lat.toDouble(), lng.toDouble(), w, h, zoom, pan)
                    if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }
                path.close()
                drawPath(path, color = palette.landFill)
                drawPath(path, color = palette.landStroke, style = Stroke(width = 1.4f))
            }

            val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), -dashPhase)
            val previewDashEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), -dashPhase * 0.7f)

            // 3. Smart Connect 3 Closest Regional Hub Geodesic Arcs (Latency-Tier Color-Coded)
            candidateArcs.forEach { (cand, polylines) ->
                val arcTierColor = if (cand.isWinner) {
                    OmniEmerald
                } else {
                    latencyTierColor(cand.livePingMs ?: servers.find { it.id == cand.serverId }?.pingMs)
                }
                val isHoveredCand = cand.serverId == activeInspectedId
                val strokeW = when {
                    cand.isWinner -> 3.0f
                    isHoveredCand -> 2.8f
                    else -> 1.8f
                }
                drawGeodesicPolylines(
                    polylines = polylines,
                    width = w,
                    height = h,
                    zoom = zoom,
                    pan = pan,
                    color = arcTierColor.copy(alpha = if (cand.isWinner || isHoveredCand || cand.isProbing) 0.95f else 0.58f),
                    strokeWidth = strokeW,
                    glowWidth = strokeW * 2.5f,
                    glowAlpha = if (cand.isWinner || isHoveredCand) 0.28f else 0.14f,
                    pathEffect = if (cand.isWinner) null else previewDashEffect,
                    packetPhase = if (cand.isProbing || cand.isWinner) packetPhase else null
                )
            }

            // 4. Hovered / Inspected Non-Candidate Relay Hub Preview Geodesic Arc
            if (inspectedServer != null && inspectedPreviewArc != null && inspectedServer.id != activeServer?.id) {
                val inspColor = latencyTierColor(inspectedServer.pingMs)
                drawGeodesicPolylines(
                    polylines = inspectedPreviewArc,
                    width = w,
                    height = h,
                    zoom = zoom,
                    pan = pan,
                    color = inspColor,
                    strokeWidth = 2.6f,
                    glowWidth = 7.0f,
                    glowAlpha = 0.26f,
                    pathEffect = previewDashEffect,
                    packetPhase = packetPhase
                )
            }

            // 5. Active Tunnel Geodesic Arc (1-Hop or 2-Hop Secure Core Relay)
            if (activeServer != null) {
                val activeColor = if (isTunnelFlowing) latencyTierColor(activeServer.pingMs) else palette.arcColor.copy(alpha = 0.45f)
                if (secureCoreEnabled && activeArcSecureSeg1 != null && activeArcSecureSeg2 != null) {
                    val hubPt = projectLatLng(secureCoreHub.lat, secureCoreHub.lng, w, h, zoom, pan)
                    drawGeodesicPolylines(
                        polylines = activeArcSecureSeg1,
                        width = w,
                        height = h,
                        zoom = zoom,
                        pan = pan,
                        color = palette.shieldHubColor,
                        strokeWidth = if (isTunnelFlowing) 3.2f else 2.0f,
                        glowWidth = 7.5f,
                        glowAlpha = if (isTunnelFlowing) 0.30f else 0.14f,
                        pathEffect = if (isTunnelFlowing) dashedEffect else previewDashEffect,
                        packetPhase = if (isTunnelFlowing) packetPhase else null
                    )
                    drawGeodesicPolylines(
                        polylines = activeArcSecureSeg2,
                        width = w,
                        height = h,
                        zoom = zoom,
                        pan = pan,
                        color = activeColor,
                        strokeWidth = if (isTunnelFlowing) 3.2f else 2.0f,
                        glowWidth = 7.5f,
                        glowAlpha = if (isTunnelFlowing) 0.30f else 0.14f,
                        pathEffect = if (isTunnelFlowing) dashedEffect else previewDashEffect,
                        packetPhase = if (isTunnelFlowing) (packetPhase + 0.5f) % 1f else null
                    )
                    // Midpoint Secure Core Shield Hub
                    drawCircle(
                        color = palette.shieldHubColor.copy(alpha = 0.26f * pinPulse),
                        radius = 17f * (0.9f + pinPulse * 0.25f),
                        center = hubPt
                    )
                    drawCircle(color = palette.shieldHubColor, radius = 7.2f, center = hubPt)
                    drawCircle(color = Color.White, radius = 3.0f, center = hubPt)
                } else if (activeArcSingle != null) {
                    drawGeodesicPolylines(
                        polylines = activeArcSingle,
                        width = w,
                        height = h,
                        zoom = zoom,
                        pan = pan,
                        color = activeColor,
                        strokeWidth = if (isTunnelFlowing) 3.4f else 2.0f,
                        glowWidth = if (isTunnelFlowing) 8.5f else 5.0f,
                        glowAlpha = if (isTunnelFlowing) 0.32f else 0.14f,
                        pathEffect = if (isTunnelFlowing) dashedEffect else previewDashEffect,
                        packetPhase = if (isTunnelFlowing) packetPhase else null
                    )
                }
            }

            // 6. Pulsing User Origin Beacon ("YOU" node)
            val originPt = projectLatLng(originLat, originLng, w, h, zoom, pan)
            drawCircle(
                color = OmniCyan.copy(alpha = 0.24f * (1.2f - pinPulse * 0.5f)),
                radius = 14f + 10f * pinPulse,
                center = originPt
            )
            drawCircle(
                color = OmniCyan.copy(alpha = 0.45f),
                radius = 9.5f,
                center = originPt,
                style = Stroke(width = 1.8f)
            )
            drawCircle(color = OmniCyan, radius = 5.4f, center = originPt)
            drawCircle(color = Color.White, radius = 2.4f, center = originPt)

            // 7. Clickable / Hoverable Glowing Server Pins
            servers.forEach { srv ->
                val pt = projectLatLng(srv.lat, srv.lng, w, h, zoom, pan)
                val isSelected = srv.id == activeServer?.id
                val isInspected = srv.id == activeInspectedId
                val cand = candidateById[srv.id]
                val isWinner = cand?.isWinner == true
                val isCandidate = cand != null

                val pinColor = when {
                    isWinner -> OmniEmerald
                    isSelected -> latencyTierColor(srv.pingMs)
                    isInspected -> latencyTierColor(srv.pingMs)
                    isCandidate -> latencyTierColor(cand?.livePingMs ?: srv.pingMs)
                    else -> palette.pinIdle
                }

                if (isSelected || isInspected || isWinner || cand?.isProbing == true) {
                    drawCircle(
                        color = pinColor.copy(alpha = 0.35f * pinPulse),
                        radius = 15f + 6f * pinPulse,
                        center = pt
                    )
                }
                if (isCandidate) {
                    drawCircle(
                        color = pinColor.copy(alpha = 0.7f),
                        radius = 9.5f,
                        center = pt,
                        style = Stroke(width = 1.6f)
                    )
                }
                drawCircle(color = pinColor.copy(alpha = 0.35f), radius = 8.5f, center = pt)
                drawCircle(
                    color = pinColor,
                    radius = if (isSelected || isWinner || isInspected) 6.0f else 4.3f,
                    center = pt
                )
                drawCircle(color = Color.White, radius = 2.0f, center = pt)
            }
        }

        // Top-Left Route Legend Badge + Optional Quick Smart Connect Pill
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xCC080C16))
                    .border(1.dp, OmniCyan.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (secureCoreEnabled) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = palette.shieldHubColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = buildString {
                        append(originCode)
                        if (secureCoreEnabled) append(" → ${secureCoreHub.code}")
                        append(" → ${activeServer?.countryCode ?: "EXIT"}")
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            if (onSmartConnect != null) {
                val running = smartConnectState?.isRunning == true
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (running) OmniGold.copy(alpha = 0.92f) else OmniEmerald.copy(alpha = 0.92f))
                        .clickable(enabled = !running) { onSmartConnect() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("map_quick_smart_connect_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (running) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(10.dp),
                            strokeWidth = 1.6.dp,
                            color = Color(0xFF041410)
                        )
                        Text(
                            text = "Probing…",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF041410)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = stringResource(R.string.cd_smart_connect),
                            tint = Color(0xFF041410),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Smart",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF041410)
                        )
                    }
                }
            }
        }

        // Top-Right Zoom & Reset Controls
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xCC0B101C)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { zoom = (zoom - 0.35f).coerceIn(1.0f, 3.2f) },
                modifier = Modifier
                    .size(32.dp)
                    .testTag("map_zoom_out_btn")
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = { zoom = (zoom + 0.35f).coerceIn(1.0f, 3.2f) },
                modifier = Modifier
                    .size(32.dp)
                    .testTag("map_zoom_in_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    zoom = 1.15f
                    pan = Offset.Zero
                },
                modifier = Modifier
                    .size(32.dp)
                    .testTag("map_reset_view_btn")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Reset map view", tint = palette.pinActive, modifier = Modifier.size(15.dp))
            }
        }

        // Floating Real-Time Geodesic Ping Hover / Tap-Scrub Tooltip
        AnimatedVisibility(
            visible = inspectedServer != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(8.dp)
        ) {
            inspectedServer?.let { node ->
                val cand = candidateById[node.id]
                val displayPing = cand?.livePingMs ?: node.pingMs
                val tierColor = latencyTierColor(displayPing)
                val distanceKm = cand?.distanceKm ?: GeodesicMathEngine.haversineDistanceKm(
                    originLat, originLng, node.lat, node.lng
                )
                val probeTag = when (cand?.probeMode) {
                    ProbeTransportMode.ICMP -> "ICMP"
                    ProbeTransportMode.TCP_FALLBACK -> "TCP RTT"
                    ProbeTransportMode.TIMEOUT -> "TIMEOUT"
                    else -> "RTT"
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xF00D1424),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, tierColor.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                        .testTag("map_hover_ping_tooltip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(node.flag, fontSize = 19.sp)
                            Spacer(Modifier.width(7.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "${node.city}, ${node.countryCode}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(tierColor.copy(alpha = 0.22f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = if (cand?.isProbing == true) "PROBING" else "${displayPing}ms $probeTag",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tierColor
                                        )
                                    }
                                }
                                Text(
                                    text = "${GeodesicMathEngine.formatDistanceKm(distanceKm)} • Load ${node.loadPercent}%" +
                                        if (cand?.isWinner == true) " • FASTEST" else "",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = Color(0xFFB5C4DB),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (onProbeServer != null) {
                                IconButton(
                                    onClick = { onProbeServer(node) },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(OmniCyan.copy(alpha = 0.16f))
                                        .testTag("map_pin_probe_btn")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Refresh live ping",
                                        tint = OmniCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    onConnectServer(node)
                                    pinnedServerId = null
                                    hoveredServerId = null
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = tierColor),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("map_pin_connect_btn")
                            ) {
                                Text(
                                    "Connect",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF041410)
                                )
                            }
                            IconButton(
                                onClick = {
                                    pinnedServerId = null
                                    hoveredServerId = null
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close pin tooltip",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
