# Network Analyzer Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build an all-in-one Android network analysis app with 7 features: LAN Scanner, Ping, Traceroute, DNS/Whois, Port Scanner, Speed Test, WiFi Signal Meter.

**Architecture:** Single-Activity MVVM with Navigation Drawer. Jetpack Compose UI with custom dark theme. Network engines run in coroutines, long tasks use Foreground Service. Hilt for DI. Room for speed test history. DataStore for preferences.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore, OkHttp, OSMDroid, dnsjava, Coroutines

**Spec:** `docs/design.md`

**Reference project:** `/home/ubuntu/qr-tools-app/` — follow same patterns for Gradle, theme, navigation, Room DB.

---

## File Structure

```
network-analyzer/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/networkanalyzer/
│       │   ├── NetworkAnalyzerApp.kt          (Application class, Hilt entry)
│       │   ├── MainActivity.kt                (Single activity)
│       │   ├── di/
│       │   │   └── AppModule.kt               (Hilt module: DB, DataStore, OkHttp)
│       │   ├── ui/
│       │   │   ├── theme/
│       │   │   │   ├── Color.kt
│       │   │   │   ├── Theme.kt
│       │   │   │   └── Type.kt
│       │   │   ├── navigation/
│       │   │   │   ├── Screen.kt              (Route enum)
│       │   │   │   ├── AppDrawer.kt           (Navigation drawer composable)
│       │   │   │   └── NavGraph.kt            (NavHost setup)
│       │   │   ├── components/
│       │   │   │   ├── GaugeSpeedometer.kt    (Canvas arc gauge)
│       │   │   │   ├── RealtimeChart.kt       (Line/bar chart composable)
│       │   │   │   └── ProgressCard.kt        (Scan progress card)
│       │   │   ├── scanner/
│       │   │   │   └── ScannerScreen.kt
│       │   │   ├── ping/
│       │   │   │   └── PingScreen.kt
│       │   │   ├── traceroute/
│       │   │   │   └── TracerouteScreen.kt
│       │   │   ├── dns/
│       │   │   │   └── DnsWhoisScreen.kt
│       │   │   ├── portscan/
│       │   │   │   └── PortScanScreen.kt
│       │   │   ├── speedtest/
│       │   │   │   └── SpeedTestScreen.kt
│       │   │   ├── wifi/
│       │   │   │   └── WifiSignalScreen.kt
│       │   │   ├── settings/
│       │   │   │   └── SettingsScreen.kt
│       │   │   └── about/
│       │   │       └── AboutScreen.kt
│       │   ├── network/
│       │   │   ├── LanScanner.kt              (Ping sweep + device discovery)
│       │   │   ├── PingEngine.kt              (Runtime.exec ping wrapper)
│       │   │   ├── TracerouteEngine.kt        (Runtime.exec traceroute wrapper)
│       │   │   ├── DnsResolver.kt             (dnsjava wrapper)
│       │   │   ├── WhoisClient.kt             (TCP whois lookup)
│       │   │   ├── PortScanner.kt             (TCP connect scan)
│       │   │   ├── SpeedTestEngine.kt         (LibreSpeed + Direct CDN)
│       │   │   └── WifiAnalyzer.kt            (WifiManager wrapper)
│       │   ├── data/
│       │   │   ├── db/
│       │   │   │   ├── AppDatabase.kt
│       │   │   │   ├── SpeedTestEntity.kt
│       │   │   │   └── SpeedTestDao.kt
│       │   │   └── preferences/
│       │   │       └── AppPreferences.kt      (DataStore wrapper)
│       │   ├── service/
│       │   │   └── NetworkTaskService.kt      (Foreground service)
│       │   ├── util/
│       │   │   ├── OuiDatabase.kt             (MAC vendor lookup)
│       │   │   ├── PortServiceMap.kt          (Port→service name)
│       │   │   └── IpGeolocator.kt            (GeoLite2/ip-api)
│       │   └── viewmodel/
│       │       ├── ScannerViewModel.kt
│       │       ├── PingViewModel.kt
│       │       ├── TracerouteViewModel.kt
│       │       ├── DnsViewModel.kt
│       │       ├── PortScanViewModel.kt
│       │       ├── SpeedTestViewModel.kt
│       │       ├── WifiViewModel.kt
│       │       └── SettingsViewModel.kt
│       └── res/
│           ├── values/
│           │   ├── strings.xml               (English)
│           │   └── colors.xml
│           ├── values-vi/
│           │   └── strings.xml               (Vietnamese)
│           ├── raw/
│           │   └── oui_database.txt
│           ├── drawable/
│           │   └── ic_launcher*.xml
│           └── mipmap-*/
├── build.gradle.kts                           (Root)
├── settings.gradle.kts
├── gradle.properties
└── gradle/
    └── libs.versions.toml                     (Version catalog)
```

---

## Task 1: Project Scaffold & Gradle Setup

**Files:**
- Create: `build.gradle.kts` (root)
- Create: `settings.gradle.kts`
- Create: `gradle.properties`
- Create: `gradle/libs.versions.toml`
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/networkanalyzer/NetworkAnalyzerApp.kt`
- Create: `app/src/main/java/com/networkanalyzer/MainActivity.kt`

- [ ] **Step 1: Initialize Gradle wrapper**

```bash
cd /home/ubuntu/network-analyzer
# Copy gradle wrapper from reference project
cp -r /home/ubuntu/qr-tools-app/gradle/wrapper ./gradle/
cp /home/ubuntu/qr-tools-app/gradlew ./
cp /home/ubuntu/qr-tools-app/gradlew.bat ./
chmod +x gradlew
```

- [ ] **Step 2: Create version catalog**

Create `gradle/libs.versions.toml`:
```toml
[versions]
agp = "8.2.2"
kotlin = "1.9.22"
ksp = "1.9.22-1.0.17"
composeBom = "2024.02.00"
coreKtx = "1.12.0"
lifecycle = "2.7.0"
activityCompose = "1.8.2"
navigationCompose = "2.7.7"
hilt = "2.50"
hiltNavigationCompose = "1.1.0"
room = "2.6.1"
datastore = "1.0.0"
okhttp = "4.12.0"
osmdroid = "6.1.18"
dnsjava = "3.5.3"
coroutines = "1.8.0"
junit = "4.13.2"
junitExt = "1.1.5"

[libraries]
core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
lifecycle-runtime = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
compose-material-icons = { group = "androidx.compose.material", name = "material-icons-extended" }
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
hilt-navigation-compose = { group = "androidx.hilt", name = "hilt-navigation-compose", version.ref = "hiltNavigationCompose" }
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
okhttp = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }
osmdroid = { group = "org.osmdroid", name = "osmdroid-android", version.ref = "osmdroid" }
dnsjava = { group = "dnsjava", name = "dnsjava", version.ref = "dnsjava" }
coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
junit = { group = "junit", name = "junit", version.ref = "junit" }
junit-ext = { group = "androidx.test.ext", name = "junit", version.ref = "junitExt" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
```

- [ ] **Step 3: Create root build.gradle.kts**

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
```

- [ ] **Step 4: Create settings.gradle.kts**

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "NetworkAnalyzer"
include(":app")
```

- [ ] **Step 5: Create gradle.properties**

```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

- [ ] **Step 6: Create app/build.gradle.kts**

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.networkanalyzer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.networkanalyzer"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("release") {
            storeFile = file("../release-keystore.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "networkanalyzer"
            keyAlias = "networkanalyzer"
            keyPassword = System.getenv("KEY_PASSWORD") ?: "networkanalyzer"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    // Core
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // DataStore
    implementation(libs.datastore.preferences)

    // Networking
    implementation(libs.okhttp)
    implementation(libs.dnsjava)
    implementation(libs.coroutines.android)

    // Map
    implementation(libs.osmdroid)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.junit.ext)
    debugImplementation(libs.compose.ui.tooling)
}
```

- [ ] **Step 7: Create AndroidManifest.xml**

Create `app/src/main/AndroidManifest.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
    <uses-permission android:name="android.permission.CHANGE_WIFI_STATE" />
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:name=".NetworkAnalyzerApp"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.NetworkAnalyzer"
        android:usesCleartextTraffic="true">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.NetworkAnalyzer">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service
            android:name=".service.NetworkTaskService"
            android:foregroundServiceType="specialUse"
            android:exported="false" />
    </application>
</manifest>
```

- [ ] **Step 8: Create Application class**

Create `app/src/main/java/com/networkanalyzer/NetworkAnalyzerApp.kt`:
```kotlin
package com.networkanalyzer

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NetworkAnalyzerApp : Application()
```

- [ ] **Step 9: Create minimal MainActivity**

Create `app/src/main/java/com/networkanalyzer/MainActivity.kt`:
```kotlin
package com.networkanalyzer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Text
import com.networkanalyzer.ui.theme.NetworkAnalyzerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetworkAnalyzerTheme {
                Text("Network Analyzer")
            }
        }
    }
}
```

- [ ] **Step 10: Create minimal resource files**

Create `app/src/main/res/values/strings.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Network Analyzer</string>
</resources>
```

Create `app/src/main/res/values/colors.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="background">#FF121212</color>
    <color name="surface">#FF1E1E1E</color>
    <color name="primary">#FF00E5FF</color>
</resources>
```

Create `app/src/main/res/values/themes.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.NetworkAnalyzer" parent="android:Theme.Material.NoActionBar">
        <item name="android:statusBarColor">@color/background</item>
        <item name="android:navigationBarColor">@color/background</item>
    </style>
</resources>
```

Create minimal launcher icon dirs and default icon (copy from reference or use placeholder).

- [ ] **Step 11: Generate signing keystore**

```bash
keytool -genkeypair -v -keystore /home/ubuntu/network-analyzer/release-keystore.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias networkanalyzer -storepass networkanalyzer -keypass networkanalyzer \
  -dname "CN=Network Analyzer, OU=Dev, O=NetworkAnalyzer, L=HN, ST=HN, C=VN"
