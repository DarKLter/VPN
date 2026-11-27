package com.example.ui.modules

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModule
import com.example.model.SavedConfig
import com.example.model.VpnAppState
import com.example.utils.ConfigCrypto
import com.example.utils.ConfigParseResult
import com.example.viewmodel.VpnViewModel

@Composable
fun ConfigVaultInspectorHost(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(state.configVaultInitialTab) } // 0 = Inspect, 1 = Create & Lock, 2 = Vault
    var inspectRawInput by remember { mutableStateOf("") }
    var inspectFilenameHint by remember { mutableStateOf<String?>(null) }
    var inspectParseResult by remember { mutableStateOf<ConfigParseResult?>(null) }

    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    var pendingExportName by remember { mutableStateOf("omnitunnel_config.ehi") }

    // Android zero-permission SAF Save File Picker
    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val content = pendingExportContent
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.notifyMessage("Saved $pendingExportName to device storage")
            }.onFailure {
                viewModel.notifyMessage("Could not write file: ${it.message}")
            }
        }
        pendingExportContent = null
    }

    fun triggerSaveFile(filename: String, content: String) {
        pendingExportName = filename
        pendingExportContent = content
        saveFileLauncher.launch(filename)
    }

    fun triggerShareSheet(filename: String, content: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "OmniTunnel Config: $filename")
            putExtra(Intent.EXTRA_TEXT, content)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share $filename"))
        }.onFailure {
            viewModel.notifyMessage("No share target available")
        }
    }

    fun openConfigInInspector(cfg: SavedConfig) {
        val portable = ConfigCrypto.savedConfigToPortableString(cfg)
        inspectRawInput = portable
        inspectFilenameHint = cfg.name
        inspectParseResult = ConfigCrypto.parseAnyConfigInput(portable, cfg.name)
        selectedTab = 0
    }

    LaunchedEffect(state.configVaultInitialTab) {
        selectedTab = state.configVaultInitialTab
    }

    LaunchedEffect(state.pendingInspectConfigId) {
        val id = state.pendingInspectConfigId
        if (id != null) {
            state.savedConfigs.find { it.id == id }?.let { openConfigInInspector(it) }
            viewModel.consumePendingInspectConfig()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!embedded) Modifier.navigationBarsPadding() else Modifier)
    ) {
        if (!embedded) {
            ModuleHeaderBar(
                title = "Config Vault & AES-GCM Unlocker",
                subtitle = "${state.savedConfigs.size} vault configs • Real PBKDF2-SHA256 + AES-256-GCM",
                onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
            )
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier.testTag("vault_tab_inspect"),
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Inspect", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier.testTag("vault_tab_create"),
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create & Lock", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                modifier = Modifier.testTag("vault_tab_saved"),
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Vault (${state.savedConfigs.size})", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> ConfigInspectTab(
                    state = state,
                    viewModel = viewModel,
                    rawInput = inspectRawInput,
                    filenameHint = inspectFilenameHint,
                    parseResult = inspectParseResult,
                    onRawInputChange = { txt, hint ->
                        inspectRawInput = txt
                        inspectFilenameHint = hint
                    },
                    onParseResultChange = { inspectParseResult = it }
                )
                1 -> ConfigCreateLockTab(
                    state = state,
                    viewModel = viewModel,
                    onExportFile = ::triggerSaveFile,
                    onShareContent = ::triggerShareSheet
                )
                else -> SavedConfigVaultTab(
                    state = state,
                    viewModel = viewModel,
                    onInspectConfig = ::openConfigInInspector,
                    onExportConfig = { cfg ->
                        triggerSaveFile(cfg.name, ConfigCrypto.savedConfigToPortableString(cfg))
                    },
                    onShareConfig = { cfg ->
                        triggerShareSheet(cfg.name, ConfigCrypto.savedConfigToPortableString(cfg))
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
