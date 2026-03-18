package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.LanScanner
import com.networkanalyzer.network.NetworkDevice
import com.networkanalyzer.network.NetworkInfo
import com.networkanalyzer.network.ScanEvent
import com.networkanalyzer.util.OuiDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val lanScanner: LanScanner,
    private val ouiDatabase: OuiDatabase
) : ViewModel() {

    private val _networks = MutableStateFlow<List<NetworkInfo>>(emptyList())
    val networks: StateFlow<List<NetworkInfo>> = _networks.asStateFlow()

    private val _devices = MutableStateFlow<List<NetworkDevice>>(emptyList())
    val devices: StateFlow<List<NetworkDevice>> = _devices.asStateFlow()

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusText = MutableStateFlow("Ready")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private var scanJob: Job? = null

    init {
        loadNetworkInterfaces()
    }

    fun loadNetworkInterfaces() {
        viewModelScope.launch {
            try {
                val nets = lanScanner.getNetworkInterfaces()
                _networks.value = nets
                if (nets.isEmpty()) {
                    _statusText.value = "No active network found"
                } else {
                    _statusText.value = "Ready — ${nets.first().subnet}"
                }
            } catch (e: Exception) {
                _statusText.value = "Error reading network: ${e.message}"
            }
        }
    }

    fun startScan(networkInfo: NetworkInfo) {
        scanJob?.cancel()
        _devices.value = emptyList()
        _progress.value = 0
        _isScanning.value = true
        _statusText.value = "Scanning ${networkInfo.subnet}..."

        scanJob = viewModelScope.launch {
            try {
                lanScanner.scan(networkInfo).collect { event ->
                    when (event) {
                        is ScanEvent.Progress -> {
                            _progress.value = event.percent
                            _statusText.value = "Scanning ${event.currentIp}"
                        }
                        is ScanEvent.DeviceFound -> {
                            _progress.value = event.percent
                            // Enrich with OUI vendor lookup
                            val enriched = if (event.device.mac.isNotEmpty()) {
                                val vendor = ouiDatabase.lookup(event.device.mac) ?: ""
                                event.device.copy(vendor = vendor)
                            } else {
                                event.device
                            }
                            _devices.value = _devices.value + enriched
                            _statusText.value = "Found ${_devices.value.size} device(s)..."
                        }
                    }
                }
                _statusText.value = "Scan complete — ${_devices.value.size} device(s) found"
            } catch (e: Exception) {
                _statusText.value = "Scan stopped"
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
        _statusText.value = "Scan stopped — ${_devices.value.size} device(s) found"
    }

    override fun onCleared() {
        super.onCleared()
        stopScan()
    }
}