```

- [ ] **Step 12: Verify build compiles**

```bash
cd /home/ubuntu/network-analyzer
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 13: Commit**

```bash
git init
git add -A
git commit -m "feat: initial project scaffold with Gradle, Hilt, Compose setup"
```

---

## Task 2: Theme & Navigation Drawer

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/ui/theme/Color.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/theme/Type.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/navigation/Screen.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/navigation/AppDrawer.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/navigation/NavGraph.kt`
- Modify: `app/src/main/java/com/networkanalyzer/MainActivity.kt`

- [ ] **Step 1: Create Color.kt**

```kotlin
package com.networkanalyzer.ui.theme

import androidx.compose.ui.graphics.Color

val Background = Color(0xFF121212)
val Surface = Color(0xFF1E1E1E)
val Card = Color(0xFF2A2A2A)
val Primary = Color(0xFF00E5FF)      // Cyan neon
val TextPrimary = Color(0xFFE0E0E0)
val TextSecondary = Color(0xFF9E9E9E)
val Success = Color(0xFF4CAF50)
val Error = Color(0xFFF44336)
val Warning = Color(0xFFFFC107)
```

- [ ] **Step 2: Create Type.kt**

```kotlin
package com.networkanalyzer.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        color = TextSecondary
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = Primary
    )
)
```

- [ ] **Step 3: Create Theme.kt**

```kotlin
package com.networkanalyzer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = Background,
    secondary = TextSecondary,
    background = Background,
    surface = Surface,
    surfaceVariant = Card,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = Error
)

@Composable
fun NetworkAnalyzerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
```

- [ ] **Step 4: Create Screen.kt**

```kotlin
package com.networkanalyzer.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

enum class Screen(
    val route: String,
    val title: String,
    val titleVi: String,
    val icon: ImageVector
) {
    Scanner("scanner", "LAN Scanner", "Qu\u00e9t m\u1ea1ng LAN", Icons.Filled.Router),
    Ping("ping", "Ping", "Ping", Icons.Filled.NetworkPing),
    Traceroute("traceroute", "Traceroute", "Traceroute", Icons.Filled.Timeline),
    DnsWhois("dns", "DNS / Whois", "DNS / Whois", Icons.Filled.Dns),
    PortScan("portscan", "Port Scanner", "Qu\u00e9t c\u1ed5ng", Icons.Filled.CellTower),
    SpeedTest("speedtest", "Speed Test", "Test t\u1ed1c \u0111\u1ed9", Icons.Filled.Speed),
    WifiSignal("wifi", "WiFi Signal", "T\u00edn hi\u1ec7u WiFi", Icons.Filled.Wifi),
    Settings("settings", "Settings", "C\u00e0i \u0111\u1eb7t", Icons.Filled.Settings),
    About("about", "About", "Gi\u1edbi thi\u1ec7u", Icons.Filled.Info);

    companion object {
        val mainScreens = listOf(Scanner, Ping, Traceroute, DnsWhois, PortScan, SpeedTest, WifiSignal)
        val bottomScreens = listOf(Settings, About)
    }
}
```

- [ ] **Step 5: Create AppDrawer.kt**

```kotlin
package com.networkanalyzer.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.networkanalyzer.ui.theme.Background
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary

@Composable
fun AppDrawer(
    currentRoute: String?,
    onScreenSelected: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        drawerContainerColor = Background,
        modifier = modifier.width(280.dp)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Card)
                .padding(24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text(
                    text = "Network Analyzer",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "v1.0.0",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Main menu items
        Screen.mainScreens.forEach { screen ->
            DrawerItem(
                screen = screen,
                isSelected = currentRoute == screen.route,
                onClick = { onScreenSelected(screen) }
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = Card
        )

        // Bottom menu items
        Screen.bottomScreens.forEach { screen ->
            DrawerItem(
                screen = screen,
                isSelected = currentRoute == screen.route,
                onClick = { onScreenSelected(screen) }
            )
        }
    }
}

@Composable
private fun DrawerItem(
    screen: Screen,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = screen.icon,
                contentDescription = screen.title,
                tint = if (isSelected) Primary else TextSecondary
            )
        },
        label = {
            Text(
                text = screen.title,
                color = if (isSelected) Primary else TextPrimary
            )
        },
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = Card,
            unselectedContainerColor = Background
        )
    )
}
```

- [ ] **Step 6: Create NavGraph.kt**

```kotlin
package com.networkanalyzer.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    val currentScreen = Screen.entries.find { it.route == currentRoute } ?: Screen.Scanner

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                currentRoute = currentRoute,
                onScreenSelected = { screen ->
                    scope.launch { drawerState.close() }
                    navController.navigate(screen.route) {
                        popUpTo(Screen.Scanner.route) { saveState = true }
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
                    title = { Text(currentScreen.title, color = TextPrimary) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = Primary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Background)
                )
            }
        ) { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = Screen.Scanner.route,
                modifier = Modifier.padding(paddingValues)
            ) {
                Screen.entries.forEach { screen ->
                    composable(screen.route) {
                        // Placeholder screens — replaced in later tasks
                        PlaceholderScreen(screen.title)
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
        Text(text = title, style = MaterialTheme.typography.headlineLarge)
    }
}
```

- [ ] **Step 7: Update MainActivity to use NavGraph**

```kotlin
package com.networkanalyzer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.networkanalyzer.ui.navigation.AppNavGraph
import com.networkanalyzer.ui.theme.NetworkAnalyzerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetworkAnalyzerTheme {
                AppNavGraph()
            }
        }
    }
}
```

- [ ] **Step 8: Build and verify**

```bash
cd /home/ubuntu/network-analyzer
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 9: Commit**

```bash
git add -A
git commit -m "feat: add dark theme, navigation drawer, and screen routing"
```

---

## Task 3: Hilt DI Module & Data Layer

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/di/AppModule.kt`
- Create: `app/src/main/java/com/networkanalyzer/data/db/SpeedTestEntity.kt`
- Create: `app/src/main/java/com/networkanalyzer/data/db/SpeedTestDao.kt`
- Create: `app/src/main/java/com/networkanalyzer/data/db/AppDatabase.kt`
- Create: `app/src/main/java/com/networkanalyzer/data/preferences/AppPreferences.kt`

- [ ] **Step 1: Create SpeedTestEntity**

```kotlin
package com.networkanalyzer.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "speed_tests")
data class SpeedTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double,
    val method: String,    // "librespeed" or "direct"
    val timestamp: Long = System.currentTimeMillis()
)
```

- [ ] **Step 2: Create SpeedTestDao**

```kotlin
package com.networkanalyzer.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeedTestDao {
    @Query("SELECT * FROM speed_tests ORDER BY timestamp DESC")
    fun getAll(): Flow<List<SpeedTestEntity>>

    @Insert
    suspend fun insert(entity: SpeedTestEntity)

    @Query("DELETE FROM speed_tests")
    suspend fun deleteAll()
}
```

- [ ] **Step 3: Create AppDatabase**

```kotlin
package com.networkanalyzer.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [SpeedTestEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun speedTestDao(): SpeedTestDao
}
```

- [ ] **Step 4: Create AppPreferences**

```kotlin
package com.networkanalyzer.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class AppPreferences @Inject constructor(private val context: Context) {

    companion object {
        val DNS_SERVER = stringPreferencesKey("dns_server")
        val SCAN_TYPE = stringPreferencesKey("scan_type")
        val SPEED_METHOD = stringPreferencesKey("speed_method")
        val LANGUAGE = stringPreferencesKey("language")
    }

    val dnsServer: Flow<String> = context.dataStore.data.map { it[DNS_SERVER] ?: "8.8.8.8" }
    val scanType: Flow<String> = context.dataStore.data.map { it[SCAN_TYPE] ?: "common" }
    val speedMethod: Flow<String> = context.dataStore.data.map { it[SPEED_METHOD] ?: "direct" }
    val language: Flow<String> = context.dataStore.data.map { it[LANGUAGE] ?: "system" }

    suspend fun setDnsServer(value: String) { context.dataStore.edit { it[DNS_SERVER] = value } }
    suspend fun setScanType(value: String) { context.dataStore.edit { it[SCAN_TYPE] = value } }
    suspend fun setSpeedMethod(value: String) { context.dataStore.edit { it[SPEED_METHOD] = value } }
    suspend fun setLanguage(value: String) { context.dataStore.edit { it[LANGUAGE] = value } }
}
```

- [ ] **Step 5: Create AppModule**

```kotlin
package com.networkanalyzer.di

