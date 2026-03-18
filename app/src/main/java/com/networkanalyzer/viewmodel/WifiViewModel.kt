package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.WifiAnalyzer
import com.networkanalyzer.network.WifiNetwork
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WifiViewModel @Inject constructor(
    private val wifiAnalyzer: WifiAnalyzer
) : ViewModel() {

    private val _connectedNetwork = MutableStateFlow<WifiNetwork?>(null)
    val connectedNetwork: StateFlow<WifiNetwork?> = _connectedNetwork.asStateFlow()

    private val _surroundingNetworks = MutableStateFlow<List<WifiNetwork>>(emptyList())
    val surroundingNetworks: StateFlow<List<WifiNetwork>> = _surroundingNetworks.asStateFlow()

    // Signal history in dBm values (negative integers, e.g. -60)
    private val _signalHistory = MutableStateFlow<List<Int>>(emptyList())
    val signalHistory: StateFlow<List<Int>> = _signalHistory.asStateFlow()

    private val _selectedView = MutableStateFlow("graph")
    val selectedView: StateFlow<String> = _selectedView.asStateFlow()

    private var pollingJob: Job? = null
    private var scanCounter = 0

    init {
        startPolling()
    }

    private fun startPolling() {
        pollingJob = viewModelScope.launch {
            while (true) {
                val connected = wifiAnalyzer.getConnectedNetwork()
                _connectedNetwork.value = connected
                _surroundingNetworks.value = wifiAnalyzer.getSurroundingNetworks()

                // Append current signal to history, keep last 60 samples
                if (connected != null) {
                    _signalHistory.value = (_signalHistory.value + connected.signalDbm).takeLast(60)
                }

                // Trigger scan every 30 seconds (30 poll cycles at 1s each)
                scanCounter++
                if (scanCounter >= 30) {
                    scanCounter = 0
                    wifiAnalyzer.triggerScan()
                }

                delay(1_000L)
            }
        }
    }

    fun setView(view: String) {
        _selectedView.value = view
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
        pollingJob = null
    }
}
