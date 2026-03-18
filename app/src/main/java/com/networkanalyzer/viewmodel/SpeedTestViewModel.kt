package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.data.db.SpeedTestDao
import com.networkanalyzer.data.db.SpeedTestEntity
import com.networkanalyzer.network.SpeedTestEngine
import com.networkanalyzer.network.SpeedTestPhase
import com.networkanalyzer.network.SpeedTestProgress
import com.networkanalyzer.network.SpeedTestResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SpeedTestViewModel @Inject constructor(
    private val engine: SpeedTestEngine,
    private val speedTestDao: SpeedTestDao
) : ViewModel() {

    private val _result       = MutableStateFlow<SpeedTestResult?>(null)
    val result: StateFlow<SpeedTestResult?> = _result.asStateFlow()

    private val _currentSpeed = MutableStateFlow(0.0)
    val currentSpeed: StateFlow<Double> = _currentSpeed.asStateFlow()

    private val _phase        = MutableStateFlow(SpeedTestPhase.PING)
    val phase: StateFlow<SpeedTestPhase> = _phase.asStateFlow()

    private val _progress     = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress.asStateFlow()

    private val _isRunning    = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _speedSamples = MutableStateFlow<List<Float>>(emptyList())
    val speedSamples: StateFlow<List<Float>> = _speedSamples.asStateFlow()

    val history = speedTestDao.getAll()

    // transient captured values across phases
    private var capturedPingMs   = 0.0
    private var capturedJitterMs = 0.0
    private var capturedDownload = 0.0

    private var testJob: Job? = null

    fun startTest() {
        if (_isRunning.value) return
        _isRunning.value = true
        _result.value = null
        _speedSamples.value = emptyList()
        capturedPingMs   = 0.0
        capturedJitterMs = 0.0
        capturedDownload = 0.0

        testJob = viewModelScope.launch {
            engine.runDirectTest().collect { p: SpeedTestProgress ->
                _phase.value    = p.phase
                _progress.value = p.progressPercent
                _currentSpeed.value = p.speedMbps

                when (p.phase) {
                    SpeedTestPhase.PING -> {
                        capturedPingMs   = p.pingMs
                        capturedJitterMs = p.jitterMs
                    }
                    SpeedTestPhase.DOWNLOAD -> {
                        capturedPingMs   = p.pingMs
                        capturedJitterMs = p.jitterMs
                        if (p.speedMbps > 0) {
                            _speedSamples.value = (_speedSamples.value + p.speedMbps.toFloat())
                                .takeLast(60)
                        }
                    }
                    SpeedTestPhase.UPLOAD -> {
                        if (p.progressPercent == 100) {
                            capturedDownload = _speedSamples.value.maxOrNull()?.toDouble() ?: 0.0
                        }
                        if (p.speedMbps > 0) {
                            _speedSamples.value = (_speedSamples.value + p.speedMbps.toFloat())
                                .takeLast(60)
                        }
                    }
                    SpeedTestPhase.COMPLETE -> {
                        val finalDownload = capturedDownload
                        val finalUpload   = p.speedMbps
                        val result = SpeedTestResult(
                            downloadMbps = finalDownload,
                            uploadMbps   = finalUpload,
                            pingMs       = capturedPingMs,
                            jitterMs     = capturedJitterMs
                        )
                        _result.value = result
                        _isRunning.value = false

                        // Persist to Room
                        speedTestDao.insert(
                            SpeedTestEntity(
                                downloadMbps = result.downloadMbps,
                                uploadMbps   = result.uploadMbps,
                                pingMs       = result.pingMs,
                                jitterMs     = result.jitterMs,
                                method       = "cloudflare_direct"
                            )
                        )
                    }
                }
            }
            _isRunning.value = false
        }
    }

    fun stopTest() {
        testJob?.cancel()
        testJob = null
        _isRunning.value = false
        _phase.value     = SpeedTestPhase.PING
        _progress.value  = 0
        _currentSpeed.value = 0.0
    }
}
