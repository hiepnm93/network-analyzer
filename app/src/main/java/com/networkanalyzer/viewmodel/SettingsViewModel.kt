package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.data.db.SpeedTestDao
import com.networkanalyzer.data.preferences.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val speedTestDao: SpeedTestDao
) : ViewModel() {

    val dnsServer: StateFlow<String> = appPreferences.dnsServer
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "8.8.8.8")

    val scanType: StateFlow<String> = appPreferences.scanType
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "common")

    val speedMethod: StateFlow<String> = appPreferences.speedMethod
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "direct")

    val language: StateFlow<String> = appPreferences.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    fun setDnsServer(value: String) {
        viewModelScope.launch { appPreferences.setDnsServer(value) }
    }

    fun setScanType(value: String) {
        viewModelScope.launch { appPreferences.setScanType(value) }
    }

    fun setSpeedMethod(value: String) {
        viewModelScope.launch { appPreferences.setSpeedMethod(value) }
    }

    fun setLanguage(value: String) {
        viewModelScope.launch { appPreferences.setLanguage(value) }
    }

    fun clearHistory() {
        viewModelScope.launch { speedTestDao.deleteAll() }
    }
}
