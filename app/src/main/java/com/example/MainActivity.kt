package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.VpnPreferencesRepository
import com.example.ui.components.OmniTunnelAppShell
import com.example.ui.theme.OmniTunnelTheme
import com.example.viewmodel.VpnViewModel
import com.example.viewmodel.VpnViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = VpnPreferencesRepository(applicationContext)
        val factory = VpnViewModelFactory(applicationContext, repository)

        setContent {
            val viewModel: VpnViewModel = viewModel(factory = factory)
            val state by viewModel.state.collectAsStateWithLifecycle()

            OmniTunnelTheme(
                darkTheme = state.settings.nightMode,
                activeSkin = state.activeSkin
            ) {
                OmniTunnelAppShell(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }
}
