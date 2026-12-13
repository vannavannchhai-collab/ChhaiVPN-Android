package com.vannchhai.chhaivpn.service

import com.vannchhai.chhaivpn.model.ConnectionState
import com.vannchhai.chhaivpn.model.TrafficStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object VpnStateManager {
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _trafficStats = MutableStateFlow(TrafficStats())
    val trafficStats: StateFlow<TrafficStats> = _trafficStats.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun setState(state: ConnectionState) {
        _connectionState.value = state
    }

    fun updateStats(stats: TrafficStats) {
        _trafficStats.value = stats
    }

    fun setError(msg: String?) {
        _lastError.value = msg
    }

    fun resetStats() {
        _trafficStats.value = TrafficStats()
    }
}
