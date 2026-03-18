package com.networkanalyzer.ui.traceroute

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.networkanalyzer.network.TracerouteHop
import com.networkanalyzer.util.GeoLocation
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Error
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import com.networkanalyzer.viewmodel.TracerouteViewModel

private val MAX_HOPS_OPTIONS = listOf(30, 64)
private val PROTOCOL_OPTIONS = listOf("ICMP", "UDP", "TCP")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TracerouteScreen(viewModel: TracerouteViewModel = hiltViewModel()) {
    val hops by viewModel.hops.collectAsState()
    val geoData by viewModel.geoData.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val maxHops by viewModel.maxHops.collectAsState()

    var host by remember { mutableStateOf("8.8.8.8") }
    var selectedMaxHopsIndex by remember { mutableIntStateOf(0) }
    var selectedProtocolIndex by remember { mutableIntStateOf(0) }

    val listState = rememberLazyListState()

    // Auto-scroll to latest hop as they arrive
    LaunchedEffect(hops.size) {
        if (hops.isNotEmpty()) {
            listState.animateScrollToItem(hops.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // --- Input row ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text(stringResource(R.string.label_host_ip), color = TextSecondary) },
                singleLine = true,
                enabled = !isRunning,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = TextSecondary,
                    disabledTextColor = TextSecondary,
                    disabledBorderColor = TextSecondary
                )
            )
            Button(
                onClick = {
                    if (isRunning) {
                        viewModel.stopTrace()
                    } else {
                        val trimmed = host.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.startTrace(
                                host = trimmed,
                                maxHops = MAX_HOPS_OPTIONS[selectedMaxHopsIndex],
                                protocol = PROTOCOL_OPTIONS[selectedProtocolIndex]
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) Error else Primary
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isRunning) stringResource(R.string.btn_stop) else stringResource(R.string.btn_go),
                    color = if (isRunning) TextPrimary else Background,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- Max hops selector ---
        OptionRow(label = stringResource(R.string.label_max_hops)) {
            MAX_HOPS_OPTIONS.forEachIndexed { index, value ->
                FilterChip(
                    selected = selectedMaxHopsIndex == index,
                    onClick = { if (!isRunning) selectedMaxHopsIndex = index },
                    label = { Text(value.toString(), fontSize = 12.sp) },
                    enabled = !isRunning,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary,
                        selectedLabelColor = Background,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // --- Protocol selector ---
        OptionRow(label = stringResource(R.string.label_protocol)) {
            PROTOCOL_OPTIONS.forEachIndexed { index, proto ->
                FilterChip(
                    selected = selectedProtocolIndex == index,
                    onClick = { if (!isRunning) selectedProtocolIndex = index },
                    label = { Text(proto, fontSize = 12.sp) },
                    enabled = !isRunning,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary,
                        selectedLabelColor = Background,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- Progress bar ---
        if (isRunning || hops.isNotEmpty()) {
            val progress = if (maxHops > 0) hops.size.toFloat() / maxHops.toFloat() else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = Primary,
                trackColor = Card
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.traceroute_hop_progress, hops.size, maxHops),
                color = TextSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // --- Table header ---
        if (hops.isNotEmpty()) {
            TableHeader()
            Spacer(modifier = Modifier.height(4.dp))
        }

        // --- Hop rows ---
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(
                items = hops,
                key = { it.hopNumber }
            ) { hop ->
                HopRow(hop = hop, geo = if (!hop.isTimeout) geoData[hop.ip] else null)
            }
        }
    }
}

@Composable
private fun OptionRow(label: String, content: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.width(72.dp)
        )
        content()
    }
}

@Composable
private fun TableHeader() {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "#",
                color = Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(28.dp)
            )
            Text(
                text = stringResource(R.string.traceroute_col_ip),
                color = Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(110.dp)
            )
            Text(
                text = stringResource(R.string.traceroute_col_location),
                color = Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.traceroute_col_ms),
                color = Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HopRow(hop: TracerouteHop, geo: GeoLocation?) {
    val rowColor = if (hop.isTimeout) Error.copy(alpha = 0.10f) else Card

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = rowColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Hop number
            Text(
                text = "${hop.hopNumber}",
                color = TextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.width(28.dp)
            )

            if (hop.isTimeout) {
                // Timeout placeholder
                Text(
                    text = "★ ★ ★",
                    color = Error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            } else {
                // IP address
                Text(
                    text = hop.ip,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.width(110.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Location (city, country / ISP)
                Column(modifier = Modifier.weight(1f)) {
                    if (geo != null) {
                        val cityCountry = listOf(geo.city, geo.country)
                            .filter { it.isNotEmpty() }
                            .joinToString(", ")
                        if (cityCountry.isNotEmpty()) {
                            Text(
                                text = cityCountry,
                                color = TextPrimary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (geo.isp.isNotEmpty()) {
                            Text(
                                text = geo.isp,
                                color = TextSecondary,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = "—",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                // Latency
                Text(
                    text = "${"%.1f".format(hop.timeMs)}",
                    color = Primary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
