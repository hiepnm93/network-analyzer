package com.networkanalyzer.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.networkanalyzer.ui.about.AboutScreen
import com.networkanalyzer.ui.dns.DnsWhoisScreen
import com.networkanalyzer.ui.ping.PingScreen
import com.networkanalyzer.ui.portscan.PortScanScreen
import com.networkanalyzer.ui.scanner.ScannerScreen
import com.networkanalyzer.ui.settings.SettingsScreen
import com.networkanalyzer.ui.speedtest.SpeedTestScreen
import com.networkanalyzer.ui.traceroute.TracerouteScreen
import com.networkanalyzer.ui.wifi.WifiSignalScreen
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.TextPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Scanner.route
    val currentScreen = Screen.entries.find { it.route == currentRoute } ?: Screen.Scanner

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                currentScreen = currentScreen,
                onScreenSelected = { screen ->
                    scope.launch { drawerState.close() }
                    navController.navigate(screen.route) {
                        popUpTo(Screen.Scanner.route) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) {
        Scaffold(
            containerColor = Background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = currentScreen.title,
                            color = TextPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Open menu",
                                tint = Primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Background
                    )
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Scanner.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                Screen.entries.forEach { screen ->
                    composable(screen.route) {
                        when (screen) {
                            Screen.Scanner -> ScannerScreen()
                            Screen.Ping -> PingScreen()
                            Screen.Traceroute -> TracerouteScreen()
                            Screen.DnsWhois -> DnsWhoisScreen()
                            Screen.PortScan -> PortScanScreen()
                            Screen.SpeedTest -> SpeedTestScreen()
                            Screen.WifiSignal -> WifiSignalScreen()
                            Screen.Settings -> SettingsScreen()
                            Screen.About -> AboutScreen()
                            else -> PlaceholderScreen(screen.title)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = TextPrimary
        )
    }
}
