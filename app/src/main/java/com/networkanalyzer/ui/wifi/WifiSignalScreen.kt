package com.networkanalyzer.ui.wifi

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.network.WifiNetwork
import com.networkanalyzer.ui.components.RealtimeLineChart
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Error
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.Success
import com.networkanalyzer.ui.theme.Surface
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import com.networkanalyzer.ui.theme.Warning
import com.networkanalyzer.viewmodel.WifiViewModel
import androidx.compose.ui.res.stringResource
import com.networkanalyzer.R

// Convert dBm (-30 best .. -90 worst) to 0..1 fraction
private fun dbmToFraction(dbm: Int): Float {
    val clamped = dbm.coerceIn(-90, -30)
    return (clamped + 90).toFloat() / 60f
}

private fun signalColor(dbm: Int): Color = when {
    dbm >= -60 -> Success
    dbm >= -75 -> Warning
    else       -> Error
}

@Composable
fun WifiSignalScreen(viewModel: WifiViewModel = hiltViewModel()) {
    val connected by viewModel.connectedNetwork.collectAsState()
    val surrounding by viewModel.surroundingNetworks.collectAsState()
    val signalHistory by viewModel.signalHistory.collectAsState()
    val selectedView by viewModel.selectedView.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }

        // ── Connected network card ──────────────────────────────────────────
        item {
            ConnectedNetworkCard(network = connected)
        }

        // ── Toggle buttons ──────────────────────────────────────────────────
        item {
            ViewToggle(selectedView = selectedView, onSelect = viewModel::setView)
        }

        // ── Graph / Channel view ────────────────────────────────────────────
        if (selectedView == "graph") {
            item {
                SignalGraphCard(signalHistory = signalHistory)
            }
        } else {
            item {
                ChannelCongestionCard(networks = surrounding)
            }
        }

        // ── Surrounding hotspots ────────────────────────────────────────────
        item {
            Text(
                text = stringResource(R.string.wifi_surrounding_networks, surrounding.size),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }

        items(surrounding) { network ->
            SurroundingNetworkItem(network = network)
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

// ── Connected network card ─────────────────────────────────────────────────

@Composable
private fun ConnectedNetworkCard(network: WifiNetwork?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .padding(16.dp)
    ) {
        if (network == null) {
            Text(
                text = stringResource(R.string.wifi_not_connected),
                color = TextSecondary,
                fontSize = 16.sp
            )
        } else {
            Column {
                Text(
                    text = network.ssid,
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))

                // Signal dBm + progress bar
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${network.signalDbm} dBm",
                        color = signalColor(network.signalDbm),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier.width(80.dp)
                    )
                    LinearProgressIndicator(
                        progress = { dbmToFraction(network.signalDbm) },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = signalColor(network.signalDbm),
                        trackColor = Card
                    )
                }

                Spacer(Modifier.height(10.dp))

                InfoGrid(
                    listOf(
                        stringResource(R.string.wifi_channel) to network.channel.toString(),
                        stringResource(R.string.wifi_band)    to network.band,
                        stringResource(R.string.wifi_speed)   to "${network.linkSpeedMbps} Mbps",
                        stringResource(R.string.wifi_security) to network.security,
                        stringResource(R.string.wifi_bssid)   to network.bssid
                    )
                )
            }
        }
    }
}

