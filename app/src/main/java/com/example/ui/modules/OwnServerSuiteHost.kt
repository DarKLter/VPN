package com.example.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModule
import com.example.model.VpnAppState
import com.example.viewmodel.VpnViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnServerSuiteHost(
    state: VpnAppState,
    viewModel: VpnViewModel,
    embedded: Boolean = false
) {
    val tabs = listOf("Remote JSON", "SoftEther RPC", "Xray Sub", "VPS Script")
    var selectedTab by rememberSaveable { mutableIntStateOf(state.ownServerInitialTab) }

    LaunchedEffect(state.ownServerInitialTab) {
        selectedTab = state.ownServerInitialTab.coerceIn(0, tabs.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!embedded) Modifier.navigationBarsPadding() else Modifier)
    ) {
        if (!embedded) {
            ModuleHeaderBar(
                title = "Own Server, SoftEther & VPS",
                subtitle = "Remote JSON Panel, SoftEther JSON-RPC 2.0, Xray Sub & VPS Script",
                onBack = { viewModel.navigateModule(ActiveModule.DASHBOARD) }
            )
        }

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("own_server_tab_$idx"),
                    text = {
                        Text(
                            title,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> RemoteJsonSyncTab(state = state, viewModel = viewModel)
                1 -> SoftEtherRpcTab(state = state, viewModel = viewModel)
                2 -> XraySubscriptionTab(state = state, viewModel = viewModel)
                else -> VpsScriptGeneratorTab(state = state, viewModel = viewModel)
            }
        }
    }
}
