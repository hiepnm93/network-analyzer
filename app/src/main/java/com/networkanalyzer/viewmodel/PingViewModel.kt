package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.PingEngine
import com.networkanalyzer.network.PingResult
import com.networkanalyzer.network.PingStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PingViewModel @Inject constructor(
    private val pingEngine: PingEngine
) : ViewModel() {

    private val _results = MutableStateFlow<List<PingResult>>(emptyList())
    val results: StateFlow<List<PingResult>> = _results.asStateFlow()

    private val _stats = MutableStateFlow(
        PingStats(sent = 0, received = 0, lost = 0, minMs = 0.0, avgMs = 0.0, maxMs = 0.0, jitterMs = 0.0)
    )
    val stats: StateFlow<PingStats> = _stats.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private var pingJob: Job? = null

    fun startPing(host: String, count: Int, packetSize: Int) {
        pingJob?.cancel()
        _results.value = emptyList()
        _stats.value = PingStats(0, 0, 0, 0.0, 0.0, 0.0, 0.0)
        _isRunning.value = true

        pingJob = viewModelScope.launch {
            try {
                pingEngine.ping(host, count, packetSize).collect { result ->
                    val updated = _results.value + result
                    _results.value = updated
                    _stats.value = pingEngine.calculateStats(updated)
                }
            } finally {
                _isRunning.value = false
            }
        }
    }

    fun stopPing() {
        pingJob?.cancel()
        pingJob = null
        _isRunning.value = false
    }

    override fun onCleared() {
        super.onCleared()
        stopPing()
    }
}