import android.content.Context
import androidx.room.Room
import com.networkanalyzer.data.db.AppDatabase
import com.networkanalyzer.data.db.SpeedTestDao
import com.networkanalyzer.data.preferences.AppPreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "network_analyzer.db")
            .build()
    }

    @Provides
    fun provideSpeedTestDao(db: AppDatabase): SpeedTestDao = db.speedTestDao()

    @Provides
    @Singleton
    fun provideAppPreferences(@ApplicationContext context: Context): AppPreferences {
        return AppPreferences(context)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
```

- [ ] **Step 6: Build and verify**

```bash
cd /home/ubuntu/network-analyzer
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "feat: add Hilt DI, Room database, DataStore preferences"
```

---

## Task 4: Utility Classes (OUI, Port Map, Geolocation)

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/util/OuiDatabase.kt`
- Create: `app/src/main/java/com/networkanalyzer/util/PortServiceMap.kt`
- Create: `app/src/main/java/com/networkanalyzer/util/IpGeolocator.kt`
- Create: `app/src/main/res/raw/oui_database.txt`

- [ ] **Step 1: Create OUI database file**

Download a condensed OUI database (MAC vendor prefixes) and save to `app/src/main/res/raw/oui_database.txt`. Format: `AABBCC=Vendor Name` (one per line, first 3 bytes of MAC).

```bash
# Create a minimal OUI database with common vendors
cat > app/src/main/res/raw/oui_database.txt << 'OUIEOF'
000C29=VMware
001A2B=Ayecom Technology
00E04C=Realtek
001122=Cimsys
2C3361=Apple
3C5AB4=Google
48D705=Amazon
5C5188=Motorola
6C72E7=Samsung
7483C7=Xiaomi
8C8590=Apple
A4C494=Intel
B4A9FC=TP-Link
C869CD=Cisco
D8BB2C=Dell
E8DE27=TP-Link
F0B429=Xiaomi
001E58=D-Link
0050F2=Microsoft
18AF8F=Apple
2CC5D3=LG
3C7C3F=ASUSTek
60D819=Hon Hai/Foxconn
78E103=Amazon
8C85C1=Samsung
9CFC01=Huawei
AC84C6=TP-Link
B827EB=Raspberry Pi
DC4F22=Espressif
F4F5E8=Google
OUIEOF
```

- [ ] **Step 2: Create OuiDatabase.kt**

```kotlin
package com.networkanalyzer.util

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OuiDatabase @Inject constructor(@ApplicationContext private val context: Context) {

    private val vendors: Map<String, String> by lazy {
        val map = mutableMapOf<String, String>()
        context.resources.openRawResource(
            context.resources.getIdentifier("oui_database", "raw", context.packageName)
        ).bufferedReader().useLines { lines ->
            lines.forEach { line ->
                val parts = line.split("=", limit = 2)
                if (parts.size == 2) {
                    map[parts[0].uppercase()] = parts[1]
                }
            }
        }
        map
    }

    fun lookup(mac: String): String? {
        val prefix = mac.replace(":", "").replace("-", "").take(6).uppercase()
        return vendors[prefix]
    }
}
```

- [ ] **Step 3: Create PortServiceMap.kt**

```kotlin
package com.networkanalyzer.util

object PortServiceMap {

    private val services = mapOf(
        7 to "Echo", 20 to "FTP-Data", 21 to "FTP", 22 to "SSH", 23 to "Telnet",
        25 to "SMTP", 53 to "DNS", 67 to "DHCP", 68 to "DHCP", 69 to "TFTP",
        80 to "HTTP", 110 to "POP3", 119 to "NNTP", 123 to "NTP", 135 to "MSRPC",
        137 to "NetBIOS", 138 to "NetBIOS", 139 to "NetBIOS", 143 to "IMAP",
        161 to "SNMP", 162 to "SNMP-Trap", 389 to "LDAP", 443 to "HTTPS",
        445 to "SMB", 465 to "SMTPS", 514 to "Syslog", 515 to "LPD",
        587 to "Submission", 631 to "IPP", 636 to "LDAPS", 993 to "IMAPS",
        995 to "POP3S", 1080 to "SOCKS", 1433 to "MSSQL", 1434 to "MSSQL-Mon",
        1521 to "Oracle", 1723 to "PPTP", 1883 to "MQTT", 2049 to "NFS",
        3306 to "MySQL", 3389 to "RDP", 5060 to "SIP", 5432 to "PostgreSQL",
        5672 to "AMQP", 5900 to "VNC", 6379 to "Redis", 8080 to "HTTP-Alt",
        8443 to "HTTPS-Alt", 8883 to "MQTT-TLS", 9090 to "Prometheus",
        9200 to "Elasticsearch", 11211 to "Memcached", 27017 to "MongoDB"
    )

    val commonPorts = listOf(
        21, 22, 23, 25, 53, 80, 110, 111, 135, 139, 143, 443, 445, 465,
        587, 993, 995, 1433, 1521, 1723, 3306, 3389, 5432, 5900, 8080,
        8443, 9090, 9200, 27017, 5000, 5001, 8000, 8008, 8081, 8888,
        10000, 49152, 49153, 49154, 1080, 1883, 2049, 2181, 4443, 5060,
        5672, 6379, 6443, 7001, 7002, 8082, 8083, 8084, 8085, 8086,
        8087, 8088, 8089, 8090, 8091, 8180, 8181, 8443, 8880, 8888,
        9000, 9001, 9042, 9043, 9080, 9090, 9091, 9200, 9300, 9443,
        11211, 15672, 27017, 27018, 28017, 50000, 50070, 61616
    ).distinct().sorted()

    fun getServiceName(port: Int): String = services[port] ?: "Unknown"
}
```

- [ ] **Step 4: Create IpGeolocator.kt**

```kotlin
package com.networkanalyzer.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class GeoLocation(
    val ip: String,
    val country: String,
    val city: String,
    val lat: Double,
    val lon: Double,
    val isp: String,
    val asNumber: String
)

@Singleton
class IpGeolocator @Inject constructor(private val httpClient: OkHttpClient) {

    private val cache = LinkedHashMap<String, GeoLocation>(100, 0.75f, true)

    suspend fun locate(ip: String): GeoLocation? {
        cache[ip]?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("http://ip-api.com/json/$ip?fields=status,country,city,lat,lon,isp,as")
                    .build()
                val response = httpClient.newCall(request).execute()
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                if (json.optString("status") != "success") return@withContext null

                val geo = GeoLocation(
                    ip = ip,
                    country = json.optString("country", ""),
                    city = json.optString("city", ""),
                    lat = json.optDouble("lat", 0.0),
                    lon = json.optDouble("lon", 0.0),
                    isp = json.optString("isp", ""),
                    asNumber = json.optString("as", "")
                )
                cache[ip] = geo
                geo
            } catch (e: Exception) {
                null
            }
        }
    }
}
```

- [ ] **Step 5: Build and verify**

```bash
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: add OUI database, port service map, IP geolocation utility"
```

---

## Task 5: Shared UI Components

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/ui/components/GaugeSpeedometer.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/components/RealtimeChart.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/components/ProgressCard.kt`

- [ ] **Step 1: Create GaugeSpeedometer.kt**

```kotlin
package com.networkanalyzer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary
import kotlin.math.min

@Composable
fun GaugeSpeedometer(
    value: Double,
    maxValue: Double = 100.0,
    unit: String = "Mbps",
    modifier: Modifier = Modifier
) {
    val sweepAngle = (value / maxValue * 240f).toFloat().coerceIn(0f, 240f)

    Box(modifier = modifier.size(200.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(180.dp)) {
            val strokeWidth = 12.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

            // Background arc
            drawArc(
                color = Card,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Value arc
            drawArc(
                color = Primary,
                startAngle = 150f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format("%.1f", value),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(text = unit, fontSize = 14.sp, color = TextSecondary)
        }
    }
}
```

- [ ] **Step 2: Create RealtimeChart.kt**

```kotlin
package com.networkanalyzer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Primary

@Composable
fun RealtimeLineChart(
    data: List<Float>,
    maxValue: Float = data.maxOrNull() ?: 1f,
    lineColor: Color = Primary,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        if (data.size < 2) return@Canvas

        val width = size.width
        val height = size.height
        val maxVal = if (maxValue <= 0f) 1f else maxValue

        // Grid lines
        for (i in 0..4) {
            val y = height * i / 4
            drawLine(Card, Offset(0f, y), Offset(width, y), strokeWidth = 1f)
        }

        // Data line
        val path = Path()
        val stepX = width / (data.size - 1)

        data.forEachIndexed { index, value ->
            val x = index * stepX
            val y = height - (value / maxVal * height).coerceIn(0f, height)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
fun RealtimeBarChart(
    data: List<Float>,
    maxValue: Float = data.maxOrNull() ?: 1f,
    barColor: Color = Primary,
    errorColor: Color = Color(0xFFF44336),
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        if (data.isEmpty()) return@Canvas

        val width = size.width
        val height = size.height
        val maxVal = if (maxValue <= 0f) 1f else maxValue
        val barWidth = (width / data.size).coerceAtMost(12f)
        val gap = 2f

        data.forEachIndexed { index, value ->
            val barHeight = if (value < 0) height * 0.1f // timeout indicator
                else (value / maxVal * height).coerceIn(2f, height)
            val x = index * (barWidth + gap)
            val y = height - barHeight
            val color = if (value < 0) errorColor else barColor

            drawRect(color, Offset(x, y), androidx.compose.ui.geometry.Size(barWidth, barHeight))
        }
    }
}
```

- [ ] **Step 3: Create ProgressCard.kt**

```kotlin
package com.networkanalyzer.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.networkanalyzer.ui.theme.Card
import com.networkanalyzer.ui.theme.Primary
import com.networkanalyzer.ui.theme.TextPrimary
import com.networkanalyzer.ui.theme.TextSecondary

@Composable
fun ProgressCard(
    progress: Float,     // 0.0 to 1.0
    current: Int,
    total: Int,
    statusText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Card
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = Primary,
                trackColor = Primary.copy(alpha = 0.2f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(statusText, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                Text(
                    "${(progress * 100).toInt()}% ($current/$total)",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
```

- [ ] **Step 4: Build and verify**

```bash
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: add shared UI components - gauge, charts, progress card"
```

---

## Task 6: Ping Engine & Screen

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/network/PingEngine.kt`
- Create: `app/src/main/java/com/networkanalyzer/viewmodel/PingViewModel.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/ping/PingScreen.kt`
- Modify: `app/src/main/java/com/networkanalyzer/ui/navigation/NavGraph.kt`

- [ ] **Step 1: Create PingEngine.kt**

```kotlin
package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

data class PingResult(
    val sequence: Int,
    val bytes: Int,
    val host: String,
    val ttl: Int,
    val timeMs: Double,
    val isTimeout: Boolean = false
)

data class PingStats(
    val sent: Int = 0,
    val received: Int = 0,
    val lost: Int = 0,
    val minMs: Double = 0.0,
    val avgMs: Double = 0.0,
    val maxMs: Double = 0.0,
    val jitterMs: Double = 0.0
)

class PingEngine @Inject constructor() {

    fun ping(host: String, count: Int = -1, packetSize: Int = 64): Flow<PingResult> = flow {
        val countArg = if (count > 0) "-c $count" else ""
        val cmd = "ping $countArg -s $packetSize $host"
        val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))

        try {
            val reader = process.inputStream.bufferedReader()
            var seq = 0
            reader.forEachLine { line ->
                if (!coroutineContext.isActive) {
                    process.destroy()
                    return@forEachLine
                }
                parsePingLine(line, ++seq)?.let { emit(it) }
            }
        } finally {
            process.destroy()
        }
    }.flowOn(Dispatchers.IO)

    private fun parsePingLine(line: String, seq: Int): PingResult? {
        // Match: "64 bytes from 8.8.8.8: icmp_seq=1 ttl=117 time=12.3 ms"
        val pattern = Regex("""(\d+) bytes from ([^:]+).*icmp_seq=(\d+).*ttl=(\d+).*time=([\d.]+)""")
        val match = pattern.find(line)
        if (match != null) {
            val (bytes, host, icmpSeq, ttl, time) = match.destructured
            return PingResult(
                sequence = icmpSeq.toInt(),
                bytes = bytes.toInt(),
                host = host.trim(),
                ttl = ttl.toInt(),
                timeMs = time.toDouble()
            )
        }

        // Timeout detection
        if (line.contains("Request timeout") || line.contains("100% packet loss")) {
            return PingResult(seq, 0, "", 0, -1.0, isTimeout = true)
        }

        return null
    }

    fun calculateStats(results: List<PingResult>): PingStats {
        val successful = results.filter { !it.isTimeout }
        val times = successful.map { it.timeMs }
        val avgTime = if (times.isNotEmpty()) times.average() else 0.0
        val jitter = if (times.size > 1) {
            times.zipWithNext().map { (a, b) -> kotlin.math.abs(a - b) }.average()
        } else 0.0

        return PingStats(
            sent = results.size,
            received = successful.size,
            lost = results.size - successful.size,
            minMs = times.minOrNull() ?: 0.0,
            avgMs = avgTime,
            maxMs = times.maxOrNull() ?: 0.0,
            jitterMs = jitter
        )
    }
}
```

- [ ] **Step 2: Create PingViewModel.kt**

```kotlin
package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.PingEngine
import com.networkanalyzer.network.PingResult
import com.networkanalyzer.network.PingStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PingViewModel @Inject constructor(
    private val pingEngine: PingEngine
) : ViewModel() {

    private val _results = MutableStateFlow<List<PingResult>>(emptyList())
    val results: StateFlow<List<PingResult>> = _results

    private val _stats = MutableStateFlow(PingStats())
    val stats: StateFlow<PingStats> = _stats

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private var pingJob: Job? = null

    fun startPing(host: String, count: Int = -1, packetSize: Int = 64) {
        stopPing()
        _results.value = emptyList()
        _stats.value = PingStats()
        _isRunning.value = true

        pingJob = viewModelScope.launch {
            pingEngine.ping(host, count, packetSize).collect { result ->
                val updated = _results.value + result
                _results.value = updated
                _stats.value = pingEngine.calculateStats(updated)
            }
            _isRunning.value = false
        }
    }

    fun stopPing() {
        pingJob?.cancel()
        pingJob = null
        _isRunning.value = false
    }

    override fun onCleared() {
        stopPing()
        super.onCleared()
    }
}
```

- [ ] **Step 3: Create PingScreen.kt**

```kotlin
package com.networkanalyzer.ui.ping

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.ui.components.RealtimeBarChart
import com.networkanalyzer.ui.theme.*
import com.networkanalyzer.viewmodel.PingViewModel

@Composable
fun PingScreen(viewModel: PingViewModel = hiltViewModel()) {
    var host by remember { mutableStateOf("google.com") }
    var selectedCount by remember { mutableStateOf(-1) }
    var selectedSize by remember { mutableStateOf(64) }

    val results by viewModel.results.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(results.size) {
        if (results.isNotEmpty()) listState.animateScrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Input
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Host / IP") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = Primary,
                        unfocusedLabelColor = TextSecondary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        if (!isRunning) viewModel.startPing(host, selectedCount, selectedSize)
                    })
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (isRunning) viewModel.stopPing()
                        else viewModel.startPing(host, selectedCount, selectedSize)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) Error else Primary)
                ) {
                    Text(if (isRunning) "STOP" else "GO")
                }
            }
        }

        // Options
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-1 to "\u221e", 10 to "10", 50 to "50", 100 to "100").forEach { (count, label) ->
                    FilterChip(
                        selected = selectedCount == count,
                        onClick = { selectedCount = count },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Primary.copy(alpha = 0.2f),
                            selectedLabelColor = Primary
                        )
                    )
                }
            }
        }

        // Stats
        if (results.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(8.dp), color = Card) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (isRunning) {
                                Text("\u25cf LIVE", color = Success, fontSize = 14.sp)
                            }
                            Text("Sent: ${stats.sent}  Lost: ${stats.lost}", color = TextSecondary, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        RealtimeBarChart(
                            data = results.takeLast(50).map {
                                if (it.isTimeout) -1f else it.timeMs.toFloat()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatItem("min", "${String.format("%.1f", stats.minMs)}ms")
                            StatItem("avg", "${String.format("%.1f", stats.avgMs)}ms")
                            StatItem("max", "${String.format("%.1f", stats.maxMs)}ms")
                            StatItem("jitter", "${String.format("%.1f", stats.jitterMs)}ms")
                            StatItem("loss", "${if (stats.sent > 0) stats.lost * 100 / stats.sent else 0}%")
                        }
                    }
                }
            }
        }

        // Results log (newest first)
        items(results.reversed()) { result ->
            Surface(shape = RoundedCornerShape(4.dp), color = Card.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("#${result.sequence}", color = TextSecondary, fontSize = 12.sp)
                    Text("${result.bytes}B", color = TextSecondary, fontSize = 12.sp)
                    Text(result.host, color = TextPrimary, fontSize = 12.sp)
                    if (result.isTimeout) {
                        Text("\u2605 timeout", color = Error, fontSize = 12.sp)
                    } else {
                        Text("${String.format("%.1f", result.timeMs)}ms", color = Primary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = TextPrimary, fontSize = 14.sp)
        Text(label, color = TextSecondary, fontSize = 10.sp)
    }
}
```

- [ ] **Step 4: Wire PingScreen into NavGraph**

In `NavGraph.kt`, replace the placeholder for Ping route:
```kotlin
// Add import
import com.networkanalyzer.ui.ping.PingScreen

// In NavHost, replace:
composable(Screen.Ping.route) { PingScreen() }
```

Keep other routes as PlaceholderScreen for now.

- [ ] **Step 5: Build and verify**

```bash
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: implement Ping engine and screen with realtime chart"
```

---

## Task 7: LAN Scanner Engine & Screen

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/network/LanScanner.kt`
- Create: `app/src/main/java/com/networkanalyzer/viewmodel/ScannerViewModel.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/scanner/ScannerScreen.kt`
- Modify: `NavGraph.kt` (wire ScannerScreen)

- [ ] **Step 1: Create LanScanner.kt**

```kotlin
package com.networkanalyzer.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.wifi.WifiManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.net.InetAddress
import java.net.NetworkInterface
import javax.inject.Inject
import javax.inject.Singleton

data class NetworkDevice(
    val ip: String,
    val hostname: String = "",
    val mac: String = "",
    val vendor: String = "",
    val isGateway: Boolean = false,
    val isPingable: Boolean = false,
    val hasHttp: Boolean = false,
    val hasUpnp: Boolean = false,
    val hasBonjour: Boolean = false,
    val hasIpv6: Boolean = false,
    val isScanning: Boolean = false
)

data class NetworkInfo(
    val interfaceName: String,
    val ssid: String,
    val subnet: String,
    val gatewayIp: String
)

@Singleton
class LanScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun getNetworkInterfaces(): List<NetworkInfo> {
        val results = mutableListOf<NetworkInfo>()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val wm = context.getSystemService(Context.WIFI_SERVICE) as WifiManager

        val network = cm.activeNetwork
        val linkProps = cm.getLinkProperties(network)
        val ssid = wm.connectionInfo?.ssid?.replace("\"", "") ?: ""

        linkProps?.let { lp ->
            val iface = lp.interfaceName ?: "wlan0"
            val addresses = lp.linkAddresses
            val ipv4 = addresses.firstOrNull { it.address.address.size == 4 }

            if (ipv4 != null) {
                val prefix = ipv4.prefixLength
                val gateway = lp.routes.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress ?: ""
                val subnet = "${ipv4.address.hostAddress}/$prefix"
                results.add(NetworkInfo(iface, ssid, subnet, gateway))
            }
        }
        return results
    }

    sealed class ScanEvent {
        data class Progress(val percent: Int, val currentIp: String) : ScanEvent()
        data class DeviceFound(val percent: Int, val device: NetworkDevice) : ScanEvent()
    }

    fun scan(networkInfo: NetworkInfo): Flow<ScanEvent> = flow {
        val parts = networkInfo.subnet.split("/")
        val baseIp = parts[0]
        val prefix = parts.getOrNull(1)?.toIntOrNull() ?: 24
        val ipParts = baseIp.split(".")
        val baseAddr = ipParts.take(3).joinToString(".")

        val totalHosts = (1 shl (32 - prefix)) - 2
        val startHost = 1
        val endHost = startHost + totalHosts.coerceAtMost(254)

        val deferreds = mutableListOf<Pair<String, Deferred<NetworkDevice?>>>()

        coroutineScope {
            for (i in startHost until endHost) {
                val ip = "$baseAddr.$i"
                val deferred = async(Dispatchers.IO) {
                    try {
                        val addr = InetAddress.getByName(ip)
                        if (addr.isReachable(1000)) {
                            val hostname = try { addr.canonicalHostName } catch (e: Exception) { "" }
                            val isGateway = ip == networkInfo.gatewayIp
                            val hasHttp = checkHttp(ip)

                            NetworkDevice(
                                ip = ip,
                                hostname = if (hostname != ip) hostname else "",
                                isGateway = isGateway,
                                isPingable = true,
                                hasHttp = hasHttp
                            )
                        } else null
                    } catch (e: Exception) { null }
                }
                deferreds.add(ip to deferred)
            }

            // Collect all results, emitting progress and devices
            deferreds.forEachIndexed { index, (ip, deferred) ->
                val percent = (index + 1) * 100 / deferreds.size
                emit(ScanEvent.Progress(percent, ip))
                val device = deferred.await()
                if (device != null) {
                    emit(ScanEvent.DeviceFound(percent, device))
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun checkHttp(ip: String): Boolean {
        return try {
            val socket = java.net.Socket()
            socket.connect(java.net.InetSocketAddress(ip, 80), 500)
            socket.close()
            true
        } catch (e: Exception) { false }
    }
}
```

Note: The scan function emits `Pair<progressPercent, NetworkDevice>`. The ViewModel collects and updates state accordingly.

- [ ] **Step 2: Create ScannerViewModel.kt**

```kotlin
package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.LanScanner
import com.networkanalyzer.network.NetworkDevice
import com.networkanalyzer.network.NetworkInfo
import com.networkanalyzer.util.OuiDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val lanScanner: LanScanner,
    private val ouiDatabase: OuiDatabase
) : ViewModel() {

    private val _networks = MutableStateFlow<List<NetworkInfo>>(emptyList())
    val networks: StateFlow<List<NetworkInfo>> = _networks

    private val _devices = MutableStateFlow<List<NetworkDevice>>(emptyList())
    val devices: StateFlow<List<NetworkDevice>> = _devices

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    private val _statusText = MutableStateFlow("")
    val statusText: StateFlow<String> = _statusText

    private var scanJob: Job? = null

    init {
        loadNetworkInterfaces()
    }

    fun loadNetworkInterfaces() {
        _networks.value = lanScanner.getNetworkInterfaces()
    }

    fun startScan(networkInfo: NetworkInfo) {
        scanJob?.cancel()
        _devices.value = emptyList()
        _progress.value = 0
        _isScanning.value = true

        scanJob = viewModelScope.launch {
            lanScanner.scan(networkInfo).collect { event ->
                when (event) {
                    is LanScanner.ScanEvent.Progress -> {
                        _progress.value = event.percent
                        _statusText.value = "Scanning ${event.currentIp}..."
                    }
                    is LanScanner.ScanEvent.DeviceFound -> {
                        _progress.value = event.percent
                        val enriched = event.device.copy(
                            vendor = ouiDatabase.lookup(event.device.mac) ?: ""
                        )
                        _devices.value = _devices.value + enriched
                    }
                }
            }
            _isScanning.value = false
            _statusText.value = "Scan complete"
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        _isScanning.value = false
    }
}
```

- [ ] **Step 3: Create ScannerScreen.kt**

```kotlin
package com.networkanalyzer.ui.scanner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.ui.components.ProgressCard
import com.networkanalyzer.ui.theme.*
import com.networkanalyzer.viewmodel.ScannerViewModel

@Composable
fun ScannerScreen(viewModel: ScannerViewModel = hiltViewModel()) {
    val networks by viewModel.networks.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val statusText by viewModel.statusText.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Network info
        item {
            if (networks.isNotEmpty()) {
                val net = networks.first()
                Surface(shape = RoundedCornerShape(8.dp), color = Card) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Interface: ${net.interfaceName}", color = TextSecondary, fontSize = 14.sp)
                        Text("Network: ${net.ssid}", color = TextPrimary, fontSize = 16.sp)
                        Text("Subnet: ${net.subnet}", color = TextSecondary, fontSize = 14.sp)
                    }
                }
            }
        }

        // Scan button
        item {
            Button(
                onClick = {
                    if (isScanning) viewModel.stopScan()
                    else networks.firstOrNull()?.let { viewModel.startScan(it) }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isScanning) Error else Primary
                )
            ) {
                Text(if (isScanning) "STOP SCAN" else "SCAN NETWORK")
            }
        }

        // Progress
        if (isScanning) {
            item {
                ProgressCard(
                    progress = progress / 100f,
                    current = progress,
                    total = 100,
                    statusText = statusText
                )
            }
        }

        // Legend
        item {
            Surface(shape = RoundedCornerShape(8.dp), color = Card) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text("LEGEND:", color = TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LegendItem("\uD83D\uDFE2", "Gateway")
                        LegendItem("\uD83C\uDF10", "Website")
                        LegendItem("\uD83D\uDCE1", "UPnP")
                        LegendItem("\uD83C\uDFD3", "Pingable")
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LegendItem("\uD83D\uDD0D", "Scanning")
                        LegendItem("\uD83C\uDF4E", "Bonjour")
                        LegendItem("\uD83D\uDD37", "IPv6")
                    }
                }
            }
        }

        // Device count
        if (devices.isNotEmpty()) {
            item {
                Text("Found: ${devices.size} devices", color = Primary, fontSize = 16.sp)
            }
        }

        // Device cards
        items(devices) { device ->
            Surface(shape = RoundedCornerShape(8.dp), color = Card) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(device.ip, color = TextPrimary, fontSize = 16.sp)
                    if (device.hostname.isNotEmpty()) {
                        Text(device.hostname, color = TextSecondary, fontSize = 14.sp)
                    }
                    if (device.mac.isNotEmpty()) {
                        Text("MAC: ${device.mac}", color = TextSecondary, fontSize = 12.sp)
                    }
                    if (device.vendor.isNotEmpty()) {
                        Text(device.vendor, color = TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (device.isGateway) Text("\uD83D\uDFE2", fontSize = 14.sp)
                        if (device.hasHttp) Text("\uD83C\uDF10", fontSize = 14.sp)
                        if (device.hasUpnp) Text("\uD83D\uDCE1", fontSize = 14.sp)
                        if (device.isPingable) Text("\uD83C\uDFD3", fontSize = 14.sp)
                        if (device.hasBonjour) Text("\uD83C\uDF4E", fontSize = 14.sp)
                        if (device.hasIpv6) Text("\uD83D\uDD37", fontSize = 14.sp)
                        if (device.isScanning) Text("\uD83D\uDD0D", fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(emoji: String, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(emoji, fontSize = 12.sp)
        Text(label, color = TextSecondary, fontSize = 11.sp)
    }
}
```

- [ ] **Step 4: Wire ScannerScreen into NavGraph**

```kotlin
import com.networkanalyzer.ui.scanner.ScannerScreen
// replace: composable(Screen.Scanner.route) { ScannerScreen() }
```

- [ ] **Step 5: Build and verify**

```bash
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: implement LAN Scanner with ping sweep and device discovery"
```

---

## Task 8: Traceroute Engine & Screen

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/network/TracerouteEngine.kt`
- Create: `app/src/main/java/com/networkanalyzer/viewmodel/TracerouteViewModel.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/traceroute/TracerouteScreen.kt`
- Modify: `NavGraph.kt`

- [ ] **Step 1: Create TracerouteEngine.kt**

```kotlin
package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

data class TracerouteHop(
    val hopNumber: Int,
    val ip: String,
    val hostname: String,
    val timeMs: Double,
    val isTimeout: Boolean = false
)

class TracerouteEngine @Inject constructor() {

    fun trace(host: String, maxHops: Int = 30, protocol: String = "ICMP"): Flow<TracerouteHop> = flow {
        val protocolFlag = when (protocol) {
            "UDP" -> "-U"
            "TCP" -> "-T"
            else -> "-I"  // ICMP
        }
        val cmd = "traceroute $protocolFlag -m $maxHops -n -w 2 $host"
        val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))

        try {
            process.inputStream.bufferedReader().forEachLine { line ->
                parseTracerouteLine(line)?.let { emit(it) }
            }
        } finally {
            process.destroy()
        }
    }.flowOn(Dispatchers.IO)

    private fun parseTracerouteLine(line: String): TracerouteHop? {
        val trimmed = line.trim()

        // Match: " 1  192.168.1.1  1.234 ms  1.456 ms  1.789 ms"
        val pattern = Regex("""^\s*(\d+)\s+(\S+)\s+([\d.]+)\s+ms""")
        val match = pattern.find(trimmed)
        if (match != null) {
            val (hop, ip, time) = match.destructured
            return TracerouteHop(
                hopNumber = hop.toInt(),
                ip = ip,
                hostname = ip,
                timeMs = time.toDouble()
            )
        }

        // Timeout: " 5  * * *"
        val timeoutPattern = Regex("""^\s*(\d+)\s+\*""")
        val timeoutMatch = timeoutPattern.find(trimmed)
        if (timeoutMatch != null) {
            return TracerouteHop(
                hopNumber = timeoutMatch.groupValues[1].toInt(),
                ip = "",
                hostname = "",
                timeMs = -1.0,
                isTimeout = true
            )
        }

        return null
    }
}
```

- [ ] **Step 2: Create TracerouteViewModel.kt**

```kotlin
package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.TracerouteEngine
import com.networkanalyzer.network.TracerouteHop
import com.networkanalyzer.util.GeoLocation
import com.networkanalyzer.util.IpGeolocator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TracerouteViewModel @Inject constructor(
    private val tracerouteEngine: TracerouteEngine,
    private val geolocator: IpGeolocator
) : ViewModel() {

    private val _hops = MutableStateFlow<List<TracerouteHop>>(emptyList())
    val hops: StateFlow<List<TracerouteHop>> = _hops

    private val _geoData = MutableStateFlow<Map<String, GeoLocation>>(emptyMap())
    val geoData: StateFlow<Map<String, GeoLocation>> = _geoData

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private val _maxHops = MutableStateFlow(30)
    val maxHops: StateFlow<Int> = _maxHops

    private var traceJob: Job? = null

    fun startTrace(host: String, maxHops: Int = 30) {
        traceJob?.cancel()
        _hops.value = emptyList()
        _geoData.value = emptyMap()
        _maxHops.value = maxHops
        _isRunning.value = true

        traceJob = viewModelScope.launch {
            tracerouteEngine.trace(host, maxHops).collect { hop ->
                _hops.value = _hops.value + hop

                // Fetch geolocation for non-timeout hops
                if (!hop.isTimeout && hop.ip.isNotEmpty()) {
                    launch {
                        geolocator.locate(hop.ip)?.let { geo ->
                            _geoData.value = _geoData.value + (hop.ip to geo)
                        }
                    }
                }
            }
            _isRunning.value = false
        }
    }

    fun stopTrace() {
        traceJob?.cancel()
        _isRunning.value = false
    }
}
```

- [ ] **Step 3: Create TracerouteScreen.kt**

```kotlin
package com.networkanalyzer.ui.traceroute

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.ui.theme.*
import com.networkanalyzer.viewmodel.TracerouteViewModel

@Composable
fun TracerouteScreen(viewModel: TracerouteViewModel = hiltViewModel()) {
    var host by remember { mutableStateOf("google.com") }
    var maxHops by remember { mutableStateOf(30) }

    val hops by viewModel.hops.collectAsState()
    val geoData by viewModel.geoData.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Input
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Host / IP") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        if (!isRunning) viewModel.startTrace(host, maxHops)
                    })
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (isRunning) viewModel.stopTrace()
                        else viewModel.startTrace(host, maxHops)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) Error else Primary
                    )
                ) {
                    Text(if (isRunning) "STOP" else "GO")
                }
            }
        }

        // Options
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Max hops:", color = TextSecondary, modifier = Modifier.align(Alignment.CenterVertically))
                listOf(30, 64).forEach { h ->
                    FilterChip(
                        selected = maxHops == h,
                        onClick = { maxHops = h },
                        label = { Text("$h") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Primary.copy(alpha = 0.2f),
                            selectedLabelColor = Primary
                        )
                    )
                }
            }
        }

        // Progress
        if (isRunning) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Primary,
                    trackColor = Card
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Hop ${hops.size} / $maxHops", color = TextSecondary, fontSize = 12.sp)
            }
        }

        // Hop table header
        if (hops.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("#", color = Primary, fontSize = 12.sp, modifier = Modifier.width(30.dp))
                    Text("IP", color = Primary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text("Location", color = Primary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text("ms", color = Primary, fontSize = 12.sp, modifier = Modifier.width(50.dp))
                }
                HorizontalDivider(color = Card)
            }
        }

        // Hop rows
        items(hops) { hop ->
            val geo = geoData[hop.ip]
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (hop.isTimeout) Error.copy(alpha = 0.1f) else Card.copy(alpha = 0.3f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${hop.hopNumber}", color = TextSecondary, fontSize = 13.sp, modifier = Modifier.width(30.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (hop.isTimeout) {
                            Text("\u2605 \u2605 \u2605", color = Error, fontSize = 13.sp)
                        } else {
                            Text(hop.ip, color = TextPrimary, fontSize = 13.sp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        if (geo != null) {
                            Text("${geo.city}, ${geo.country}", color = TextSecondary, fontSize = 11.sp)
                            Text(geo.isp, color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                    Text(
                        if (hop.isTimeout) "-" else "${String.format("%.1f", hop.timeMs)}",
                        color = if (hop.isTimeout) Error else Primary,
                        fontSize = 13.sp,
                        modifier = Modifier.width(50.dp)
                    )
                }
            }
        }
    }
}
```

- [ ] **Step 4: Wire into NavGraph**

```kotlin
import com.networkanalyzer.ui.traceroute.TracerouteScreen
composable(Screen.Traceroute.route) { TracerouteScreen() }
```

- [ ] **Step 5: Build and verify**

```bash
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: implement Traceroute with geolocation lookup"
```

---

## Task 9: DNS / Whois Engine & Screen

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/network/DnsResolver.kt`
- Create: `app/src/main/java/com/networkanalyzer/network/WhoisClient.kt`
- Create: `app/src/main/java/com/networkanalyzer/viewmodel/DnsViewModel.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/dns/DnsWhoisScreen.kt`
- Modify: `NavGraph.kt`

- [ ] **Step 1: Create DnsResolver.kt**

```kotlin
package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xbill.DNS.*
import javax.inject.Inject

data class DnsRecord(
    val type: String,
    val value: String,
    val ttl: Long
)

class DnsResolver @Inject constructor() {

    suspend fun resolve(domain: String, dnsServer: String = "8.8.8.8"): Map<String, List<DnsRecord>> =
        withContext(Dispatchers.IO) {
            val resolver = SimpleResolver(dnsServer)
            resolver.setTimeout(java.time.Duration.ofSeconds(5))
            val results = mutableMapOf<String, MutableList<DnsRecord>>()

            val types = mapOf(
                "A" to Type.A,
                "AAAA" to Type.AAAA,
                "MX" to Type.MX,
                "NS" to Type.NS,
                "CNAME" to Type.CNAME,
                "TXT" to Type.TXT,
                "SOA" to Type.SOA
            )

            for ((typeName, typeCode) in types) {
                try {
                    val lookup = Lookup(domain, typeCode)
                    lookup.setResolver(resolver)
                    val records = lookup.run()
                    records?.forEach { record ->
                        val value = record.rdataToString()
                        results.getOrPut(typeName) { mutableListOf() }
                            .add(DnsRecord(typeName, value, record.ttl))
                    }
                } catch (_: Exception) { }
            }
            results
        }
}
```

- [ ] **Step 2: Create WhoisClient.kt**

```kotlin
package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket
import javax.inject.Inject

data class WhoisInfo(
    val registrar: String = "",
    val created: String = "",
    val expires: String = "",
    val updated: String = "",
    val registrantOrg: String = "",
    val registrantCountry: String = "",
    val nameServers: List<String> = emptyList(),
    val rawText: String = ""
)

class WhoisClient @Inject constructor() {

    suspend fun lookup(domain: String): WhoisInfo = withContext(Dispatchers.IO) {
        val whoisServer = getWhoisServer(domain)
        val raw = queryWhois(whoisServer, domain)
        parseWhois(raw)
    }

    private fun getWhoisServer(domain: String): String {
        val tld = domain.substringAfterLast(".")
        return when (tld) {
            "com", "net" -> "whois.verisign-grs.com"
            "org" -> "whois.pir.org"
            "io" -> "whois.nic.io"
            "dev" -> "whois.nic.google"
            "vn" -> "whois.vnnic.vn"
            else -> "whois.iana.org"
        }
    }

    private fun queryWhois(server: String, query: String): String {
        val socket = Socket(server, 43)
        socket.soTimeout = 10000
        val writer = OutputStreamWriter(socket.getOutputStream())
        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))

        writer.write("$query\r\n")
        writer.flush()

        val response = reader.readText()
        socket.close()
        return response
    }

    private fun parseWhois(raw: String): WhoisInfo {
        val lines = raw.lines()
        var registrar = ""
        var created = ""
        var expires = ""
        var updated = ""
        var org = ""
        var country = ""
        val nameServers = mutableListOf<String>()

        for (line in lines) {
            val lower = line.lowercase().trim()
            val value = line.substringAfter(":").trim()
            when {
                lower.startsWith("registrar:") -> registrar = value
                lower.startsWith("creation date:") || lower.startsWith("created:") -> created = value
                lower.startsWith("registry expiry date:") || lower.startsWith("expiry date:") -> expires = value
                lower.startsWith("updated date:") || lower.startsWith("last updated:") -> updated = value
                lower.startsWith("registrant organization:") -> org = value
                lower.startsWith("registrant country:") -> country = value
                lower.startsWith("name server:") -> nameServers.add(value)
            }
        }

        return WhoisInfo(registrar, created, expires, updated, org, country, nameServers, raw)
    }
}
```

- [ ] **Step 3: Create DnsViewModel.kt**

```kotlin
package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.DnsRecord
import com.networkanalyzer.network.DnsResolver
import com.networkanalyzer.network.WhoisClient
import com.networkanalyzer.network.WhoisInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DnsViewModel @Inject constructor(
    private val dnsResolver: DnsResolver,
    private val whoisClient: WhoisClient
) : ViewModel() {

    private val _dnsResults = MutableStateFlow<Map<String, List<DnsRecord>>>(emptyMap())
    val dnsResults: StateFlow<Map<String, List<DnsRecord>>> = _dnsResults

    private val _whoisInfo = MutableStateFlow<WhoisInfo?>(null)
    val whoisInfo: StateFlow<WhoisInfo?> = _whoisInfo

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun lookupDns(domain: String, dnsServer: String = "8.8.8.8") {
        _isLoading.value = true
        _error.value = null
        viewModelScope.launch {
            try {
                _dnsResults.value = dnsResolver.resolve(domain, dnsServer)
            } catch (e: Exception) {
                _error.value = e.message
            }
            _isLoading.value = false
        }
    }

    fun lookupWhois(domain: String) {
        _isLoading.value = true
        _error.value = null
        viewModelScope.launch {
            try {
                _whoisInfo.value = whoisClient.lookup(domain)
            } catch (e: Exception) {
                _error.value = e.message
            }
            _isLoading.value = false
        }
    }
}
```

- [ ] **Step 4: Create DnsWhoisScreen.kt**

```kotlin
package com.networkanalyzer.ui.dns

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.networkanalyzer.ui.theme.*
import com.networkanalyzer.viewmodel.DnsViewModel

@Composable
fun DnsWhoisScreen(viewModel: DnsViewModel = hiltViewModel()) {
    var domain by remember { mutableStateOf("example.com") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDns by remember { mutableStateOf("8.8.8.8") }
    val context = LocalContext.current

    val dnsResults by viewModel.dnsResults.collectAsState()
    val whoisInfo by viewModel.whoisInfo.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Input
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    label = { Text("Domain / IP") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        if (selectedTab == 0) viewModel.lookupDns(domain, selectedDns)
                        else viewModel.lookupWhois(domain)
                    })
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (selectedTab == 0) viewModel.lookupDns(domain, selectedDns)
                        else viewModel.lookupWhois(domain)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    enabled = !isLoading
                ) {
                    Text("LOOK")
                }
            }
        }

        // Tabs
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Background,
                contentColor = Primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = Primary
                    )
                }
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                    Text("DNS", modifier = Modifier.padding(12.dp), color = if (selectedTab == 0) Primary else TextSecondary)
                }
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                    Text("WHOIS", modifier = Modifier.padding(12.dp), color = if (selectedTab == 1) Primary else TextSecondary)
                }
            }
        }

        if (isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Primary) }
        }

        error?.let { err ->
            item {
                Text(err, color = Error, fontSize = 14.sp)
            }
        }

        // DNS Tab content
        if (selectedTab == 0) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("8.8.8.8" to "Google", "1.1.1.1" to "Cloudflare").forEach { (ip, name) ->
                        FilterChip(
                            selected = selectedDns == ip,
                            onClick = { selectedDns = ip },
                            label = { Text(name, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Primary.copy(alpha = 0.2f)
                            )
                        )
                    }
                }
            }

            dnsResults.forEach { (type, records) ->
                item {
                    Surface(shape = RoundedCornerShape(8.dp), color = Card) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("$type Records", color = Primary, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            records.forEach { record ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(record.value, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    Text("TTL ${record.ttl}", color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // WHOIS Tab content
        if (selectedTab == 1 && whoisInfo != null) {
            val info = whoisInfo!!
            item {
                Surface(shape = RoundedCornerShape(8.dp), color = Card) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Domain Info", color = Primary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        WhoisRow("Registrar", info.registrar)
                        WhoisRow("Created", info.created)
                        WhoisRow("Expires", info.expires)
                        WhoisRow("Updated", info.updated)
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(8.dp), color = Card) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Registrant", color = Primary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        WhoisRow("Org", info.registrantOrg)
                        WhoisRow("Country", info.registrantCountry)
                    }
                }
            }

            if (info.nameServers.isNotEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(8.dp), color = Card) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Name Servers", color = Primary, fontSize = 14.sp)
                            info.nameServers.forEach { ns ->
                                Text(ns, color = TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("WHOIS", info.rawText))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Card),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("COPY RAW", color = Primary)
                }
            }
        }
    }
}

