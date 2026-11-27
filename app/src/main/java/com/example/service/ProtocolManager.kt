package com.example.service

import com.example.model.ProtocolOptimizerChoice
import com.example.model.TunnelProtocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ProtocolTuningProfile(
    val choice: ProtocolOptimizerChoice,
    val protocol: TunnelProtocol,
    val optimalMtu: Int,
    val optimalPort: Int,
    val optimalKeepAliveSec: Int,
    val transportProtocol: String,
    val handshakeDescriptor: String
)

data class ProtocolManagerState(
    val selectedChoice: ProtocolOptimizerChoice = ProtocolOptimizerChoice.WIREGUARD,
    val activeProtocol: TunnelProtocol = TunnelProtocol.SSH,
    val effectiveMtu: Int = ProtocolOptimizerChoice.WIREGUARD.recommendedMtu,
    val effectivePort: Int = ProtocolOptimizerChoice.WIREGUARD.recommendedPort,
    val effectiveKeepAliveSec: Int = ProtocolOptimizerChoice.WIREGUARD.recommendedKeepAliveSec,
    val isMtuOverridden: Boolean = false,
    val isPortOverridden: Boolean = false,
    val isRehandshaking: Boolean = false,
    val lastTuningSummary: String = "WireGuard optimal defaults (MTU 1420 • UDP 51820 • KA 25s)"
) {
    val hasManualOverride: Boolean
        get() = isMtuOverridden || isPortOverridden
}

data class ProtocolSwitchDirective(
    val choice: ProtocolOptimizerChoice,
    val profile: ProtocolTuningProfile,
    val previousProtocol: TunnelProtocol,
    val requiresLiveRehandshake: Boolean,
    val appliedMtu: Int,
    val appliedPort: Int,
    val appliedKeepAliveSec: Int
)

/**
 * Dedicated controller for switching between WireGuard, OpenVPN, and IKEv2
 * in restricted networks. Auto-tunes MTU, port, and keepalive defaults on switch,
 * tracks manual MTU/port overrides so users can fine-tune or snap back to optimal,
 * and signals non-destructive live re-handshakes when a tunnel is already connected.
 */
class ProtocolManager {

    private val _state = MutableStateFlow(ProtocolManagerState())
    val state: StateFlow<ProtocolManagerState> = _state.asStateFlow()

    fun profileFor(choice: ProtocolOptimizerChoice): ProtocolTuningProfile {
        return when (choice) {
            ProtocolOptimizerChoice.WIREGUARD -> ProtocolTuningProfile(
                choice = choice,
                protocol = TunnelProtocol.WIREGUARD,
                optimalMtu = 1420,
                optimalPort = 51820,
                optimalKeepAliveSec = 25,
                transportProtocol = "UDP",
                handshakeDescriptor = "WireGuard Noise_IKpsk2 (UDP :51820, MTU 1420)"
            )
            ProtocolOptimizerChoice.OPENVPN -> ProtocolTuningProfile(
                choice = choice,
                protocol = TunnelProtocol.OPENVPN,
                optimalMtu = 1380,
                optimalPort = 443,
                optimalKeepAliveSec = 30,
                transportProtocol = "TCP",
                handshakeDescriptor = "OpenVPN TLS-Crypt v2 (TCP :443, MTU 1380)"
            )
            ProtocolOptimizerChoice.IKEV2 -> ProtocolTuningProfile(
                choice = choice,
                protocol = TunnelProtocol.IKEV2,
                optimalMtu = 1360,
                optimalPort = 500,
                optimalKeepAliveSec = 45,
                transportProtocol = "UDP/IPsec",
                handshakeDescriptor = "IKEv2 / IPsec MOBIKE (UDP :500/:4500, MTU 1360)"
            )
        }
    }

    /**
     * Hydrates ProtocolManager from persisted settings and active server state on startup,
     * backup import, or factory reset.
     */
    fun syncFromPersisted(
        choice: ProtocolOptimizerChoice,
        activeProtocol: TunnelProtocol,
        currentMtu: Int,
        currentPort: Int,
        currentKeepAliveSec: Int
    ) {
        val profile = profileFor(choice)
        val clampedMtu = currentMtu.coerceIn(MIN_MTU, MAX_MTU)
        val clampedPort = currentPort.coerceIn(1, 65535)
        val clampedKa = currentKeepAliveSec.coerceIn(15, 60)
        val isManagedProtocol = activeProtocol == profile.protocol

        _state.value = ProtocolManagerState(
            selectedChoice = choice,
            activeProtocol = activeProtocol,
            effectiveMtu = clampedMtu,
            effectivePort = clampedPort,
            effectiveKeepAliveSec = clampedKa,
            isMtuOverridden = isManagedProtocol && clampedMtu != profile.optimalMtu,
            isPortOverridden = isManagedProtocol && clampedPort != profile.optimalPort,
            isRehandshaking = false,
            lastTuningSummary = buildSummary(profile, clampedMtu, clampedPort, clampedKa)
        )
    }

