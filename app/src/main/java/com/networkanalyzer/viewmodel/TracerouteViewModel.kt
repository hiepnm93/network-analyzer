package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.TracerouteEngine
import com.networkanalyzer.network.TracerouteHop
import com.networkanalyzer.util.GeoLocation
import com.networkanalyzer.util.IpGeolocator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TracerouteViewModel @Inject constructor(
    private val tracerouteEngine: TracerouteEngine,
    private val ipGeolocator: IpGeolocator
) : ViewModel() {

    private val _hops = MutableStateFlow<List<TracerouteHop>>(emptyList())
    val hops: StateFlow<List<TracerouteHop>> = _hops.asStateFlow()

    private val _geoData = MutableStateFlow<Map<String, GeoLocation>>(emptyMap())
    val geoData: StateFlow<Map<String, GeoLocation>> = _geoData.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _maxHops = MutableStateFlow(30)
    val maxHops: StateFlow<Int> = _maxHops.asStateFlow()

    private var traceJob: Job? = null

    fun startTrace(host: String, maxHops: Int, protocol: String) {
        traceJob?.cancel()
        _hops.value = emptyList()
        _geoData.value = emptyMap()
        _maxHops.value = maxHops
        _isRunning.value = true

        traceJob = viewModelScope.launch {
            try {
                tracerouteEngine.trace(host, maxHops, protocol).collect { hop ->
                    _hops.value = _hops.value + hop

                    // Launch geo lookup in parallel for non-timeout hops with a valid IP
                    if (!hop.isTimeout && hop.ip.isNotEmpty()) {
                        launch {
                            val geo = ipGeolocator.locate(hop.ip)
                            if (geo != null) {
                                _geoData.value = _geoData.value + (hop.ip to geo)
                            }
                        }
                    }
                }
            } finally {
                _isRunning.value = false
            }
        }
    }

    fun stopTrace() {
        traceJob?.cancel()
        traceJob = null
        _isRunning.value = false
    }

    override fun onCleared() {
        super.onCleared()
        stopTrace()
    }
}