@Composable
private fun WhoisRow(label: String, value: String) {
    if (value.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Text("$label: ", color = TextSecondary, fontSize = 13.sp)
            Text(value, color = TextPrimary, fontSize = 13.sp)
        }
    }
}
```

- [ ] **Step 5: Wire into NavGraph, build, commit**

```bash
git add -A && git commit -m "feat: implement DNS resolver and WHOIS lookup"
```

---

## Task 10: Port Scanner Engine & Screen

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/network/PortScanner.kt`
- Create: `app/src/main/java/com/networkanalyzer/viewmodel/PortScanViewModel.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/portscan/PortScanScreen.kt`
- Modify: `NavGraph.kt`

- [ ] **Step 1: Create PortScanner.kt**

```kotlin
package com.networkanalyzer.network

import com.networkanalyzer.util.PortServiceMap
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.net.InetSocketAddress
import java.net.Socket
import javax.inject.Inject

data class PortResult(
    val port: Int,
    val state: PortState,
    val serviceName: String,
    val responseTimeMs: Long = 0
)

enum class PortState { OPEN, CLOSED, FILTERED }

class PortScanner @Inject constructor() {

    fun scan(
        host: String,
        ports: List<Int>,
        timeoutMs: Int = 500,
        concurrency: Int = 50
    ): Flow<Pair<Int, PortResult>> = flow {
        val dispatcher = Dispatchers.IO.limitedParallelism(concurrency)
        var completed = 0
        val total = ports.size

        coroutineScope {
            val chunks = ports.chunked(concurrency)
            for (chunk in chunks) {
                val results = chunk.map { port ->
                    async(dispatcher) {
                        scanPort(host, port, timeoutMs)
                    }
                }.awaitAll()

                results.forEach { result ->
                    completed++
                    emit(Pair(completed * 100 / total, result))
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun scanPort(host: String, port: Int, timeoutMs: Int): PortResult {
        val serviceName = PortServiceMap.getServiceName(port)
        return try {
            val socket = Socket()
            val start = System.currentTimeMillis()
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            val elapsed = System.currentTimeMillis() - start
            socket.close()
            PortResult(port, PortState.OPEN, serviceName, elapsed)
        } catch (e: java.net.ConnectException) {
            PortResult(port, PortState.CLOSED, serviceName)
        } catch (e: java.net.SocketTimeoutException) {
            PortResult(port, PortState.FILTERED, serviceName)
        } catch (e: Exception) {
            PortResult(port, PortState.CLOSED, serviceName)
        }
    }

    fun getPortRange(scanType: String, customStart: Int = 1, customEnd: Int = 1024): List<Int> {
        return when (scanType) {
            "common" -> PortServiceMap.commonPorts
            "well-known" -> (1..1024).toList()
            "all" -> (1..65535).toList()
            "custom" -> (customStart..customEnd).toList()
            else -> PortServiceMap.commonPorts
        }
    }
}
```

