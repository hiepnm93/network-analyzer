package com.networkanalyzer.ui.speedtest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.networkanalyzer.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.data.db.SpeedTestEntity
import com.networkanalyzer.network.SpeedTestPhase
import com.networkanalyzer.network.SpeedTestResult
import com.networkanalyzer.ui.components.GaugeSpeedometer
import com.networkanalyzer.ui.components.RealtimeLineChart
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Error
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.Success
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import com.networkanalyzer.ui.theme.Warning
import com.networkanalyzer.viewmodel.SpeedTestViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpeedTestScreen(
    viewModel: SpeedTestViewModel = hiltViewModel()
) {
    val isRunning    by viewModel.isRunning.collectAsState()
    val phase        by viewModel.phase.collectAsState()
    val progress     by viewModel.progress.collectAsState()
    val currentSpeed by viewModel.currentSpeed.collectAsState()
    val result       by viewModel.result.collectAsState()
    val speedSamples by viewModel.speedSamples.collectAsState()
    val historyList  by viewModel.history.collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Gauge ──────────────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(8.dp))
            GaugeSpeedometer(
                value = currentSpeed,
                maxValue = 200.0,
                unit = "Mbps"
            )
        }

        // ── Phase label ────────────────────────────────────────────────────────
        item {
            val phaseLabel = when {
                !isRunning && result == null -> stringResource(R.string.speedtest_tap_to_start)
                !isRunning && result != null -> stringResource(R.string.speedtest_complete)
                else -> when (phase) {
                    SpeedTestPhase.PING     -> stringResource(R.string.speedtest_measuring_ping)
                    SpeedTestPhase.DOWNLOAD -> stringResource(R.string.speedtest_downloading)
                    SpeedTestPhase.UPLOAD   -> stringResource(R.string.speedtest_uploading)
                    SpeedTestPhase.COMPLETE -> stringResource(R.string.speedtest_complete)
                }
            }
            Text(
                text = phaseLabel,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = if (isRunning) Primary else TextSecondary
            )
        }

        // ── Progress bar (shown while running) ─────────────────────────────────
        if (isRunning) {
            item {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = Primary,
                    trackColor = Card
                )
            }
        }

        // ── 2×2 metric cards ───────────────────────────────────────────────────
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    label = stringResource(R.string.speedtest_download),
                    value = result?.downloadMbps,
                    unit = "Mbps",
                    color = Primary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = stringResource(R.string.speedtest_upload),
                    value = result?.uploadMbps,
                    unit = "Mbps",
                    color = Success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    label = stringResource(R.string.speedtest_ping),
                    value = result?.pingMs,
                    unit = "ms",
                    color = Warning,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = stringResource(R.string.speedtest_jitter),
                    value = result?.jitterMs,
                    unit = "ms",
                    color = Error,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ── Realtime chart ─────────────────────────────────────────────────────
        if (speedSamples.isNotEmpty()) {
            item {
                androidx.compose.material3.Surface(
                    color = Card,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.speedtest_speed_over_time),
                            fontSize = 12.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        val maxSample = speedSamples.maxOrNull() ?: 1f
                        RealtimeLineChart(
                            data = speedSamples,
                            maxValue = (maxSample * 1.2f).coerceAtLeast(1f),
                            lineColor = if (phase == SpeedTestPhase.UPLOAD) Success else Primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // ── START / STOP button ────────────────────────────────────────────────
        item {
            Button(
                onClick = { if (isRunning) viewModel.stopTest() else viewModel.startTest() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) Error else Primary
                )
            ) {
                Text(
                    text = if (isRunning) stringResource(R.string.btn_stop) else stringResource(R.string.btn_start_test),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Background
                )
            }
        }

        // ── History section ────────────────────────────────────────────────────
        if (historyList.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.speedtest_history),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }

            items(historyList) { entity ->
                HistoryRow(entity)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: Double?,
    unit: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Card)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (value != null) "%.1f".format(value) else "--",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (value != null) color else TextSecondary
            )
            Text(
                text = unit,
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun HistoryRow(entity: SpeedTestEntity) {
    val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    val date = fmt.format(Date(entity.timestamp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Card)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = date,
                fontSize = 12.sp,
                color = TextSecondary,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "↓ ${"%.1f".format(entity.downloadMbps)}",
                    fontSize = 12.sp,
                    color = Primary
                )
                Text(
                    text = "↑ ${"%.1f".format(entity.uploadMbps)}",
                    fontSize = 12.sp,
                    color = Success
                )
                Text(
                    text = "${"%.0f".format(entity.pingMs)}ms",
                    fontSize = 12.sp,
                    color = Warning
                )
            }
        }
    }
}
