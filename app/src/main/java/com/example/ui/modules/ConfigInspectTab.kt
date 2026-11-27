package com.example.ui.modules

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SavedConfig
import com.example.model.VpnAppState
import com.example.ui.components.PayloadSyntaxText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.ConfigCrypto
import com.example.utils.ConfigParseResult
import com.example.utils.InspectedConfigData
import com.example.viewmodel.VpnViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfigInspectTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    rawInput: String,
    filenameHint: String?,
    parseResult: ConfigParseResult?,
    onRawInputChange: (String, String?) -> Unit,
    onParseResultChange: (ConfigParseResult?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var passphrase by remember(parseResult) { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var unlockError by remember(parseResult) { mutableStateOf<String?>(null) }
    var isDecrypting by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val name = uri.lastPathSegment?.substringAfterLast("/")?.substringAfterLast(":")
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                name to text
            }.onSuccess { (name, text) ->
                if (!text.isNullOrBlank()) {
                    onRawInputChange(text, name)
                    val parsed = ConfigCrypto.parseAnyConfigInput(text, name)
                    onParseResultChange(parsed)
                    viewModel.notifyMessage("Loaded ${name ?: "config file"}")
                } else {
                    viewModel.notifyMessage("Selected file was empty")
                }
            }.onFailure {
                viewModel.notifyMessage("Unable to read selected file")
            }
        }
    }

    fun copyText(label: String, value: String) {
        if (value.isBlank()) return
        clipboard.setText(AnnotatedString(value))
        viewModel.notifyMessage("Copied $label")
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Universal Import Zone
        StudioSectionCard(
            title = "Universal Import & Sniffer Zone",
            accent = OmniCyan,
            trailing = {
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.testTag("inspect_pick_file_btn")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pick File", fontSize = 11.sp)
                }
            }
        ) {
            Text(
                text = "Supports .ehi, .hc, .ovpn, .npv4, .hat, .conf, .json, Base64 containers, and vmess/vless/trojan/ss/hysteria2 URIs.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = rawInput,
                onValueChange = { onRawInputChange(it, filenameHint) },
                label = { Text("Paste Config JSON, Base64 (OMNI1://), .ovpn, .conf, or Share URI", fontSize = 11.sp) },
                minLines = 4,
                maxLines = 7,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspect_paste_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val result = ConfigCrypto.parseAnyConfigInput(rawInput, filenameHint)
                        onParseResultChange(result)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inspect_decode_btn")
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Inspect / Decode", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        onRawInputChange("", null)
                        onParseResultChange(null)
                    },
                    modifier = Modifier.testTag("inspect_clear_btn")
                ) {
                    Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", fontSize = 12.sp)
                }
            }
        }

        // Result Rendering: Invalid / Locked / Unlocked
        when (parseResult) {
            null -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = "Tip: Pick a file, paste any share URI, or switch to Saved Vault to test unlocking the 2 real AES-256-GCM demo configs.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            is ConfigParseResult.Invalid -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OmniCrimson.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    color = OmniCrimson.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = parseResult.errorMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = OmniCrimson,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            is ConfigParseResult.Locked -> {
                // Sleek Amber/Gold AES-256-GCM Password Unlock Prompt with shake animation
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                        .border(1.5.dp, OmniGold, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = OmniGold, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(parseResult.filename, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        "${parseResult.formatLabel} • ${parseResult.encryptedPackage.alg} (${parseResult.encryptedPackage.kdf})",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = OmniGold
                                    )
                                }
                            }
                            if (!parseResult.demoPasswordHint.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(OmniAmber.copy(alpha = 0.22f))
                                        .border(1.dp, OmniAmber.copy(alpha = 0.6f), RoundedCornerShape(99.dp))
                                        .clickable {
                                            passphrase = parseResult.demoPasswordHint
                                            unlockError = null
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("demo_pass_hint_pill")
                                ) {
                                    Text(
                                        text = "Demo: ${parseResult.demoPasswordHint}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OmniAmber
                                    )
                                }
                            }
                        }

                        // Active Lock Flags
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (parseResult.lockFlags.payload) LockFlagBadge("Payload Locked")
                            if (parseResult.lockFlags.proxy) LockFlagBadge("Proxy Locked")
                            if (parseResult.lockFlags.sni) LockFlagBadge("SNI Locked")
                            if (parseResult.lockFlags.credentials) LockFlagBadge("Credentials Locked")
                        }

                        if (!parseResult.creatorNote.isNullOrBlank()) {
                            Text(
                                text = "Creator Note: ${parseResult.creatorNote}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Expiry: ${parseResult.expiryDate ?: "Never"}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = passphrase,
                            onValueChange = {
                                passphrase = it
                                unlockError = null
                            },
                            label = { Text("Enter Config Passphrase") },
                            singleLine = true,
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        imageVector = if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle passphrase visibility"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlock_passphrase_input")
                        )

                        if (unlockError != null) {
                            Text(
                                text = unlockError ?: "",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = OmniCrimson
                            )
                        }

                        Button(
                            onClick = {
                                if (isDecrypting) return@Button
                                isDecrypting = true
                                unlockError = null
                                scope.launch {
                                    val decoded = withContext(Dispatchers.Default) {
                                        runCatching {
                                            val json = ConfigCrypto.decryptConfigPayload(parseResult.encryptedPackage, passphrase)
                                            ConfigCrypto.jsonToInspected(
                                                obj = json,
                                                fallbackFilename = parseResult.filename,
                                                fallbackFormat = parseResult.format,
                                                wasLocked = true,
                                                lockFlags = parseResult.lockFlags,
                                                rawSource = parseResult.rawSource
                                            )
                                        }
                                    }
                                    isDecrypting = false
                                    decoded.onSuccess { data ->
                                        onParseResultChange(ConfigParseResult.Unlocked(data))
                                        viewModel.notifyMessage("Unlocked ${data.filename} via AES-256-GCM!")
                                    }.onFailure { err ->
                                        unlockError = err.message ?: "Invalid password or corrupted config"
                                        // Smooth horizontal shake animation on wrong passphrase
                                        for (dx in listOf(-22f, 22f, -16f, 16f, -8f, 8f, 0f)) {
                                            shakeOffset.animateTo(dx, animationSpec = tween(42))
                                        }
                                    }
                                }
                            },
                            enabled = !isDecrypting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlock_config_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = OmniGold, contentColor = Color(0xFF0A0A0F))
                        ) {
                            if (isDecrypting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF0A0A0F))
                                Spacer(Modifier.width(8.dp))
                                Text("Deriving PBKDF2-SHA256 Key...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("UNLOCK CONFIG", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            is ConfigParseResult.Unlocked -> {
                InspectorBreakdownCard(
                    data = parseResult.data,
                    isDark = state.settings.nightMode,
                    onCopy = ::copyText,
                    onLoadIntoTunnel = { viewModel.loadInspectedConfigToTunnel(parseResult.data) },
                    onCloneToStudio = { viewModel.cloneInspectedToProtocolStudio(parseResult.data) },
                    onSaveToVault = {
                        val data = parseResult.data
                        val saved = SavedConfig(
                            id = "cfg-${System.currentTimeMillis()}",
                            name = data.filename,
                            format = data.format,
                            locked = false,
                            lockFlags = data.lockFlags,
                            expiryDate = data.expiryDate,
                            creatorNote = data.creatorNote,
                            rawPayload = data.payload,
                            rawSni = data.sni,
                            rawProxy = data.remoteProxy,
                            rawProtocol = data.protocol,
                            createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        )
                        viewModel.saveVaultConfig(saved)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InspectorBreakdownCard(
    data: InspectedConfigData,
    isDark: Boolean,
    onCopy: (String, String) -> Unit,
    onLoadIntoTunnel: () -> Unit,
    onCloneToStudio: () -> Unit,
    onSaveToVault: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Format & Connection Mode Header Card
        StudioSectionCard(
            title = "Decoded Config Breakdown",
            accent = OmniEmerald,
            trailing = {
                Text(
                    text = if (data.locked) "AES-GCM UNLOCKED" else "PLAIN / OPEN",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = OmniEmerald,
                    modifier = Modifier
                        .background(OmniEmerald.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        ) {
            Text(data.filename, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InfoPill(data.formatLabel, OmniCyan)
                InfoPill(data.connectionMode, OmniGold)
                InfoPill(data.protocol.shortTag, OmniEmerald)
            }
        }

        // Highlighted SNI & Remote Proxy Cards
        HighlightCopyCard(
            label = "SNI / SERVER NAME (BUG HOST)",
            value = data.sni.ifBlank { "(None)" },
            accent = OmniCyan,
            onCopy = { onCopy("SNI Host", data.sni) }
        )
        HighlightCopyCard(
            label = "REMOTE HTTP PROXY (IP:PORT)",
            value = data.remoteProxy.ifBlank { "Direct / No Proxy" },
            accent = OmniGold,
            onCopy = { onCopy("Remote Proxy", data.remoteProxy) }
        )

        // Syntax-Highlighted Custom HTTP Payload
        StudioSectionCard(
            title = "Custom HTTP Payload / Profile Body",
            accent = OmniAmber,
            trailing = {
                OutlinedButton(onClick = { onCopy("Payload", data.payload) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", fontSize = 10.sp)
                }
            }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OmniAmber.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                color = if (isDark) Color(0xFF070B12) else Color(0xFFF8FAFC)
            ) {
                Box(modifier = Modifier.padding(10.dp)) {
                    PayloadSyntaxText(payload = data.payload, isDark = isDark)
                }
            }
        }

        // Server & Account Details with 1-click Copy buttons
        StudioSectionCard(title = "Server, Transport & Account Details", accent = OmniCyan) {
            DetailCopyRow("Server Host", data.serverHost, onCopy)
            DetailCopyRow("Port", data.serverPort, onCopy)
            DetailCopyRow("Protocol", data.protocol.displayName, onCopy)
            DetailCopyRow("Username / Mode", data.username, onCopy)
            DetailCopyRow("Password / UUID", data.passwordOrUuid, onCopy)
            DetailCopyRow("Transport / Path", data.transportPath, onCopy)
            DetailCopyRow("uTLS Fingerprint", data.utlsFingerprint, onCopy)
            DetailCopyRow("ALPN", data.alpn, onCopy)
            DetailCopyRow("Anti-DPI Fragment", if (data.antiDpiFragment) "Enabled" else "Disabled", onCopy)
            DetailCopyRow("DNS", data.dns, onCopy)
        }

        // Metadata Footer
        StudioSectionCard(title = "Metadata & Security Status", accent = OmniGold) {
            Text("Expiry Date: ${data.expiryDate ?: "No Expiry"}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
            Text("Creator Message: ${data.creatorNote ?: "None"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "Lock Status: ${if (data.locked) "Decrypted via PBKDF2-SHA256 + AES-256-GCM" else "Unlocked / Open Config"}",
                fontSize = 11.sp,
                color = OmniEmerald
            )
        }

        // One-Tap Action Row (4 Actions)
        Button(
            onClick = onLoadIntoTunnel,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inspector_load_active_tunnel_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
        ) {
            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Load into Active Tunnel", fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCloneToStudio,
                modifier = Modifier
                    .weight(1f)
                    .testTag("inspector_clone_studio_btn")
            ) {
                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clone to Studio", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    val combined = "SNI: ${data.sni}\nProxy: ${data.remoteProxy}\nPayload:\n${data.payload}"
                    onCopy("SNI & Payload", combined)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("inspector_copy_sni_payload_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy SNI+Payload", fontSize = 11.sp)
            }
        }
        OutlinedButton(
            onClick = onSaveToVault,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inspector_save_vault_btn")
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save to Config Vault", fontSize = 12.sp)
        }
    }
}

@Composable
private fun HighlightCopyCard(
    label: String,
    value: String,
    accent: Color,
    onCopy: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                Text(
                    text = value,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label", tint = accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun DetailCopyRow(
    label: String,
    value: String,
    onCopy: (String, String) -> Unit
) {
    val display = value.ifBlank { "—" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = display,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = { onCopy(label, display) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label", tint = OmniCyan, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun LockFlagBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(OmniGold.copy(alpha = 0.16f))
            .border(1.dp, OmniGold.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OmniGold)
    }
}

@Composable
private fun InfoPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