- [ ] **Step 2: Create PortScanViewModel.kt**

```kotlin
package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.network.PortResult
import com.networkanalyzer.network.PortScanner
import com.networkanalyzer.network.PortState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PortScanViewModel @Inject constructor(
    private val portScanner: PortScanner
) : ViewModel() {

    private val _results = MutableStateFlow<List<PortResult>>(emptyList())
    val results: StateFlow<List<PortResult>> = _results

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    private val _statusText = MutableStateFlow("")
    val statusText: StateFlow<String> = _statusText

    private var scanJob: Job? = null

    fun startScan(host: String, scanType: String, timeoutMs: Int = 500, concurrency: Int = 50,
                  customStart: Int = 1, customEnd: Int = 1024) {
        scanJob?.cancel()
        _results.value = emptyList()
        _progress.value = 0
        _isScanning.value = true

        val ports = portScanner.getPortRange(scanType, customStart, customEnd)

        scanJob = viewModelScope.launch {
            portScanner.scan(host, ports, timeoutMs, concurrency).collect { (progress, result) ->
                _progress.value = progress
                _statusText.value = "Scanning port ${result.port}..."
                _results.value = _results.value + result
            }
            _isScanning.value = false
            _statusText.value = "Scan complete"
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        _isScanning.value = false
    }

    val openPorts: List<PortResult> get() = _results.value.filter { it.state == PortState.OPEN }
    val closedFilteredPorts: List<PortResult> get() = _results.value.filter { it.state != PortState.OPEN }
}
```

