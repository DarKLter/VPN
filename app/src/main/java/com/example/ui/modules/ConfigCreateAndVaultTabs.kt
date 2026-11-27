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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConfigFormat
import com.example.model.ConfigLockFlags
import com.example.model.SavedConfig
import com.example.model.VpnAppState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniAmber
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.utils.ConfigCrypto
import com.example.viewmodel.VpnViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun datePlusDays(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, days)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

private fun millisToDateString(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(millis))
}

// === TAB 2: CREATE & LOCK CONFIG (PROVIDER MODE) ===

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigCreateLockTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onExportFile: (filename: String, content: String) -> Unit,
    onShareContent: (filename: String, content: String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var filename by remember { mutableStateOf("sg_fast_ws_tls") }
    var selectedFormat by remember { mutableStateOf(ConfigFormat.EHI) }
    var lockPayload by remember { mutableStateOf(true) }
    var lockProxy by remember { mutableStateOf(true) }
    var lockSni by remember { mutableStateOf(true) }
    var lockCredentials by remember { mutableStateOf(true) }

    var enableEncryption by remember { mutableStateOf(true) }
    var passphrase by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    var expiryPreset by remember { mutableStateOf("30 Days") }
    var expiryDate by remember { mutableStateOf<String?>(datePlusDays(30)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var creatorNote by remember { mutableStateOf("Created with OmniTunnel Ultra Provider Mode") }
    var isWorking by remember { mutableStateOf(false) }

    suspend fun buildPackageAndRecord(): Result<Pair<SavedConfig, String>> = withContext(Dispatchers.Default) {
        runCatching {
            val flags = ConfigLockFlags(lockPayload, lockProxy, lockSni, lockCredentials)
            val snapshot = viewModel.buildActiveInspectedSnapshot(
                filename = filename.ifBlank { "omnitunnel_export" },
                format = selectedFormat,
                lockFlags = flags,
                expiryDate = expiryDate,
                creatorNote = creatorNote,
                locked = enableEncryption
            )
            if (enableEncryption) {
                require(passphrase.length >= 3) { "Enter a passphrase (at least 3 characters) to enable AES-256-GCM lock" }
                val enc = ConfigCrypto.encryptConfigPayload(
                    ConfigCrypto.inspectedToPayloadJson(snapshot),
                    passphrase
                )
                val containerJson = ConfigCrypto.buildPortableContainerJson(snapshot, enc, null)
                val saved = SavedConfig(
                    id = "cfg-${System.currentTimeMillis()}",
                    name = snapshot.filename,
                    format = selectedFormat,
                    locked = true,
                    encryptedBlob = enc.ciphertext,
                    salt = enc.salt,
                    iv = enc.iv,
                    demoPasswordHint = null,
                    lockFlags = flags,
                    expiryDate = expiryDate,
                    creatorNote = snapshot.creatorNote,
                    rawPayload = null,
                    rawSni = null,
                    rawProxy = null,
                    rawProtocol = snapshot.protocol,
                    createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                )
                saved to containerJson
            } else {
                val containerJson = if (selectedFormat == ConfigFormat.OVPN) {
                    state.protocolConfigs.openVpn.rawOvpn
                } else {
                    ConfigCrypto.buildPortableContainerJson(snapshot, null, null)
                }
                val saved = SavedConfig(
                    id = "cfg-${System.currentTimeMillis()}",
                    name = snapshot.filename,
                    format = selectedFormat,
                    locked = false,
                    lockFlags = flags,
                    expiryDate = expiryDate,
                    creatorNote = snapshot.creatorNote,
                    rawPayload = snapshot.payload,
                    rawSni = snapshot.sni,
                    rawProxy = snapshot.remoteProxy,
                    rawProtocol = snapshot.protocol,
                    createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                )
                saved to containerJson
            }
        }
    }

    val targetFormats = listOf(
        ConfigFormat.EHI,
        ConfigFormat.HC,
        ConfigFormat.OVPN,
        ConfigFormat.NPV4,
        ConfigFormat.HAT,
        ConfigFormat.JSON
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioSectionCard(title = "Config Identity & Format", accent = OmniCyan) {
            StudioTextField(
                label = "Config Filename (without extension)",
                value = filename,
                onValueChange = { filename = it },
                placeholder = "sg_fast_ws_tls"
            )
            Text("Target Export Format", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                targetFormats.forEach { fmt ->
                    val selected = fmt == selectedFormat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) OmniCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) OmniCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedFormat = fmt }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("export_format_${fmt.ext}")
                    ) {
                        Text(
                            text = ".${fmt.ext}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) OmniCyan else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Text(
                text = "Packaging active ${state.activeProtocol.displayName} • SNI: ${state.sniHost.ifBlank { "None" }}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = OmniEmerald
            )
        }

        // Granular Provider Lock Checkboxes
        StudioSectionCard(title = "Granular Provider Lock Flags", accent = OmniGold) {
            LockCheckboxRow("Lock Custom Payload", lockPayload) { lockPayload = it }
            LockCheckboxRow("Lock Remote HTTP Proxy", lockProxy) { lockProxy = it }
            LockCheckboxRow("Lock SNI / Server Name", lockSni) { lockSni = it }
            LockCheckboxRow("Lock Server / SSH / V2Ray Account Credentials", lockCredentials) { lockCredentials = it }
        }

        // AES-256-GCM Security & Expiry Date Picker
        StudioSectionCard(title = "AES-256-GCM Password Protection & Expiry", accent = OmniAmber) {
            StudioSwitchRow(
                title = "Enable AES-256-GCM Password Protection",
                subtitle = "PBKDF2-SHA256 (100,000 iterations) + random 16B salt & 12B IV",
                checked = enableEncryption,
                onCheckedChange = { enableEncryption = it }
            )
            if (enableEncryption) {
                StudioTextField(
                    label = "Encryption Passphrase",
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    placeholder = "Enter strong unlock passphrase",
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle passphrase"
                            )
                        }
                    },
                    modifier = Modifier.testTag("create_passphrase_input")
                )
            }

            // Confirmed Expiry Picker: Quick Duration Chips + Material 3 Date Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Expiry Date", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = expiryDate ?: "No Expiry",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = OmniCyan
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "7 Days" to 7,
                    "30 Days" to 30,
                    "90 Days" to 90,
                    "1 Year" to 365,
                    "No Expiry" to -1
                ).forEach { (label, days) ->
                    val active = expiryPreset == label
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) OmniAmber.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) OmniAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                expiryPreset = label
                                expiryDate = if (days > 0) datePlusDays(days) else null
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(label, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                    }
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.testTag("open_custom_date_picker_btn")
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom Date", fontSize = 11.sp)
                }
            }

            StudioTextField(
                label = "Custom Creator Note / Welcome Banner",
                value = creatorNote,
                onValueChange = { creatorNote = it },
                singleLine = false,
                minLines = 2
            )
        }

        // Export Actions (Save to Vault, Save File SAF, Share, Copy Base64)
        Button(
            onClick = {
                if (isWorking) return@Button
                isWorking = true
                scope.launch {
                    val res = buildPackageAndRecord()
                    isWorking = false
                    res.onSuccess { (saved, _) ->
                        viewModel.saveVaultConfig(saved)
                    }.onFailure { err ->
                        viewModel.notifyMessage(err.message ?: "Export failed")
                    }
                }
            },
            enabled = !isWorking,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("encrypt_save_vault_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald)
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (enableEncryption) "Encrypt & Save to Vault" else "Save to Config Vault",
                fontWeight = FontWeight.Bold
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (isWorking) return@OutlinedButton
                    isWorking = true
                    scope.launch {
                        val res = buildPackageAndRecord()
                        isWorking = false
                        res.onSuccess { (saved, content) ->
                            onExportFile(saved.name, content)
                        }.onFailure { err ->
                            viewModel.notifyMessage(err.message ?: "Export failed")
                        }
                    }
                },
                enabled = !isWorking,
                modifier = Modifier
                    .weight(1f)
                    .testTag("download_config_file_btn")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save .${selectedFormat.ext}", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = {
                    if (isWorking) return@OutlinedButton
                    isWorking = true
                    scope.launch {
                        val res = buildPackageAndRecord()
                        isWorking = false
                        res.onSuccess { (saved, content) ->
                            onShareContent(saved.name, content)
                        }.onFailure { err ->
                            viewModel.notifyMessage(err.message ?: "Share failed")
                        }
                    }
                },
                enabled = !isWorking,
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_config_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Share", fontSize = 11.sp)
            }
        }

        OutlinedButton(
            onClick = {
                if (isWorking) return@OutlinedButton
                isWorking = true
                scope.launch {
                    val res = buildPackageAndRecord()
                    isWorking = false
                    res.onSuccess { (_, content) ->
                        val b64 = ConfigCrypto.encodePortableBase64(content)
                        clipboard.setText(AnnotatedString(b64))
                        viewModel.notifyMessage("Copied portable OMNI1:// Base64 config")
                    }.onFailure { err ->
                        viewModel.notifyMessage(err.message ?: "Copy failed")
                    }
                }
            },
            enabled = !isWorking,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("copy_portable_b64_btn")
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Copy Portable Base64 String", fontSize = 12.sp)
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            expiryDate = millisToDateString(millis)
                            expiryPreset = "Custom"
                        }
                        showDatePicker = false
                    }
                ) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

