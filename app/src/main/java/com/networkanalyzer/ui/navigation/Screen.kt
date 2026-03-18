package com.networkanalyzer.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

enum class Screen(
    val route: String,
    val title: String,
    val titleVi: String,
    val icon: ImageVector
) {
    Scanner(
        route = "scanner",
        title = "Scanner",
        titleVi = "Quét mạng",
        icon = Icons.Filled.Router
    ),
    Ping(
        route = "ping",
        title = "Ping",
        titleVi = "Ping",
        icon = Icons.Filled.Wifi
    ),
    Traceroute(
        route = "traceroute",
        title = "Traceroute",
        titleVi = "Theo dõi tuyến",
        icon = Icons.Filled.Timeline
    ),
    DnsWhois(
        route = "dns_whois",
        title = "DNS & Whois",
        titleVi = "DNS & Whois",
        icon = Icons.Filled.Dns
    ),
    PortScan(
        route = "port_scan",
        title = "Port Scan",
        titleVi = "Quét cổng",
        icon = Icons.Filled.CellTower
    ),
    SpeedTest(
        route = "speed_test",
        title = "Speed Test",
        titleVi = "Kiểm tra tốc độ",
        icon = Icons.Filled.Speed
    ),
    WifiSignal(
        route = "wifi_signal",
        title = "WiFi Signal",
        titleVi = "Tín hiệu WiFi",
        icon = Icons.Filled.Wifi
    ),
    Settings(
        route = "settings",
        title = "Settings",
        titleVi = "Cài đặt",
        icon = Icons.Filled.Settings
    ),
    About(
        route = "about",
        title = "About",
        titleVi = "Giới thiệu",
        icon = Icons.Filled.Info
    );

    companion object {
        val mainScreens = listOf(Scanner, Ping, Traceroute, DnsWhois, PortScan, SpeedTest, WifiSignal)
        val bottomScreens = listOf(Settings, About)
    }
}
