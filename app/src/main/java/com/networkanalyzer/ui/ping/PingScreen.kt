package com.networkanalyzer.ui.ping

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.network.PingResult
import com.networkanalyzer.ui.components.RealtimeBarChart
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Error
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.Success
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import com.networkanalyzer.viewmodel.PingViewModel

private val COUNT_OPTIONS = listOf(-1, 10, 50, 100)
private val COUNT_LABELS = listOf("∞", "10", "50", "100")
private val SIZE_OPTIONS = listOf(64, 128, 256, 512, 1024)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PingScreen(viewModel: PingViewModel = hiltViewModel()) {
    val results by viewModel.results.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()

    var host by remember { mutableStateOf("8.8.8.8") }
    var selectedCountIndex by remember { mutableIntStateOf(0) }
    var selectedSizeIndex by remember { mutableIntStateOf(0) }

    val listState = rememberLazyListState()

    // Auto-scroll to newest (first in reversed list) when results change
    LaunchedEffect(results.size) {
        if (results.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    // Last 50 results for the bar chart, mapped to time values (-1 for timeouts)
    val chartData = remember(results) {
        results.takeLast(50).map { if (it.isTimeout) -1f else it.timeMs.toFloat() }
    }
    val chartMax = remember(chartData) {
        chartData.filter { it >= 0f }.maxOrNull()?.coerceAtLeast(1f) ?: 1f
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
                        viewModel.stopPing()
                    } else {
                        val trimmed = host.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.startPing(
                                host = trimmed,
                                count = COUNT_OPTIONS[selectedCountIndex],
                                packetSize = SIZE_OPTIONS[selectedSizeIndex]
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

        // --- Count selector ---
        SelectorRow(label = stringResource(R.string.label_count)) {
            COUNT_LABELS.forEachIndexed { index, label ->
                FilterChip(
                    selected = selectedCountIndex == index,
                    onClick = { if (!isRunning) selectedCountIndex = index },
                    label = { Text(label, fontSize = 12.sp) },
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

        // --- Packet size selector ---
        SelectorRow(label = stringResource(R.string.label_size_bytes)) {
            SIZE_OPTIONS.forEachIndexed { index, size ->
                FilterChip(
                    selected = selectedSizeIndex == index,
                    onClick = { if (!isRunning) selectedSizeIndex = index },
                    label = { Text(size.toString(), fontSize = 12.sp) },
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

        // --- Stats card ---
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Header row: LIVE indicator + sent/lost counters
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isRunning) Success else TextSecondary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) stringResource(R.string.status_live) else stringResource(R.string.status_idle),
                            color = if (isRunning) Success else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LabeledValue(stringResource(R.string.ping_sent), stats.sent.toString())
                        LabeledValue(stringResource(R.string.ping_lost), stats.lost.toString(), valueColor = if (stats.lost > 0) Error else TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Realtime bar chart
                RealtimeBarChart(
                    data = chartData,
                    maxValue = chartMax,
                    barColor = Primary,
                    errorColor = Error,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Min / Avg / Max / Jitter / Loss% row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val lossPercent = if (stats.sent > 0)
                        (stats.lost * 100.0 / stats.sent)
                    else 0.0

                    StatItem(stringResource(R.string.ping_min), "${stats.minMs.toInt()} ms")
                    StatItem(stringResource(R.string.ping_avg), "${stats.avgMs.toInt()} ms")
                    StatItem(stringResource(R.string.ping_max), "${stats.maxMs.toInt()} ms")
                    StatItem(stringResource(R.string.ping_jitter), "${stats.jitterMs.toInt()} ms")
                    StatItem(stringResource(R.string.ping_loss), "${"%.0f".format(lossPercent)}%",
                        valueColor = if (lossPercent > 0) Error else Success)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- Results log ---
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            reverseLayout = true
        ) {
            items(
                items = results.asReversed(),
                key = { it.sequence }
            ) { result ->
                PingResultRow(result)
            }
        }
    }
}

@Composable
private fun SelectorRow(label: String, content: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.width(56.dp)
        )
        content()
    }
}

@Composable
private fun LabeledValue(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = TextSecondary, fontSize = 10.sp)
        Text(text = value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = TextSecondary, fontSize = 10.sp)
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PingResultRow(result: PingResult) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "#${result.sequence}",
                color = TextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.width(36.dp)
            )
            if (result.isTimeout) {
                Text(
                    text = stringResource(R.string.ping_timeout),
                    color = Error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Text(
                    text = "${result.bytes}B",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.width(36.dp)
                )
                Text(
                    text = result.host,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${"%.2f".format(result.timeMs)} ms",
                    color = Primary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
