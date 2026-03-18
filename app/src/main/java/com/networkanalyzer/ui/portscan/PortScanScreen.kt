package com.networkanalyzer.ui.portscan

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import com.networkanalyzer.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.network.PortResult
import com.networkanalyzer.network.PortState
import com.networkanalyzer.ui.components.ProgressCard
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Error
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.Success
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import com.networkanalyzer.ui.theme.Warning
import com.networkanalyzer.viewmodel.PortScanViewModel

private val SCAN_TYPES = listOf("common", "well-known", "all", "custom")
private val SCAN_TYPE_LABELS = listOf("Common", "Well-known", "All", "Custom")

private val TIMEOUT_OPTIONS = listOf(200, 500, 1000, 2000)
private val TIMEOUT_LABELS = listOf("200ms", "500ms", "1s", "2s")

private val THREAD_OPTIONS = listOf(10, 25, 50)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortScanScreen(viewModel: PortScanViewModel = hiltViewModel()) {
    val results by viewModel.results.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val statusText by viewModel.statusText.collectAsState()

    val context = LocalContext.current

    var host by remember { mutableStateOf("") }
    var selectedScanTypeIndex by remember { mutableIntStateOf(0) }
    var selectedTimeoutIndex by remember { mutableIntStateOf(1) }
    var selectedThreadIndex by remember { mutableIntStateOf(2) }
    var customStart by remember { mutableStateOf("1") }
    var customEnd by remember { mutableStateOf("1024") }
    var closedSectionExpanded by remember { mutableStateOf(false) }

    val openPorts = remember(results) { results.filter { it.state == PortState.OPEN } }
    val closedFilteredPorts = remember(results) { results.filter { it.state != PortState.OPEN } }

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
                enabled = !isScanning,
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
                    if (isScanning) {
                        viewModel.stopScan()
                    } else {
                        val trimmed = host.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.startScan(
                                host = trimmed,
                                scanType = SCAN_TYPES[selectedScanTypeIndex],
                                timeoutMs = TIMEOUT_OPTIONS[selectedTimeoutIndex],
                                concurrency = THREAD_OPTIONS[selectedThreadIndex],
                                customStart = customStart.toIntOrNull() ?: 1,
                                customEnd = customEnd.toIntOrNull() ?: 1024
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isScanning) Error else Primary
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isScanning) stringResource(R.string.btn_stop) else stringResource(R.string.btn_scan),
                    color = if (isScanning) TextPrimary else Background,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- Scan type chips ---
        ChipSelectorRow(label = stringResource(R.string.label_type)) {
            SCAN_TYPE_LABELS.forEachIndexed { index, label ->
                FilterChip(
                    selected = selectedScanTypeIndex == index,
                    onClick = { if (!isScanning) selectedScanTypeIndex = index },
                    label = { Text(label, fontSize = 12.sp) },
                    enabled = !isScanning,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary,
                        selectedLabelColor = Background,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        // --- Custom range fields (only when Custom selected) ---
        AnimatedVisibility(visible = selectedScanTypeIndex == 3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.label_range), color = TextSecondary, fontSize = 12.sp, modifier = Modifier.width(56.dp))
                OutlinedTextField(
                    value = customStart,
                    onValueChange = { customStart = it },
                    label = { Text(stringResource(R.string.label_start), color = TextSecondary) },
                    singleLine = true,
                    enabled = !isScanning,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                Text("–", color = TextSecondary)
                OutlinedTextField(
                    value = customEnd,
                    onValueChange = { customEnd = it },
                    label = { Text(stringResource(R.string.label_end), color = TextSecondary) },
                    singleLine = true,
                    enabled = !isScanning,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // --- Timeout chips ---
        ChipSelectorRow(label = stringResource(R.string.label_timeout)) {
            TIMEOUT_LABELS.forEachIndexed { index, label ->
                FilterChip(
                    selected = selectedTimeoutIndex == index,
                    onClick = { if (!isScanning) selectedTimeoutIndex = index },
                    label = { Text(label, fontSize = 12.sp) },
                    enabled = !isScanning,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary,
                        selectedLabelColor = Background,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // --- Thread chips ---
        ChipSelectorRow(label = stringResource(R.string.label_threads)) {
            THREAD_OPTIONS.forEachIndexed { index, count ->
                FilterChip(
                    selected = selectedThreadIndex == index,
                    onClick = { if (!isScanning) selectedThreadIndex = index },
                    label = { Text(count.toString(), fontSize = 12.sp) },
                    enabled = !isScanning,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary,
                        selectedLabelColor = Background,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- Progress card (only while scanning) ---
        AnimatedVisibility(visible = isScanning) {
            Column {
                ProgressCard(
                    progress = progress / 100f,
                    current = progress,
                    total = 100,
                    statusText = statusText,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // --- Results list ---
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Summary + copy button
            if (results.isNotEmpty() || !isScanning) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Found: ${openPorts.size} open port${if (openPorts.size != 1) "s" else ""}",
                            color = if (openPorts.isNotEmpty()) Success else TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        if (openPorts.isNotEmpty()) {
                            Button(
                                onClick = { copyOpenPortsToClipboard(context, openPorts) },
                                colors = ButtonDefaults.buttonColors(containerColor = Card),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 10.dp,
                                    vertical = 4.dp
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = Primary,
                                    modifier = Modifier
                                        .width(16.dp)
                                        .height(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.btn_copy_results), color = Primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(4.dp)) }
            }

            // OPEN section header
            if (openPorts.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "OPEN (${openPorts.size})",
                        color = Success
                    )
                }
                items(openPorts, key = { "open_${it.port}" }) { result ->
                    PortResultRow(result)
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            // CLOSED / FILTERED collapsible section
            if (closedFilteredPorts.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { closedSectionExpanded = !closedSectionExpanded }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CLOSED / FILTERED (${closedFilteredPorts.size})",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = if (closedSectionExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (closedSectionExpanded) "Collapse" else "Expand",
                            tint = TextSecondary
                        )
                    }
                }
                if (closedSectionExpanded) {
                    items(closedFilteredPorts, key = { "closed_${it.port}" }) { result ->
                        PortResultRow(result)
                    }
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            // Legend
            if (results.isNotEmpty()) {
                item {
                    PortScanLegend()
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ChipSelectorRow(label: String, content: @Composable () -> Unit) {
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
private fun SectionHeader(title: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = title,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}

@Composable
private fun PortResultRow(result: PortResult) {
    val stateIcon = when (result.state) {
        PortState.OPEN -> "\uD83D\uDFE2"      // green circle
        PortState.CLOSED -> "\uD83D\uDD34"    // red circle
        PortState.FILTERED -> "\uD83D\uDFE1"  // yellow circle
    }
    val stateColor = when (result.state) {
        PortState.OPEN -> Success
        PortState.CLOSED -> Error
        PortState.FILTERED -> Warning
    }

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
                text = stateIcon,
                fontSize = 13.sp,
                modifier = Modifier.width(22.dp)
            )
            Text(
                text = result.port.toString(),
                color = stateColor,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(52.dp)
            )
            Text(
                text = result.serviceName,
                color = TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (result.state == PortState.OPEN && result.responseTimeMs > 0) {
                Text(
                    text = "${result.responseTimeMs}ms",
                    color = Primary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun PortScanLegend() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "\uD83D\uDFE2 Open", color = Success, fontSize = 12.sp)
            Text(text = "\uD83D\uDD34 Closed", color = Error, fontSize = 12.sp)
            Text(text = "\uD83D\uDFE1 Filtered", color = Warning, fontSize = 12.sp)
        }
    }
}

private fun copyOpenPortsToClipboard(context: Context, openPorts: List<PortResult>) {
    val text = openPorts.sortedBy { it.port }.joinToString("\n") { result ->
        "${result.port}\t${result.serviceName}\t${result.responseTimeMs}ms"
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Open Ports", text))
}
