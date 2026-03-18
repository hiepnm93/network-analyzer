package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.PortResult
import com.networkanalyzer.network.PortScanner
import com.networkanalyzer.network.PortState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PortScanViewModel @Inject constructor(
    private val portScanner: PortScanner
) : ViewModel() {

    private val _results = MutableStateFlow<List<PortResult>>(emptyList())
    val results: StateFlow<List<PortResult>> = _results.asStateFlow()

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusText = MutableStateFlow("Ready")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private var scanJob: Job? = null

    val openPorts: List<PortResult>
        get() = _results.value.filter { it.state == PortState.OPEN }

    val closedFilteredPorts: List<PortResult>
        get() = _results.value.filter { it.state == PortState.CLOSED || it.state == PortState.FILTERED }

    fun startScan(
        host: String,
        scanType: String,
        timeoutMs: Int = 500,
        concurrency: Int = 50,
        customStart: Int = 1,
        customEnd: Int = 1024
    ) {
        scanJob?.cancel()
        _results.value = emptyList()
        _progress.value = 0
        _isScanning.value = true

        val ports = portScanner.getPortRange(scanType, customStart, customEnd)
        _statusText.value = "Scanning ${ports.size} ports on $host…"

        scanJob = viewModelScope.launch {
            try {
                portScanner.scan(host, ports, timeoutMs, concurrency).collect { (progressPct, result) ->
                    _results.value = _results.value + result
                    _progress.value = progressPct
                    val openCount = _results.value.count { it.state == PortState.OPEN }
                    _statusText.value = "Scanning… $progressPct% — $openCount open"
                }
                val openCount = _results.value.count { it.state == PortState.OPEN }
                _statusText.value = "Done — $openCount open port${if (openCount != 1) "s" else ""} found"
            } finally {
                _isScanning.value = false
                _progress.value = 100
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _isScanning.value = false
        _statusText.value = "Stopped"
    }

    override fun onCleared() {
        super.onCleared()
        stopScan()
    }
}
