package com.networkanalyzer.network

import android.content.Context
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val signalDbm: Int,
    val channel: Int,
    val frequency: Int,
    val band: String,
    val security: String,
    val isConnected: Boolean = false,
    val linkSpeedMbps: Int = 0
)

@Singleton
class WifiAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val wifiManager: WifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun getConnectedNetwork(): WifiNetwork? {
        @Suppress("DEPRECATION")
        val info = wifiManager.connectionInfo ?: return null
        val rawSsid = info.ssid ?: return null
        // WifiManager returns SSID wrapped in quotes for named networks
        val ssid = if (rawSsid.startsWith("\"") && rawSsid.endsWith("\"")) {
            rawSsid.substring(1, rawSsid.length - 1)
        } else {
            rawSsid
        }
        if (ssid.isEmpty() || ssid == "<unknown ssid>") return null

        val freq = info.frequency
        val channel = frequencyToChannel(freq)
        val band = if (freq < 3000) "2.4 GHz" else "5 GHz"

        return WifiNetwork(
            ssid = ssid,
            bssid = info.bssid ?: "",
            signalDbm = info.rssi,
            channel = channel,
            frequency = freq,
            band = band,
            security = "—",
            isConnected = true,
            linkSpeedMbps = info.linkSpeed
        )
    }

    fun getSurroundingNetworks(): List<WifiNetwork> {
        @Suppress("DEPRECATION")
        val results = wifiManager.scanResults ?: return emptyList()
        return results
            .map { scan ->
                val freq = scan.frequency
                WifiNetwork(
                    ssid = scan.SSID ?: "",
                    bssid = scan.BSSID ?: "",
                    signalDbm = scan.level,
                    channel = frequencyToChannel(freq),
                    frequency = freq,
                    band = if (freq < 3000) "2.4 GHz" else "5 GHz",
                    security = getSecurityType(scan)
                )
            }
            .sortedByDescending { it.signalDbm }
    }

    @Suppress("DEPRECATION")
    fun triggerScan() {
        wifiManager.startScan()
    }

    private fun frequencyToChannel(freq: Int): Int {
        return when {
            freq in 2412..2484 -> (freq - 2412) / 5 + 1
            freq == 2484 -> 14
            freq in 5170..5825 -> (freq - 5170) / 5 + 34
            else -> 0
        }
    }

    private fun getSecurityType(scan: ScanResult): String {
        val caps = scan.capabilities ?: return "Open"
        return when {
            caps.contains("WPA3") -> "WPA3"
            caps.contains("WPA2") -> "WPA2"
            caps.contains("WPA")  -> "WPA"
            caps.contains("WEP")  -> "WEP"
            else                  -> "Open"
        }
    }
}