- [ ] **Step 3: Create PortScanScreen.kt**

Full screen with input, scan type selector, timeout/threads options, progress, results split by Open/Closed/Filtered sections with legend. Follow same pattern as PingScreen and ScannerScreen for UI structure. Include COPY RESULTS button.

- [ ] **Step 4: Wire into NavGraph, build, commit**

```bash
git add -A && git commit -m "feat: implement TCP port scanner with service identification"
```

---

## Task 11: Speed Test Engine & Screen

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/network/SpeedTestEngine.kt`
- Create: `app/src/main/java/com/networkanalyzer/viewmodel/SpeedTestViewModel.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/speedtest/SpeedTestScreen.kt`
- Modify: `NavGraph.kt`

- [ ] **Step 1: Create SpeedTestEngine.kt**

```kotlin
package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

data class SpeedTestProgress(
    val phase: SpeedTestPhase,
    val speedMbps: Double,
    val progressPercent: Int,
    val pingMs: Double = 0.0,
    val jitterMs: Double = 0.0
)

enum class SpeedTestPhase { PING, DOWNLOAD, UPLOAD, COMPLETE }

data class SpeedTestResult(
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double
)

class SpeedTestEngine @Inject constructor(private val httpClient: OkHttpClient) {

    fun runDirectTest(): Flow<SpeedTestProgress> = flow {
        // Phase 1: Ping
        emit(SpeedTestProgress(SpeedTestPhase.PING, 0.0, 0))
        val pings = mutableListOf<Long>()
        repeat(5) {
            val start = System.currentTimeMillis()
            try {
                val req = Request.Builder().url("https://speed.cloudflare.com/__down?bytes=1").head().build()
                httpClient.newCall(req).execute().close()
                pings.add(System.currentTimeMillis() - start)
            } catch (_: Exception) { }
        }
        val pingMs = if (pings.isNotEmpty()) pings.average() else 0.0
        val jitterMs = if (pings.size > 1) pings.zipWithNext().map { (a, b) -> kotlin.math.abs(a - b) }.average().toDouble() else 0.0

        // Phase 2: Download
        emit(SpeedTestProgress(SpeedTestPhase.DOWNLOAD, 0.0, 10, pingMs, jitterMs))
        val downloadMbps = measureDownload()

        // Phase 3: Upload
        emit(SpeedTestProgress(SpeedTestPhase.UPLOAD, downloadMbps, 60, pingMs, jitterMs))
        val uploadMbps = measureUpload()

        emit(SpeedTestProgress(SpeedTestPhase.COMPLETE, uploadMbps, 100, pingMs, jitterMs))
    }.flowOn(Dispatchers.IO)

