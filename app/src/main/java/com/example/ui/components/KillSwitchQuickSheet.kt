package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.VpnAppState
import com.example.service.KillSwitchBus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OmniCrimson
import com.example.ui.theme.OmniCyan
import com.example.ui.theme.OmniEmerald
import com.example.ui.theme.OmniGold
import com.example.viewmodel.VpnViewModel

@Composable
fun KillSwitchHeaderPill(
    state: VpnAppState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLocked = state.killSwitchState.isTrafficBlocked
    val isArmed = state.settings.killSwitch

    val pulse = rememberInfiniteTransition(label = "ks_pill_pulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = if (isLocked) 0.52f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "ks_pill_alpha"
    )

    val accent = when {
        isLocked -> OmniCrimson
        isArmed -> OmniEmerald
        else -> Color(0xFF94A3B8)
    }
    val bgColor = when {
        isLocked -> OmniCrimson.copy(alpha = 0.24f)
        isArmed -> OmniEmerald.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val label = when {
        isLocked -> "KS LOCKED"
        isArmed -> "KS ARMED"
        else -> "KS OFF"
    }
    val icon = when {
        isLocked -> Icons.Default.Lock
        isArmed -> Icons.Default.VerifiedUser
        else -> Icons.Default.Shield
    }

    Row(
        modifier = modifier
            .alpha(if (isLocked) pulseAlpha else 1f)
            .clip(RoundedCornerShape(99.dp))
            .background(bgColor)
            .border(1.dp, accent.copy(alpha = if (isLocked || isArmed) 0.85f else 0.35f), RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("header_killswitch_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(R.string.cd_killswitch_status_pill),
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KillSwitchQuickSheet(
    state: VpnAppState,
    viewModel: VpnViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ks = state.killSwitchState
    val isArmed = state.settings.killSwitch
    val isLocked = ks.isTrafficBlocked

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val granted = res.resultCode == Activity.RESULT_OK
        viewModel.setKillSwitchEnabled(enabled = granted, consentGranted = granted)
    }

    val accent = when {
        isLocked -> OmniCrimson
        isArmed -> OmniEmerald
        else -> Color(0xFF94A3B8)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (state.settings.nightMode) Color(0xFF0B1220) else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("killswitch_quick_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sheet Title + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.Shield,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Network-Level Kill Switch",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Android VpnService Blackhole TUN (0.0.0.0/0 & ::/0)",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when {
                            isLocked -> "TRAFFIC LOCKED"
                            isArmed -> "ARMED"
                            else -> "OFF"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            // Primary Toggle Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.08f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Block All Traffic on Tunnel Drop",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (ks.vpnPermissionGranted) {
                                "Android VPN consent granted — ready to lock traffic immediately"
                            } else {
                                "Will request Android VPN consent when armed"
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = isArmed,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                val prepIntent = KillSwitchBus.prepareVpnIntent(context)
                                if (prepIntent != null) {
                                    vpnConsentLauncher.launch(prepIntent)
                                } else {
                                    viewModel.setKillSwitchEnabled(enabled = true, consentGranted = true)
                                }
                            } else {
                                viewModel.setKillSwitchEnabled(enabled = false, consentGranted = ks.vpnPermissionGranted)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = if (isLocked) OmniCrimson else OmniEmerald
                        ),
                        modifier = Modifier.testTag("sheet_killswitch_switch")
                    )
                }
            }

            // Live Blackhole Lock Telemetry + Recovery Controls
            if (isLocked) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OmniCrimson.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    color = OmniCrimson.copy(alpha = 0.14f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ALL UNENCRYPTED TRAFFIC BLOCKED",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = OmniCrimson
                        )
                        Text(
                            text = "Dropped ${ks.blockedPacketsCount} packets (${ks.blockedBytesCount / 1024} KB) • ${ks.lockReason}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.retryFromKillSwitchLock()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OmniEmerald),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sheet_ks_retry_btn")
                            ) {
                                Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF041410))
                                Spacer(Modifier.width(5.dp))
                                Text("Reconnect", color = Color(0xFF041410), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.unlockKillSwitchAndDisconnect()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sheet_ks_unlock_btn")
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = OmniCrimson)
                                Spacer(Modifier.width(5.dp))
                                Text("Unlock & Stop", color = OmniCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Secondary Quick Shortcuts: System Always-On VPN + Settings > Tunnel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.openSystemVpnSettings() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_ks_system_vpn_btn")
                ) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(15.dp), tint = OmniCyan)
                    Spacer(Modifier.width(5.dp))
                    Text("System VPN", fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        viewModel.openSettingsTab(2)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_ks_tunnel_settings_btn")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(15.dp), tint = OmniGold)
                    Spacer(Modifier.width(5.dp))
                    Text("Tunnel Settings", fontSize = 11.sp, maxLines = 1)
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}