// === TAB 3: SAVED CONFIG VAULT (6 PRE-SEEDED + USER SAVED CONFIGS) ===

@Composable
fun SavedConfigVaultTab(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onInspectConfig: (SavedConfig) -> Unit,
    onExportConfig: (SavedConfig) -> Unit,
    onShareConfig: (SavedConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "${state.savedConfigs.size} CONFIGS IN VAULT (${state.savedConfigs.count { it.locked }} AES-256-GCM LOCKED)",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = OmniCyan
        )

        state.savedConfigs.forEach { cfg ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (cfg.locked) OmniGold.copy(alpha = 0.5f) else OmniCyan.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (cfg.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = if (cfg.locked) OmniGold else OmniEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(cfg.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "${cfg.rawProtocol.shortTag} • .${cfg.format.ext} • Exp: ${cfg.expiryDate ?: "Never"}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!cfg.demoPasswordHint.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(OmniAmber.copy(alpha = 0.20f))
                                    .border(1.dp, OmniAmber.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Demo Pass: ${cfg.demoPasswordHint}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OmniAmber
                                )
                            }
                        }
                    }

                    if (!cfg.creatorNote.isNullOrBlank()) {
                        Text(cfg.creatorNote, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // 1-Tap Action Row: Inspect/Unlock | Apply & Connect | Export/Share | Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onInspectConfig(cfg) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vault_inspect_${cfg.id}")
                        ) {
                            Icon(
                                imageVector = if (cfg.locked) Icons.Default.LockOpen else Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (cfg.locked) "Unlock" else "Inspect", fontSize = 11.sp)
                        }

                        Button(
                            onClick = {
                                // Confirmed user preference: Locked configs jump to Inspect & Unlock passphrase prompt
                                if (cfg.locked) {
                                    onInspectConfig(cfg)
                                    viewModel.notifyMessage("Enter passphrase to unlock ${cfg.name}")
                                } else {
                                    val portable = ConfigCrypto.savedConfigToPortableString(cfg)
                                    val parsed = ConfigCrypto.parseAnyConfigInput(portable, cfg.name)
                                    if (parsed is com.example.utils.ConfigParseResult.Unlocked) {
                                        viewModel.loadInspectedConfigToTunnel(parsed.data, connectNow = true)
                                    } else {
                                        viewModel.loadSavedConfig(cfg)
                                        viewModel.connectTunnel()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vault_apply_${cfg.id}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (cfg.locked) OmniGold else OmniEmerald,
                                contentColor = if (cfg.locked) Color(0xFF0A0A0F) else Color.White
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(if (cfg.locked) "Unlock & Go" else "Apply", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        IconButton(
                            onClick = { onExportConfig(cfg) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Save file", tint = OmniCyan, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onShareConfig(cfg) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share config", tint = OmniGold, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { viewModel.deleteSavedConfig(cfg.id) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete config", tint = OmniCrimson, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, fontSize = 12.sp)
    }
}
