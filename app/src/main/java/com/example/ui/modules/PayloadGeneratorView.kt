package com.example.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VpnAppState
import com.example.ui.components.PayloadSyntaxText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.UriParser
import com.example.viewmodel.VpnViewModel

private data class PayloadValidation(
    val isValid: Boolean,
    val warnings: List<String>
)

private val PAYLOAD_TAGS = listOf(
    "[host]", "[port]", "[host_port]", "[protocol]", "[netData]",
    "[cr]", "[lf]", "[crlf]", "[lfcr]", "[ua]",
    "[raw]", "[real_raw]", "[split]", "[delay_split]", "[rotate=a;b]"
)

private fun compileHttpPayload(
    rawUrlHost: String,
    useRotate: Boolean,
    injectionMethod: String,
    requestMethod: String,
    frontQuery: Boolean,
    backQuery: Boolean,
    onlineHost: Boolean,
    forwardHost: Boolean,
    reverseProxy: Boolean,
    keepAlive: Boolean,
    userAgent: Boolean,
    dualConnect: Boolean,
    rawMode: Boolean,
    wsUpgrade: Boolean,
    splitMode: String
): String {
    val hosts = rawUrlHost.split(";").map { it.trim() }.filter { it.isNotEmpty() }
    val hostToken = when {
        hosts.size > 1 && useRotate -> "[rotate=${hosts.joinToString(";")}]"
        hosts.isNotEmpty() -> hosts.first()
        else -> "[host]"
    }

    val target = buildString {
        if (frontQuery) append("$hostToken@")
        append("[host_port]")
        if (backQuery) append("@$hostToken")
    }

    val headers = buildString {
        append("Host: $hostToken[crlf]")
        if (onlineHost) append("X-Online-Host: $hostToken[crlf]")
        if (forwardHost) append("X-Forward-Host: $hostToken[crlf]")
        if (reverseProxy) append("X-Forwarded-For: $hostToken[crlf]")
        if (keepAlive) append("Connection: Keep-Alive[crlf]")
        if (userAgent) append("User-Agent: [ua][crlf]")
        if (wsUpgrade) append("Connection: Upgrade[crlf]Upgrade: websocket[crlf]")
    }

    val splitTag = when (splitMode) {
        "Instant Split" -> "[split]"
        "Delay Split" -> "[delay_split]"
        else -> ""
    }

    val connectLine = if (rawMode) "[raw]" else "CONNECT $target [protocol]"
    val methodLine = "$requestMethod http://$hostToken/ [protocol]"

    val assembled = when (injectionMethod) {
        "Front Inject" -> buildString {
            append("$methodLine[crlf]$headers[crlf]")
            if (splitTag.isNotEmpty()) append(splitTag)
            append("$connectLine[crlf][crlf]")
        }
        "Back Inject" -> buildString {
            append("$connectLine[crlf]")
            if (splitTag.isNotEmpty()) append(splitTag)
            append("$methodLine[crlf]$headers[crlf]")
        }
        else -> buildString {
            val baseLine = if (requestMethod == "CONNECT") connectLine else "$requestMethod / [protocol]"
            append("$baseLine[crlf]")
            if (splitTag.isNotEmpty()) append(splitTag)
            append("$headers[crlf]")
        }
    }

    return if (dualConnect) {
        "$assembled[crlf]CONNECT $target [protocol][crlf][crlf]"
    } else {
        assembled
    }
}

private fun validatePayloadSyntax(payload: String): PayloadValidation {
    val warnings = mutableListOf<String>()
    if (!payload.contains("[crlf][crlf]", ignoreCase = true) && !payload.contains("\r\n\r\n")) {
        warnings += "Missing [crlf][crlf] HTTP header terminator"
    }
    var depth = 0
    var bracketError = false
    for (ch in payload) {
        if (ch == '[') depth++
        else if (ch == ']') {
            depth--
            if (depth < 0) bracketError = true
        }
    }
    if (depth != 0 || bracketError) {
        warnings += "Unclosed or mismatched [tag] brackets"
    }
    if (!payload.contains("Host:", ignoreCase = true)) {
        warnings += "Missing Host: header"
    }
    return PayloadValidation(isValid = warnings.isEmpty(), warnings = warnings)
}

