package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.DnsRecord
import com.networkanalyzer.network.DnsResolver
import com.networkanalyzer.network.WhoisClient
import com.networkanalyzer.network.WhoisInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DnsViewModel @Inject constructor(
    private val dnsResolver: DnsResolver,
    private val whoisClient: WhoisClient
) : ViewModel() {

    private val _dnsResults = MutableStateFlow<Map<String, List<DnsRecord>>>(emptyMap())
    val dnsResults: StateFlow<Map<String, List<DnsRecord>>> = _dnsResults.asStateFlow()

    private val _whoisInfo = MutableStateFlow<WhoisInfo?>(null)
    val whoisInfo: StateFlow<WhoisInfo?> = _whoisInfo.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun lookupDns(domain: String, dnsServer: String = "8.8.8.8") {
        if (domain.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _dnsResults.value = emptyMap()
            try {
                _dnsResults.value = dnsResolver.resolve(domain.trim(), dnsServer)
            } catch (e: Exception) {
                _error.value = "DNS lookup failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun lookupWhois(domain: String) {
        if (domain.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _whoisInfo.value = null
            try {
                _whoisInfo.value = whoisClient.lookup(domain.trim())
            } catch (e: Exception) {
                _error.value = "WHOIS lookup failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