    private fun measureDownload(): Double {
        return try {
            val size = 25_000_000L  // 25MB
            val req = Request.Builder()
                .url("https://speed.cloudflare.com/__down?bytes=$size")
                .build()
            val start = System.nanoTime()
            val response = httpClient.newCall(req).execute()
            val bytes = response.body?.bytes()?.size?.toLong() ?: 0
            response.close()
            val elapsed = (System.nanoTime() - start) / 1_000_000_000.0
            if (elapsed > 0) (bytes * 8.0 / 1_000_000.0) / elapsed else 0.0
        } catch (e: Exception) { 0.0 }
    }

    private fun measureUpload(): Double {
        return try {
            val data = ByteArray(10_000_000) // 10MB
            val body = data.toRequestBody("application/octet-stream".toMediaType())
            val req = Request.Builder()
                .url("https://speed.cloudflare.com/__up")
                .post(body)
                .build()
            val start = System.nanoTime()
            val response = httpClient.newCall(req).execute()
            response.close()
            val elapsed = (System.nanoTime() - start) / 1_000_000_000.0
            if (elapsed > 0) (data.size * 8.0 / 1_000_000.0) / elapsed else 0.0
        } catch (e: Exception) { 0.0 }
    }
}
```

- [ ] **Step 2: Create SpeedTestViewModel.kt**

```kotlin
package com.networkanalyzer.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.networkanalyzer.data.db.SpeedTestDao
import com.networkanalyzer.data.db.SpeedTestEntity
import com.networkanalyzer.network.SpeedTestEngine
import com.networkanalyzer.network.SpeedTestPhase
import com.networkanalyzer.network.SpeedTestResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SpeedTestViewModel @Inject constructor(
    private val speedTestEngine: SpeedTestEngine,
    private val speedTestDao: SpeedTestDao
) : ViewModel() {

    private val _result = MutableStateFlow<SpeedTestResult?>(null)
    val result: StateFlow<SpeedTestResult?> = _result

    private val _currentSpeed = MutableStateFlow(0.0)
    val currentSpeed: StateFlow<Double> = _currentSpeed

    private val _phase = MutableStateFlow(SpeedTestPhase.COMPLETE)
    val phase: StateFlow<SpeedTestPhase> = _phase

    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    val history = speedTestDao.getAll()

    private var testJob: Job? = null
    private var pingMs = 0.0
    private var jitterMs = 0.0
    private var downloadMbps = 0.0

    fun startTest() {
        testJob?.cancel()
        _isRunning.value = true
        _result.value = null
        pingMs = 0.0
        jitterMs = 0.0
        downloadMbps = 0.0

        testJob = viewModelScope.launch {
            speedTestEngine.runDirectTest().collect { progress ->
                _phase.value = progress.phase
                _currentSpeed.value = progress.speedMbps
                _progress.value = progress.progressPercent

                when (progress.phase) {
                    SpeedTestPhase.DOWNLOAD -> {
                        pingMs = progress.pingMs
                        jitterMs = progress.jitterMs
                    }
                    SpeedTestPhase.UPLOAD -> downloadMbps = progress.speedMbps
                    SpeedTestPhase.COMPLETE -> {
                        val uploadMbps = progress.speedMbps
                        val result = SpeedTestResult(downloadMbps, uploadMbps, pingMs, jitterMs)
                        _result.value = result
                        _isRunning.value = false

                        // Save to history
                        speedTestDao.insert(SpeedTestEntity(
                            downloadMbps = downloadMbps,
                            uploadMbps = uploadMbps,
                            pingMs = pingMs,
                            jitterMs = jitterMs,
                            method = "direct"
                        ))
                    }
                    else -> {}
                }
            }
        }
    }

    fun stopTest() {
        testJob?.cancel()
        _isRunning.value = false
    }
}
```

- [ ] **Step 3: Create SpeedTestScreen.kt**

Full screen with method selector, gauge speedometer, 4 metric cards, realtime graph, history list, START TEST button. Use GaugeSpeedometer and RealtimeLineChart components.

- [ ] **Step 4: Wire into NavGraph, build, commit**

```bash
git add -A && git commit -m "feat: implement speed test with direct CDN measurement"
```

---

## Task 12: WiFi Signal Meter Screen

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/network/WifiAnalyzer.kt`
- Create: `app/src/main/java/com/networkanalyzer/viewmodel/WifiViewModel.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/wifi/WifiSignalScreen.kt`
- Modify: `NavGraph.kt`

