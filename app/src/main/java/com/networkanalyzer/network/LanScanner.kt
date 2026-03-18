package com.networkanalyzer.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import java.net.InetAddress
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

data class NetworkDevice(
    val ip: String,
    val hostname: String = "",
    val mac: String = "",
    val vendor: String = "",
    val isGateway: Boolean = false,
    val isPingable: Boolean = true,
    val hasHttp: Boolean = false,
    val hasUpnp: Boolean = false,
    val hasBonjour: Boolean = false,
    val hasIpv6: Boolean = false,
    val isScanning: Boolean = false
)

data class NetworkInfo(
    val interfaceName: String,
    val ssid: String,
    val subnet: String,
    val gatewayIp: String
)

sealed class ScanEvent {
    data class Progress(val percent: Int, val currentIp: String) : ScanEvent()
    data class DeviceFound(val percent: Int, val device: NetworkDevice) : ScanEvent()
}

@Singleton
class LanScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun getNetworkInterfaces(): List<NetworkInfo> {
        val results = mutableListOf<NetworkInfo>()

        try {
            val connectivityManager =
                context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val wifiManager =
                context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

            val activeNetwork = connectivityManager.activeNetwork ?: return results
            val linkProperties = connectivityManager.getLinkProperties(activeNetwork) ?: return results

            val interfaceName = linkProperties.interfaceName ?: "unknown"

            // Get SSID from WifiManager
            @Suppress("DEPRECATION")
            val wifiInfo = wifiManager.connectionInfo
            val rawSsid = wifiInfo?.ssid ?: ""
            val ssid = if (rawSsid.startsWith("\"") && rawSsid.endsWith("\"")) {
                rawSsid.substring(1, rawSsid.length - 1)
            } else {
                rawSsid
            }

            // Find IPv4 link address for subnet
            var subnetStr = ""
            for (linkAddress in linkProperties.linkAddresses) {
                val addr = linkAddress.address
                if (!addr.isLoopbackAddress && addr is java.net.Inet4Address) {
                    val prefixLen = linkAddress.prefixLength
                    val ipBytes = addr.address
                    // Compute network address
                    val mask = if (prefixLen == 0) 0 else (-1 shl (32 - prefixLen))
                    val ipInt = ((ipBytes[0].toInt() and 0xFF) shl 24) or
                            ((ipBytes[1].toInt() and 0xFF) shl 16) or
                            ((ipBytes[2].toInt() and 0xFF) shl 8) or
                            (ipBytes[3].toInt() and 0xFF)
                    val networkInt = ipInt and mask
                    val networkAddr = "${(networkInt ushr 24) and 0xFF}." +
                            "${(networkInt ushr 16) and 0xFF}." +
                            "${(networkInt ushr 8) and 0xFF}." +
                            "${networkInt and 0xFF}"
                    subnetStr = "$networkAddr/$prefixLen"
                    break
                }
            }

            // Get gateway IP from routes
            var gatewayIp = ""
            for (route in linkProperties.routes) {
                val gw = route.gateway
                if (gw != null && !gw.isLoopbackAddress && gw is java.net.Inet4Address) {
                    gatewayIp = gw.hostAddress ?: ""
                    break
                }
            }

            if (subnetStr.isNotEmpty()) {
                results.add(
                    NetworkInfo(
                        interfaceName = interfaceName,
                        ssid = ssid,
                        subnet = subnetStr,
                        gatewayIp = gatewayIp
                    )
                )
            }
        } catch (_: Exception) {
        }

        return results
    }

    fun scan(networkInfo: NetworkInfo): Flow<ScanEvent> = flow {
        // Parse subnet — only support /24 for now, fallback gracefully
        val parts = networkInfo.subnet.split("/")
        if (parts.size != 2) return@flow

        val baseIp = parts[0]
        val prefixLen = parts[1].toIntOrNull() ?: return@flow

        // Build list of IPs to scan
        val ips = buildIpList(baseIp, prefixLen)
        if (ips.isEmpty()) return@flow

        val total = ips.size

        coroutineScope {
            val deferreds = ips.mapIndexed { index, ip ->
                async {
                    val reachable = try {
                        InetAddress.getByName(ip).isReachable(1000)
                    } catch (_: Exception) {
                        false
                    }

                    val percent = ((index + 1) * 100) / total

                    if (reachable) {
                        val inetAddr = InetAddress.getByName(ip)
                        val hostname = try {
                            inetAddr.canonicalHostName ?: ip
                        } catch (_: Exception) {
                            ip
                        }
                        val isGateway = ip == networkInfo.gatewayIp
                        val hasHttp = checkHttp(ip)
                        val device = NetworkDevice(
                            ip = ip,
                            hostname = hostname,
                            isGateway = isGateway,
                            isPingable = true,
                            hasHttp = hasHttp
                        )
                        Pair(percent, device)
                    } else {
                        null
                    }
                }
            }

            // Emit progress and device-found events as deferred complete
            deferreds.forEachIndexed { index, deferred ->
                val percent = ((index + 1) * 100) / total
                emit(ScanEvent.Progress(percent, ips[index]))
                val result = deferred.await()
                if (result != null) {
                    emit(ScanEvent.DeviceFound(result.first, result.second))
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun buildIpList(baseIp: String, prefixLen: Int): List<String> {
        val octets = baseIp.split(".").mapNotNull { it.toIntOrNull() }
        if (octets.size != 4) return emptyList()

        return when {
            prefixLen >= 24 -> {
                // /24 or smaller — scan 254 hosts in the .x.x.0 network
                val prefix = "${octets[0]}.${octets[1]}.${octets[2]}"
                (1..254).map { "$prefix.$it" }
            }
            prefixLen >= 16 -> {
                // /16 — cap at 254 hosts in the same /24 as the base IP
                val prefix = "${octets[0]}.${octets[1]}.${octets[2]}"
                (1..254).map { "$prefix.$it" }
            }
            else -> {
                // Very large subnet — use the /24 containing the base address
                val prefix = "${octets[0]}.${octets[1]}.${octets[2]}"
                (1..254).map { "$prefix.$it" }
            }
        }
    }

    private fun checkHttp(ip: String): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress(ip, 80), 500)
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
