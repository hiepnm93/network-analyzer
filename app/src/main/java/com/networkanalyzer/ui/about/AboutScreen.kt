package com.networkanalyzer.ui.about

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Router
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.networkanalyzer.ui.theme.*

@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App identity
        Surface(
            color = Card,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Router,
                    contentDescription = "App icon",
                    tint = Primary,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = "Network Analyzer",
                    color = Primary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Version 1.0.0",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "A comprehensive network diagnostic toolkit for Android. " +
                           "Scan your local network, measure connection speed, trace routes, " +
                           "look up DNS records, analyze WiFi signal strength, and more — " +
                           "all from one app.",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        // Developer
        AboutCard(title = "Developer") {
            AboutRow(label = "Name", value = "Network Analyzer Team")
            AboutRow(label = "Contact", value = "support@networkanalyzer.app")
            AboutRow(label = "Website", value = "https://networkanalyzer.app")
        }

        // Open Source Licenses
        AboutCard(title = "Open Source Licenses") {
            LicenseRow(
                library = "OsmDroid",
                version = "6.1.x",
                license = "Apache 2.0",
                description = "OpenStreetMap tools for Android"
            )
            HorizontalDivider(color = Surface, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
            LicenseRow(
                library = "dnsjava",
                version = "3.x",
                license = "BSD 2-Clause",
                description = "DNS protocol implementation in Java"
            )
            HorizontalDivider(color = Surface, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
            LicenseRow(
                library = "OkHttp",
                version = "4.x",
                license = "Apache 2.0",
                description = "Efficient HTTP client by Square"
            )
            HorizontalDivider(color = Surface, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
            LicenseRow(
                library = "Jetpack Compose",
                version = "BOM 2024.x",
                license = "Apache 2.0",
                description = "Android's modern declarative UI toolkit"
            )
            HorizontalDivider(color = Surface, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
            LicenseRow(
                library = "Hilt",
                version = "2.x",
                license = "Apache 2.0",
                description = "Dependency injection framework for Android"
            )
            HorizontalDivider(color = Surface, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
            LicenseRow(
                library = "Room",
                version = "2.x",
                license = "Apache 2.0",
                description = "SQLite abstraction layer by Google"
            )
        }

        // Legal
        AboutCard(title = "Legal") {
            Text(
                text = "This app is provided as-is, without warranty of any kind. " +
                       "Network scanning features should only be used on networks you own " +
                       "or have explicit permission to test.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AboutCard(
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextSecondary, fontSize = 13.sp)
        Text(text = value, color = TextPrimary, fontSize = 13.sp)
    }
}

@Composable
private fun LicenseRow(
    library: String,
    version: String,
    license: String,
    description: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = library,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = license,
                color = Primary,
                fontSize = 11.sp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = description, color = TextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(text = version, color = TextSecondary, fontSize = 12.sp)
        }
    }
}
