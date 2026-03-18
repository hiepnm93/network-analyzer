package com.networkanalyzer.ui.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.networkanalyzer.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.network.NetworkDevice
import com.networkanalyzer.network.NetworkInfo
import com.networkanalyzer.ui.components.ProgressCard
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card as CardColor
import com.networkanalyzer.ui.theme.Error
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.Success
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import com.networkanalyzer.viewmodel.ScannerViewModel

@Composable
fun ScannerScreen(viewModel: ScannerViewModel = hiltViewModel()) {
    val networks by viewModel.networks.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val statusText by viewModel.statusText.collectAsState()

    val selectedNetwork = networks.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Network info card
        NetworkInfoCard(networkInfo = selectedNetwork)

        Spacer(modifier = Modifier.height(12.dp))

        // SCAN / STOP button
        Button(
            onClick = {
                if (isScanning) {
                    viewModel.stopScan()
                } else if (selectedNetwork != null) {
                    viewModel.startScan(selectedNetwork)
                }
            },
            enabled = selectedNetwork != null || isScanning,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isScanning) Error else Primary,
                disabledContainerColor = TextSecondary
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isScanning) stringResource(R.string.btn_stop_scan) else stringResource(R.string.btn_scan_network),
                color = if (isScanning) TextPrimary else Background,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Progress card (only when scanning)
        if (isScanning) {
            ProgressCard(
                progress = progress / 100f,
                current = progress,
                total = 100,
                statusText = statusText
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Legend
        LegendSection()

        Spacer(modifier = Modifier.height(8.dp))

        // Device count
        Text(
            text = if (devices.isEmpty()) stringResource(R.string.scanner_no_devices) else stringResource(R.string.scanner_devices_found, devices.size),
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        // Device list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(
                items = devices,
                key = { it.ip }
            ) { device ->
                DeviceCard(device = device)
            }
        }
    }
}

@Composable
private fun NetworkInfoCard(networkInfo: NetworkInfo?) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CardColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.scanner_network_label),
                color = Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (networkInfo == null) {
                Text(
                    text = stringResource(R.string.scanner_no_network),
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            } else {
                NetworkInfoRow(stringResource(R.string.scanner_info_interface), networkInfo.interfaceName)
                if (networkInfo.ssid.isNotEmpty() && networkInfo.ssid != "<unknown ssid>") {
                    NetworkInfoRow(stringResource(R.string.scanner_info_ssid), networkInfo.ssid)
                }
                NetworkInfoRow(stringResource(R.string.scanner_info_subnet), networkInfo.subnet)
                if (networkInfo.gatewayIp.isNotEmpty()) {
                    NetworkInfoRow(stringResource(R.string.scanner_info_gateway), networkInfo.gatewayIp)
                }
            }
        }
    }
}

@Composable
private fun NetworkInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LegendSection() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CardColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = stringResource(R.string.scanner_legend),
                color = Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendItem("\uD83D\uDFE2", stringResource(R.string.scanner_legend_gateway))
                LegendItem("\uD83C\uDF10", stringResource(R.string.scanner_legend_website))
                LegendItem("\uD83D\uDCE1", stringResource(R.string.scanner_legend_upnp))
                LegendItem("\uD83C\uDFD3", stringResource(R.string.scanner_legend_pingable))
                LegendItem("\uD83D\uDD0D", stringResource(R.string.scanner_legend_scanning))
                LegendItem("\uD83C\uDF4E", stringResource(R.string.scanner_legend_bonjour))
                LegendItem("\uD83D\uDD37", stringResource(R.string.scanner_legend_ipv6))
            }
        }
    }
}

@Composable
private fun LegendItem(emoji: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = emoji, fontSize = 14.sp)
        Text(text = label, color = TextSecondary, fontSize = 9.sp)
    }
}

@Composable
private fun DeviceCard(device: NetworkDevice) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Top row: IP + status emojis
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = device.ip,
                    color = Primary,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                StatusEmojiRow(device = device)
            }

            // Hostname (if different from IP)
            if (device.hostname.isNotEmpty() && device.hostname != device.ip) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = device.hostname,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // MAC + vendor
            if (device.mac.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = device.mac,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    if (device.vendor.isNotEmpty()) {
                        Text(
                            text = device.vendor,
                            color = TextPrimary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusEmojiRow(device: NetworkDevice) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (device.isGateway)   Text(text = "\uD83D\uDFE2", fontSize = 14.sp) // Green circle — Gateway
        if (device.hasHttp)     Text(text = "\uD83C\uDF10", fontSize = 14.sp) // Globe — Website
        if (device.hasUpnp)     Text(text = "\uD83D\uDCE1", fontSize = 14.sp) // Satellite — UPnP
        if (device.isPingable)  Text(text = "\uD83C\uDFD3", fontSize = 14.sp) // Ping-pong — Pingable
        if (device.isScanning)  Text(text = "\uD83D\uDD0D", fontSize = 14.sp) // Magnifier — Scanning
        if (device.hasBonjour)  Text(text = "\uD83C\uDF4E", fontSize = 14.sp) // Apple — Bonjour
        if (device.hasIpv6)     Text(text = "\uD83D\uDD37", fontSize = 14.sp) // Blue diamond — IPv6
    }
}
