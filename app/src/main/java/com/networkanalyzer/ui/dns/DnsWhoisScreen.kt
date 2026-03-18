package com.networkanalyzer.ui.dns

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.network.DnsRecord
import com.networkanalyzer.network.WhoisInfo
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Error
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import com.networkanalyzer.viewmodel.DnsViewModel

private data class DnsServerOption(val label: String, val ip: String)

private val DNS_SERVERS = listOf(
    DnsServerOption("Google", "8.8.8.8"),
    DnsServerOption("Cloudflare", "1.1.1.1"),
    DnsServerOption("OpenDNS", "208.67.222.222"),
    DnsServerOption("Quad9", "9.9.9.9")
)

private val TAB_TITLES = listOf("DNS", "WHOIS")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DnsWhoisScreen(viewModel: DnsViewModel = hiltViewModel()) {
    val dnsResults by viewModel.dnsResults.collectAsState()
    val whoisInfo by viewModel.whoisInfo.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var domain by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDnsServer by remember { mutableIntStateOf(0) }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = domain,
                onValueChange = { domain = it },
                label = { Text(stringResource(R.string.label_domain), color = TextSecondary) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = TextSecondary,
                    cursorColor = Primary
                )
            )
            Button(
                onClick = {
                    val d = domain.trim()
                    if (d.isNotEmpty()) {
                        if (selectedTab == 0) {
                            viewModel.lookupDns(d, DNS_SERVERS[selectedDnsServer].ip)
                        } else {
                            viewModel.lookupWhois(d)
                        }
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.btn_look),
                    color = Background,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Loading indicator
        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Primary,
                trackColor = Card
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Error display
        error?.let { errMsg ->
            Text(
                text = errMsg,
                color = Error,
                fontSize = 13.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }

        // Tab row
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Card,
            contentColor = Primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = Primary
                )
            }
        ) {
            TAB_TITLES.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTab == index) Primary else TextSecondary,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Tab content
        when (selectedTab) {
            0 -> DnsTab(
                dnsResults = dnsResults,
                selectedDnsServer = selectedDnsServer,
                onServerSelected = { selectedDnsServer = it }
            )
            1 -> WhoisTab(
                whoisInfo = whoisInfo,
                context = context
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DnsTab(
    dnsResults: Map<String, List<DnsRecord>>,
    selectedDnsServer: Int,
    onServerSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // DNS server selector chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_server),
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.width(50.dp)
            )
            DNS_SERVERS.forEachIndexed { index, server ->
                FilterChip(
                    selected = selectedDnsServer == index,
                    onClick = { onServerSelected(index) },
                    label = { Text(server.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary,
                        selectedLabelColor = Background,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = DNS_SERVERS[selectedDnsServer].ip,
            color = TextSecondary,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(start = 56.dp, bottom = 8.dp)
        )

        if (dnsResults.isEmpty()) {
            Text(
                text = stringResource(R.string.dns_hint),
                color = TextSecondary,
                fontSize = 13.sp
            )
        } else {
            dnsResults.forEach { (type, records) ->
                DnsRecordCard(type = type, records = records)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DnsRecordCard(type: String, records: List<DnsRecord>) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = type,
                color = Primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(6.dp))
            records.forEach { record ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = record.value,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TTL ${record.ttl}s",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun WhoisTab(whoisInfo: WhoisInfo?, context: Context) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        if (whoisInfo == null) {
            Text(
                text = stringResource(R.string.whois_hint),
                color = TextSecondary,
                fontSize = 13.sp
            )
            return@Column
        }

        // Domain info card
        WhoisSectionCard(title = stringResource(R.string.whois_domain_info)) {
            WhoisRow(stringResource(R.string.whois_registrar), whoisInfo.registrar)
            WhoisRow(stringResource(R.string.whois_created), whoisInfo.created)
            WhoisRow(stringResource(R.string.whois_expires), whoisInfo.expires)
            WhoisRow(stringResource(R.string.whois_updated), whoisInfo.updated)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Registrant card
        WhoisSectionCard(title = stringResource(R.string.whois_registrant)) {
            WhoisRow(stringResource(R.string.whois_organization), whoisInfo.registrantOrg)
            WhoisRow(stringResource(R.string.whois_country), whoisInfo.registrantCountry)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Name servers card
        if (whoisInfo.nameServers.isNotEmpty()) {
            WhoisSectionCard(title = stringResource(R.string.whois_name_servers)) {
                whoisInfo.nameServers.forEach { ns ->
                    Text(
                        text = ns,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Copy raw button
        Button(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("WHOIS Raw", whoisInfo.rawText)
                clipboard.setPrimaryClip(clip)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Card),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.btn_copy_raw),
                color = Primary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun WhoisSectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                color = Primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun WhoisRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.width(90.dp)
        )
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