    /**
     * Switches immediately to WireGuard, OpenVPN, or IKEv2 and auto-tunes MTU, port,
     * and keepalive to the protocol's optimal restricted-network profile.
     * If [isConnected] is true, marks live re-handshake active so the caller can
     * re-bind tun0 seamlessly without disconnecting the VPN.
     */
    fun switchProtocol(
        choice: ProtocolOptimizerChoice,
        currentProtocol: TunnelProtocol,
        isConnected: Boolean
    ): ProtocolSwitchDirective {
        val profile = profileFor(choice)
        _state.value = ProtocolManagerState(
            selectedChoice = choice,
            activeProtocol = profile.protocol,
            effectiveMtu = profile.optimalMtu,
            effectivePort = profile.optimalPort,
            effectiveKeepAliveSec = profile.optimalKeepAliveSec,
            isMtuOverridden = false,
            isPortOverridden = false,
            isRehandshaking = isConnected,
            lastTuningSummary = buildSummary(
                profile = profile,
                mtu = profile.optimalMtu,
                port = profile.optimalPort,
                keepAlive = profile.optimalKeepAliveSec
            )
        )
        return ProtocolSwitchDirective(
            choice = choice,
            profile = profile,
            previousProtocol = currentProtocol,
            requiresLiveRehandshake = isConnected,
            appliedMtu = profile.optimalMtu,
            appliedPort = profile.optimalPort,
            appliedKeepAliveSec = profile.optimalKeepAliveSec
        )
    }

    /**
     * Snaps any manual MTU or port override back to the optimal auto-tuned defaults
     * for the currently selected optimizer protocol.
     */
    fun reTuneToOptimal(isConnected: Boolean): ProtocolSwitchDirective {
        val current = _state.value
        return switchProtocol(
            choice = current.selectedChoice,
            currentProtocol = current.activeProtocol,
            isConnected = isConnected
        )
    }

    /**
     * Records a manual MTU edit from the Settings slider while keeping the active
     * protocol selected and flagging custom override state when it differs from optimal.
     */
    fun onManualMtuChanged(mtu: Int): Int {
        val clamped = mtu.coerceIn(MIN_MTU, MAX_MTU)
        _state.update { current ->
            val profile = profileFor(current.selectedChoice)
            current.copy(
                effectiveMtu = clamped,
                isMtuOverridden = clamped != profile.optimalMtu,
                lastTuningSummary = buildSummary(
                    profile = profile,
                    mtu = clamped,
                    port = current.effectivePort,
                    keepAlive = current.effectiveKeepAliveSec
                )
            )
        }
        return clamped
    }

    /**
     * Records a manual port override (e.g. from custom server edits) and flags override state.
     */
    fun onManualPortChanged(port: Int): Int {
        val clamped = port.coerceIn(1, 65535)
        _state.update { current ->
            val profile = profileFor(current.selectedChoice)
            current.copy(
                effectivePort = clamped,
                isPortOverridden = clamped != profile.optimalPort,
                lastTuningSummary = buildSummary(
                    profile = profile,
                    mtu = current.effectiveMtu,
                    port = clamped,
                    keepAlive = current.effectiveKeepAliveSec
                )
            )
        }
        return clamped
    }

    /**
     * Keeps ProtocolManager aligned when the user switches protocols outside the
     * Optimizer dropdown (e.g., via Dashboard Tunnel Matrix or Quick Tweak presets).
     */
    fun onExternalProtocolSelected(
        protocol: TunnelProtocol,
        currentMtu: Int,
        currentPort: Int,
        currentKeepAliveSec: Int
    ) {
        val matchingChoice = ProtocolOptimizerChoice.entries.find { it.protocol == protocol }
        _state.update { current ->
            val resolvedChoice = matchingChoice ?: current.selectedChoice
            val profile = profileFor(resolvedChoice)
            val clampedMtu = currentMtu.coerceIn(MIN_MTU, MAX_MTU)
            val clampedPort = currentPort.coerceIn(1, 65535)
            val clampedKa = currentKeepAliveSec.coerceIn(15, 60)
            current.copy(
                selectedChoice = resolvedChoice,
                activeProtocol = protocol,
                effectiveMtu = clampedMtu,
                effectivePort = clampedPort,
                effectiveKeepAliveSec = clampedKa,
                isMtuOverridden = matchingChoice != null && clampedMtu != profile.optimalMtu,
                isPortOverridden = matchingChoice != null && clampedPort != profile.optimalPort,
                isRehandshaking = false,
                lastTuningSummary = buildSummary(profile, clampedMtu, clampedPort, clampedKa)
            )
        }
    }

    fun markRehandshakeComplete() {
        _state.update { it.copy(isRehandshaking = false) }
    }

    fun cancelRehandshake() {
        _state.update { it.copy(isRehandshaking = false) }
    }

    private fun buildSummary(
        profile: ProtocolTuningProfile,
        mtu: Int,
        port: Int,
        keepAlive: Int
    ): String {
        val overrideTag = if (mtu != profile.optimalMtu || port != profile.optimalPort) " [Custom]" else ""
        return "${profile.choice.displayName}$overrideTag • MTU $mtu • ${profile.transportProtocol} :$port • KA ${keepAlive}s"
    }

    companion object {
        const val MIN_MTU = 1280
        const val MAX_MTU = 1500
    }
}