- [ ] **Step 1: Create WifiAnalyzer.kt**

```kotlin
package com.networkanalyzer.network

import android.content.Context
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val signalDbm: Int,
    val channel: Int,
    val frequency: Int,
    val band: String,
    val security: String,
    val isConnected: Boolean = false,
    val linkSpeedMbps: Int = 0
)

@Singleton
class WifiAnalyzer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val wifiManager: WifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun getConnectedNetwork(): WifiNetwork? {
        val info: WifiInfo = wifiManager.connectionInfo ?: return null
        if (info.networkId == -1) return null
        return WifiNetwork(
            ssid = info.ssid?.replace("\"", "") ?: "<unknown>",
            bssid = info.bssid ?: "",
            signalDbm = info.rssi,
            channel = frequencyToChannel(info.frequency),
            frequency = info.frequency,
            band = if (info.frequency > 4900) "5 GHz" else "2.4 GHz",
            security = "",
            isConnected = true,
            linkSpeedMbps = info.linkSpeed
        )
    }

    fun getSurroundingNetworks(): List<WifiNetwork> {
        val results: List<ScanResult> = wifiManager.scanResults ?: return emptyList()
        return results.map { sr ->
            WifiNetwork(
                ssid = sr.SSID.ifEmpty { "<hidden>" },
                bssid = sr.BSSID,
                signalDbm = sr.level,
                channel = frequencyToChannel(sr.frequency),
                frequency = sr.frequency,
                band = if (sr.frequency > 4900) "5 GHz" else "2.4 GHz",
                security = getSecurityType(sr)
            )
        }.sortedByDescending { it.signalDbm }
    }

    fun triggerScan() {
        @Suppress("DEPRECATION")
        wifiManager.startScan()
    }

    private fun frequencyToChannel(freq: Int): Int = when {
        freq in 2412..2484 -> (freq - 2412) / 5 + 1
        freq in 5170..5825 -> (freq - 5170) / 5 + 34
        else -> 0
    }

    private fun getSecurityType(sr: ScanResult): String {
        val caps = sr.capabilities
        return when {
            caps.contains("WPA3") -> "WPA3"
            caps.contains("WPA2") -> "WPA2"
            caps.contains("WPA") -> "WPA"
            caps.contains("WEP") -> "WEP"
            else -> "Open"
        }
    }
}
```

- [ ] **Step 2: Create WifiViewModel.kt**

ViewModel that polls every 1 second for connected network info, triggers WiFi scan respecting throttle limits, maintains signal history for chart.

- [ ] **Step 3: Create WifiSignalScreen.kt**

Full screen with connected WiFi card, signal strength realtime graph, surrounding hotspots list, GRAPH/CHANNEL toggle, channel congestion view.

- [ ] **Step 4: Wire into NavGraph, build, commit**

```bash
git add -A && git commit -m "feat: implement WiFi signal meter with channel congestion view"
```

---

## Task 13: Settings & About Screens

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/viewmodel/SettingsViewModel.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/settings/SettingsScreen.kt`
- Create: `app/src/main/java/com/networkanalyzer/ui/about/AboutScreen.kt`
- Modify: `NavGraph.kt`

- [ ] **Step 1: Create SettingsViewModel.kt**

ViewModel wrapping AppPreferences DataStore for DNS server, scan type, speed method, language settings.

- [ ] **Step 2: Create SettingsScreen.kt**

Dropdown selectors for each setting, clear history button.

- [ ] **Step 3: Create AboutScreen.kt**

App version, developer info, licenses, credits for OSMDroid, dnsjava, LibreSpeed.

- [ ] **Step 4: Wire all remaining screens into NavGraph**

Replace all remaining PlaceholderScreen references.

- [ ] **Step 5: Build and verify all screens work**

```bash
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleDebug
```

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat: implement Settings and About screens"
```

---

## Task 14: String Resources & Localization

**Files:**
- Modify: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/res/values-vi/strings.xml`

- [ ] **Step 1: Add all English strings**

Extract all hardcoded strings from screens into `strings.xml`. Include all labels, buttons, menu items, status messages.

- [ ] **Step 2: Create Vietnamese translations**

Translate all strings to Vietnamese in `values-vi/strings.xml`.

- [ ] **Step 3: Update all screens to use string resources**

Replace hardcoded strings with `stringResource(R.string.xxx)`.

- [ ] **Step 4: Build and verify**

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat: add English and Vietnamese string resources"
```

---

## Task 15: Foreground Service for Long Tasks

**Files:**
- Create: `app/src/main/java/com/networkanalyzer/service/NetworkTaskService.kt`

- [ ] **Step 1: Create NetworkTaskService.kt**

Foreground service with notification channel for long-running operations (continuous ping, full port scan, speed test).

- [ ] **Step 2: Integrate with ViewModels**

Update PingViewModel, PortScanViewModel, SpeedTestViewModel to optionally run via foreground service.

- [ ] **Step 3: Build, verify, commit**

```bash
git add -A && git commit -m "feat: add foreground service for long-running network operations"
```

---

## Task 16: Final Build, Sign & Deploy to APK Store

**Files:**
- Modify: `app/build.gradle.kts` (version bump if needed)

- [ ] **Step 1: Build release APK**

```bash
cd /home/ubuntu/network-analyzer
ANDROID_HOME=/home/ubuntu/android-sdk ./gradlew assembleRelease
```

Expected: `app/build/outputs/apk/release/app-release.apk`

- [ ] **Step 2: Verify APK**

```bash
ls -lh app/build/outputs/apk/release/app-release.apk
```

- [ ] **Step 3: Upload to apk-store**

Deploy the APK to the self-hosted apk-store system at `/home/ubuntu/apk-store/`.

- [ ] **Step 4: Create GitHub repository and push**

```bash
gh repo create hiepnm93/network-analyzer --public --source=. --push
```

- [ ] **Step 5: Final commit**

```bash
git add -A && git commit -m "chore: release v1.0.0 - Network Analyzer"
```
