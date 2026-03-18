package com.networkanalyzer.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.ui.theme.*
import com.networkanalyzer.viewmodel.SettingsViewModel
import androidx.compose.ui.res.stringResource
import com.networkanalyzer.R

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val dnsServer by viewModel.dnsServer.collectAsState()
    val scanType by viewModel.scanType.collectAsState()
    val speedMethod by viewModel.speedMethod.collectAsState()
    val language by viewModel.language.collectAsState()

    var showClearDialog by remember { mutableStateOf(false) }
    var customDnsText by remember { mutableStateOf("") }
    val isCustomDns = dnsServer !in listOf("8.8.8.8", "1.1.1.1", "system")

    // Sync custom field when DNS is a custom value
    LaunchedEffect(dnsServer) {
        if (isCustomDns) customDnsText = dnsServer
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // DNS Server
        SettingsCard(title = stringResource(R.string.settings_dns_server)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsChip(
                        label = stringResource(R.string.settings_dns_google),
                        selected = dnsServer == "8.8.8.8",
                        onClick = { viewModel.setDnsServer("8.8.8.8") }
                    )
                    SettingsChip(
                        label = stringResource(R.string.settings_dns_cloudflare),
                        selected = dnsServer == "1.1.1.1",
                        onClick = { viewModel.setDnsServer("1.1.1.1") }
                    )
                    SettingsChip(
                        label = stringResource(R.string.settings_dns_system),
                        selected = dnsServer == "system",
                        onClick = { viewModel.setDnsServer("system") }
                    )
                    SettingsChip(
                        label = stringResource(R.string.settings_dns_custom),
                        selected = isCustomDns,
                        onClick = {
                            if (customDnsText.isNotBlank()) {
                                viewModel.setDnsServer(customDnsText)
                            } else {
                                viewModel.setDnsServer("")
                            }
                        }
                    )
                }
                if (isCustomDns || dnsServer == "") {
                    OutlinedTextField(
                        value = customDnsText,
                        onValueChange = { customDnsText = it },
                        label = { Text(stringResource(R.string.settings_dns_custom_label), color = TextSecondary, fontSize = 12.sp) },
                        placeholder = { Text(stringResource(R.string.settings_dns_custom_placeholder), color = TextSecondary, fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (customDnsText.isNotBlank()) viewModel.setDnsServer(customDnsText)
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Primary,
                            unfocusedBorderColor = TextSecondary,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = Primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = stringResource(R.string.settings_dns_active, if (dnsServer == "system") stringResource(R.string.settings_dns_system_default) else dnsServer),
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        // Default Scan Type
        SettingsCard(title = stringResource(R.string.settings_scan_type)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsChip(
                    label = stringResource(R.string.settings_scan_common),
                    selected = scanType == "common",
                    onClick = { viewModel.setScanType("common") }
                )
                SettingsChip(
                    label = stringResource(R.string.settings_scan_wellknown),
                    selected = scanType == "wellknown",
                    onClick = { viewModel.setScanType("wellknown") }
                )
                SettingsChip(
                    label = stringResource(R.string.settings_scan_all),
                    selected = scanType == "all",
                    onClick = { viewModel.setScanType("all") }
                )
            }
        }

        // Speed Test Method
        SettingsCard(title = stringResource(R.string.settings_speed_method)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsChip(
                    label = stringResource(R.string.settings_speed_librespeed),
                    selected = speedMethod == "librespeed",
                    onClick = { viewModel.setSpeedMethod("librespeed") }
                )
                SettingsChip(
                    label = stringResource(R.string.settings_speed_direct),
                    selected = speedMethod == "direct",
                    onClick = { viewModel.setSpeedMethod("direct") }
                )
            }
        }

        // Language
        SettingsCard(title = stringResource(R.string.settings_language)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsChip(
                    label = stringResource(R.string.settings_language_system),
                    selected = language == "system",
                    onClick = { viewModel.setLanguage("system") }
                )
                SettingsChip(
                    label = stringResource(R.string.settings_language_english),
                    selected = language == "en",
                    onClick = { viewModel.setLanguage("en") }
                )
                SettingsChip(
                    label = stringResource(R.string.settings_language_vietnamese),
                    selected = language == "vi",
                    onClick = { viewModel.setLanguage("vi") }
                )
            }
        }

        // Clear History
        SettingsCard(title = stringResource(R.string.settings_history_section)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_history_desc),
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Button(
                    onClick = { showClearDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Error),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(stringResource(R.string.btn_clear_history), color = TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = Card,
            title = {
                Text(stringResource(R.string.settings_clear_dialog_title), color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    stringResource(R.string.settings_clear_dialog_message),
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    showClearDialog = false
                }) {
                    Text(stringResource(R.string.btn_clear), color = Error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.btn_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = Card,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                color = Primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

@Composable
private fun SettingsChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 13.sp,
                color = if (selected) Background else TextSecondary
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Primary,
            containerColor = Surface,
            selectedLabelColor = Background,
            labelColor = TextSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            selectedBorderColor = Primary,
            borderColor = TextSecondary.copy(alpha = 0.4f),
            borderWidth = 1.dp,
            selectedBorderWidth = 0.dp
        )
    )
}