@Composable
private fun InfoGrid(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEach { (label, value) ->
            Row {
                Text(
                    text = "$label: ",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.width(72.dp)
                )
                Text(
                    text = value,
                    color = TextPrimary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// ── Toggle ─────────────────────────────────────────────────────────────────

@Composable
private fun ViewToggle(selectedView: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Surface)
    ) {
        listOf("graph" to stringResource(R.string.wifi_view_graph), "channel" to stringResource(R.string.wifi_view_channel)).forEach { (key, label) ->
            val active = selectedView == key
            Text(
                text = label,
                color = if (active) Background else TextSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) Primary else Color.Transparent)
                    .clickable { onSelect(key) }
                    .padding(vertical = 10.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// ── Signal graph ───────────────────────────────────────────────────────────

@Composable
private fun SignalGraphCard(signalHistory: List<Int>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = stringResource(R.string.wifi_signal_history), color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(text = "-30 dBm", color = TextSecondary, fontSize = 11.sp)
            }

            Spacer(Modifier.height(8.dp))

            // Map dBm values to 0..1 range for chart (inverted: -30=max, -90=0)
            val chartData = signalHistory.map { dbm ->
                val clamped = dbm.coerceIn(-90, -30)
                (clamped + 90).toFloat() // 0..60
            }

            RealtimeLineChart(
                data = chartData,
                maxValue = 60f,
                lineColor = Primary,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "-90 dBm", color = TextSecondary, fontSize = 11.sp)
                Text(
                    text = if (signalHistory.isNotEmpty()) "${signalHistory.last()} dBm" else "—",
                    color = if (signalHistory.isNotEmpty()) signalColor(signalHistory.last()) else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ── Channel congestion ─────────────────────────────────────────────────────

@Composable
private fun ChannelCongestionCard(networks: List<WifiNetwork>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .padding(16.dp)
    ) {
        Column {
            // 2.4 GHz channels 1-14
            val band24 = networks.filter { it.frequency in 2400..2500 }
            val counts24 = (1..14).map { ch -> ch to band24.count { it.channel == ch } }
            val max24 = counts24.maxOfOrNull { it.second }.coerceAtLeast(1)

            Text(
                text = stringResource(R.string.wifi_band_2ghz),
                color = Primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            counts24.forEach { (ch, count) ->
                ChannelBar(channel = ch, count = count, maxCount = max24)
            }

            Spacer(Modifier.height(14.dp))

            // 5 GHz — collect unique channels from scan results
            val band5 = networks.filter { it.frequency in 5000..6000 }
            val channels5 = band5.map { it.channel }.distinct().sorted()
                .let { list -> if (list.isEmpty()) listOf(36, 40, 44, 48, 52, 56, 60, 64, 100, 104, 108, 112, 116, 120, 124, 128, 132, 136, 140, 149, 153, 157, 161, 165) else list }
            val counts5 = channels5.map { ch -> ch to band5.count { it.channel == ch } }
            val max5 = counts5.maxOfOrNull { it.second }.coerceAtLeast(1)

            Text(
                text = stringResource(R.string.wifi_band_5ghz),
                color = Primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            counts5.forEach { (ch, count) ->
                ChannelBar(channel = ch, count = count, maxCount = max5)
            }
        }
    }
}

@Composable
private fun ChannelBar(channel: Int, count: Int, maxCount: Int) {
    val fraction = if (maxCount > 0) count.toFloat() / maxCount else 0f
    val barColor = when {
        fraction > 0.66f -> Error
        fraction > 0.33f -> Warning
        fraction > 0f    -> Success
        else             -> Card
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Ch $channel",
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(44.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Card)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(barColor)
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (count > 0) count.toString() else "",
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(16.dp)
        )
    }
}

// ── Surrounding network item ───────────────────────────────────────────────

@Composable
private fun SurroundingNetworkItem(network: WifiNetwork) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Surface)
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = network.ssid.ifEmpty { stringResource(R.string.wifi_hidden_ssid) },
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${network.signalDbm} dBm",
                    color = signalColor(network.signalDbm),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { dbmToFraction(network.signalDbm) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = signalColor(network.signalDbm),
                trackColor = Card
            )

            Spacer(Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Ch ${network.channel}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Text(
                    text = network.band,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                Text(
                    text = network.security,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ── Extension helpers ──────────────────────────────────────────────────────

private fun Int?.coerceAtLeast(min: Int): Int = this?.coerceAtLeast(min) ?: min