@Composable
fun PayloadGeneratorView(
    state: VpnAppState,
    viewModel: VpnViewModel
) {
    val clipboard = LocalClipboardManager.current

    var hostInput by remember { mutableStateOf(state.sniHost.ifBlank { "cdn.cloudflare-edge.net;bug.cloudfront.net" }) }
    var useRotate by remember { mutableStateOf(hostInput.contains(";")) }
    var injectionMethod by remember { mutableStateOf("Normal") }
    var requestMethod by remember { mutableStateOf("GET") }
    var frontQuery by remember { mutableStateOf(false) }
    var backQuery by remember { mutableStateOf(false) }

    var onlineHost by remember { mutableStateOf(true) }
    var forwardHost by remember { mutableStateOf(false) }
    var reverseProxy by remember { mutableStateOf(false) }
    var keepAlive by remember { mutableStateOf(true) }
    var userAgent by remember { mutableStateOf(false) }
    var dualConnect by remember { mutableStateOf(false) }
    var rawMode by remember { mutableStateOf(false) }
    var wsUpgrade by remember { mutableStateOf(true) }
    var splitMode by remember { mutableStateOf("None") }

    var payloadField by remember {
        mutableStateOf(TextFieldValue(state.customPayload))
    }
    var userEditedManually by remember { mutableStateOf(false) }
    var simTranscript by remember { mutableStateOf<String?>(null) }

    // Live compile preview whenever builder controls change (never overwrites active tunnel until Apply tapped)
    LaunchedEffect(
        hostInput, useRotate, injectionMethod, requestMethod,
        frontQuery, backQuery, onlineHost, forwardHost, reverseProxy,
        keepAlive, userAgent, dualConnect, rawMode, wsUpgrade, splitMode
    ) {
        if (!userEditedManually) {
            val compiled = compileHttpPayload(
                rawUrlHost = hostInput,
                useRotate = useRotate,
                injectionMethod = injectionMethod,
                requestMethod = requestMethod,
                frontQuery = frontQuery,
                backQuery = backQuery,
                onlineHost = onlineHost,
                forwardHost = forwardHost,
                reverseProxy = reverseProxy,
                keepAlive = keepAlive,
                userAgent = userAgent,
                dualConnect = dualConnect,
                rawMode = rawMode,
                wsUpgrade = wsUpgrade,
                splitMode = splitMode
            )
            payloadField = TextFieldValue(compiled, selection = TextRange(compiled.length))
        }
    }

    val validation = remember(payloadField.text) { validatePayloadSyntax(payloadField.text) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Preset Templates
        StudioSectionCard(title = "One-Tap Payload Presets", accent = OmniGold) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PresetChip("Cloudflare WS 101") {
                    userEditedManually = false
                    hostInput = "cdn.cloudflare-edge.net"
                    useRotate = false
                    injectionMethod = "Normal"
                    requestMethod = "GET"
                    onlineHost = true
                    forwardHost = false
                    reverseProxy = false
                    keepAlive = true
                    userAgent = false
                    dualConnect = false
                    rawMode = false
                    wsUpgrade = true
                    splitMode = "None"
                }
                PresetChip("CloudFront Front-Inject") {
                    userEditedManually = false
                    hostInput = "d111111abcdef8.cloudfront.net"
                    useRotate = false
                    injectionMethod = "Front Inject"
                    requestMethod = "GET"
                    onlineHost = true
                    forwardHost = true
                    reverseProxy = false
                    keepAlive = true
                    userAgent = true
                    dualConnect = false
                    rawMode = false
                    wsUpgrade = true
                    splitMode = "None"
                }
                PresetChip("Direct Keep-Alive") {
                    userEditedManually = false
                    hostInput = "m.google.com"
                    useRotate = false
                    injectionMethod = "Normal"
                    requestMethod = "CONNECT"
                    onlineHost = false
                    forwardHost = false
                    reverseProxy = false
                    keepAlive = true
                    userAgent = false
                    dualConnect = false
                    rawMode = false
                    wsUpgrade = false
                    splitMode = "None"
                }
                PresetChip("Split Anti-DPI") {
                    userEditedManually = false
                    hostInput = "cdn1.edge.net;cdn2.edge.net"
                    useRotate = true
                    injectionMethod = "Back Inject"
                    requestMethod = "POST"
                    onlineHost = true
                    forwardHost = false
                    reverseProxy = true
                    keepAlive = true
                    userAgent = true
                    dualConnect = true
                    rawMode = false
                    wsUpgrade = false
                    splitMode = "Delay Split"
                }
            }
        }

        // URL / Host & Injection Controls
        StudioSectionCard(title = "URL / Host & Request Compiler", accent = OmniCyan) {
            StudioTextField(
                label = "Bug Host / URL (use ; for multi-host rotation)",
                value = hostInput,
                onValueChange = {
                    userEditedManually = false
                    hostInput = it
                }
            )
            StudioSwitchRow(
                title = "Auto [rotate=host1;host2] Multi-Host Tag",
                subtitle = "Wraps semicolon-separated hosts inside [rotate=...]",
                checked = useRotate,
                onCheckedChange = {
                    userEditedManually = false
                    useRotate = it
                }
            )
            StudioChipRow(
                label = "Injection Method",
                options = listOf("Normal", "Front Inject", "Back Inject"),
                selected = injectionMethod,
                onSelect = {
                    userEditedManually = false
                    injectionMethod = it
                }
            )
            StudioChipRow(
                label = "HTTP Request Method",
                options = listOf("GET", "POST", "HEAD", "CONNECT", "PUT", "OPTIONS", "PATCH", "TRACE"),
                selected = requestMethod,
                accent = OmniGold,
                onSelect = {
                    userEditedManually = false
                    requestMethod = it
                }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactCheckbox("Front Query", frontQuery, Modifier.weight(1f)) {
                    userEditedManually = false; frontQuery = it
                }
                CompactCheckbox("Back Query", backQuery, Modifier.weight(1f)) {
                    userEditedManually = false; backQuery = it
                }
            }
            StudioChipRow(
                label = "TCP Split Anti-DPI Mode",
                options = listOf("None", "Instant Split", "Delay Split"),
                selected = splitMode,
                accent = OmniAmber,
                onSelect = {
                    userEditedManually = false
                    splitMode = it
                }
            )
        }

        // 8 Extra Header Checkboxes
        StudioSectionCard(title = "Extra HTTP Headers & Flags", accent = OmniEmerald) {
            Row(modifier = Modifier.fillMaxWidth()) {
                CompactCheckbox("Online Host", onlineHost, Modifier.weight(1f)) { userEditedManually = false; onlineHost = it }
                CompactCheckbox("Forward Host", forwardHost, Modifier.weight(1f)) { userEditedManually = false; forwardHost = it }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                CompactCheckbox("Reverse Proxy", reverseProxy, Modifier.weight(1f)) { userEditedManually = false; reverseProxy = it }
                CompactCheckbox("Keep-Alive", keepAlive, Modifier.weight(1f)) { userEditedManually = false; keepAlive = it }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                CompactCheckbox("User-Agent", userAgent, Modifier.weight(1f)) { userEditedManually = false; userAgent = it }
                CompactCheckbox("Dual Connect", dualConnect, Modifier.weight(1f)) { userEditedManually = false; dualConnect = it }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                CompactCheckbox("Raw ([raw])", rawMode, Modifier.weight(1f)) { userEditedManually = false; rawMode = it }
                CompactCheckbox("WS Upgrade", wsUpgrade, Modifier.weight(1f)) { userEditedManually = false; wsUpgrade = it }
            }
        }

        // 15-Chip Cursor-Aware Tag Insertion Bar + Editable Payload + Syntax Preview + Validator
        StudioSectionCard(
            title = "Live Compiled Payload & Syntax Validator",
            accent = OmniCyan,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (validation.isValid) OmniEmerald.copy(alpha = 0.16f)
                            else OmniCrimson.copy(alpha = 0.18f)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = if (validation.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (validation.isValid) OmniEmerald else OmniCrimson,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (validation.isValid) "VALID HTTP" else "${validation.warnings.size} WARN",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (validation.isValid) OmniEmerald else OmniCrimson
                    )
                }
            }
        ) {
            Text(
                text = "Tap any tag to insert at cursor:",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                PAYLOAD_TAGS.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(OmniAmber.copy(alpha = 0.16f))
                            .border(1.dp, OmniAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .clickable {
                                userEditedManually = true
                                val current = payloadField.text
                                val start = payloadField.selection.min.coerceIn(0, current.length)
                                val end = payloadField.selection.max.coerceIn(0, current.length)
                                val next = current.replaceRange(start, end, tag)
                                val cursor = start + tag.length
                                payloadField = TextFieldValue(next, selection = TextRange(cursor))
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("insert_tag_${tag.replace("[", "").replace("]", "")}")
                    ) {
                        Text(
                            text = tag,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = OmniAmber
                        )
                    }
                }
            }

            OutlinedTextField(
                value = payloadField,
                onValueChange = {
                    userEditedManually = true
                    payloadField = it
                },
                label = { Text("Editable Payload Draft (Live Preview — Not Committed Yet)", fontSize = 11.sp) },
                minLines = 3,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payload_draft_editor")
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OmniCyan.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                color = if (state.settings.nightMode) Color(0xFF070B12) else Color(0xFFF8FAFC)
            ) {
                Box(modifier = Modifier.padding(10.dp)) {
                    PayloadSyntaxText(payload = payloadField.text, isDark = state.settings.nightMode)
                }
            }

            if (validation.warnings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    validation.warnings.forEach { warn ->
                        Text("• $warn", fontSize = 10.sp, color = OmniCrimson, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Commit / Copy / Simulate Actions
        Button(
            onClick = { viewModel.applyCompiledPayload(payloadField.text) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("apply_payload_to_tunnel_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
        ) {
            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Apply to Active Tunnel", fontWeight = FontWeight.Bold)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(payloadField.text))
                    viewModel.notifyMessage("Payload copied to clipboard")
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("copy_compiled_payload_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy Payload", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    simTranscript = UriParser.simulateHttpConnectHandshake(
                        ssh = state.protocolConfigs.ssh,
                        rawPayload = payloadField.text
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("simulate_payload_proxy_btn")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Simulate Proxy Test", fontSize = 11.sp)
            }
        }

        if (simTranscript != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OmniEmerald.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF070B12)
            ) {
                Text(
                    text = simTranscript ?: "",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = Color(0xFF86EFAC),
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(OmniGold.copy(alpha = 0.16f))
            .border(1.dp, OmniGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = OmniGold
        )
    }
}

@Composable
private fun CompactCheckbox(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, fontSize = 11.sp, maxLines = 1)
    }
}
