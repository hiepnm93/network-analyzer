# Network Analyzer - Android App Design Spec

## Overview

Network Analyzer is an all-in-one Android app for network analysis, scanning, and problem detection. Built with Kotlin + Jetpack Compose, targeting Android 10+ (API 29), with a custom dark theme UI.

**Distribution:** Self-hosted apk-store
**Monetization:** Free, no ads
**Languages:** Vietnamese + English (auto-detect system language)

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (customized dark theme)
- **Min SDK:** 29 (Android 10)
- **Target SDK:** 34 (Android 14)
- **Architecture:** Single-Activity, MVVM with Navigation Drawer
- **Local DB:** Room (speed test history)
- **DI:** Hilt (dependency injection)
- **Networking:** Kotlin Coroutines + OkHttp + system CLI tools (ping, traceroute)
- **Preferences:** DataStore Preferences
- **Geolocation:** MaxMind GeoLite2 offline DB (primary), ip-api.com (fallback, cached)
- **Build:** Gradle Kotlin DSL

---

## Color Theme

| Element       | Color     |
|---------------|-----------|
| Background    | `#121212` |
| Surface       | `#1E1E1E` |
| Card          | `#2A2A2A` |
| Primary/Accent| `#00E5FF` (Cyan neon) |
| Text Primary  | `#E0E0E0` |
| Text Secondary| `#9E9E9E` |
| Success/Open  | `#4CAF50` |
| Error/Closed  | `#F44336` |
| Warning/Filter| `#FFC107` |

---

## Navigation

### Structure: Left Navigation Drawer

- Menu button `[≡]` positioned on the **left** side of the top app bar
- Tapping `[≡]` opens a drawer sliding from the **left**
- Tapping a menu item **closes the drawer immediately** then navigates to the selected screen
- Each feature is a **separate full screen**

### Menu Items

1. **LAN Scanner** (default screen on app open)
2. **Ping**
3. **Traceroute**
4. **DNS / Whois**
5. **Port Scanner**
6. **Speed Test**
7. **WiFi Signal**
8. ---separator---
9. **Settings**
10. **About**

### Top App Bar

```
┌──────────────────────────────────┐
│ [≡] {Screen Title}               │
└──────────────────────────────────┘
```

---

## Screen Designs

### 1. LAN Scanner

**Purpose:** Discover all devices on the local network across all network interfaces.

**Layout:**
- Interface selector dropdown (wlan0, eth0, usb0, etc.) — scans all available interfaces
- Network info: SSID, subnet
- **SCAN NETWORK** button
- Progress bar: `████████░░░ 65% (12/18)` with realtime status `Scanning 192.168.1.14...`
- Legend bar showing 7 status icons
- Scrollable list of discovered device cards

**Legend Icons:**
| Icon | Meaning |
|------|---------|
| 🟢 | Gateway |
| 🌐 | Website available |
| 📡 | UPnP available |
| 🏓 | Pingable |
| 🔍 | Scanning device |
| 🍎 | Bonjour available |
| 🔷 | IPv6 available |

**Device Card:**
```
┌──────────────────────────────┐
│ 192.168.1.1                  │
│ TP-Link Archer C80           │
│ MAC: AA:BB:CC:DD:EE:FF       │
│ 🟢 🌐 📡 🏓 🔷               │
└──────────────────────────────┘
```

**Technical Implementation:**
- **Device discovery via ping sweep** (not ARP — Android 10+ restricts `/proc/net/arp` and raw ARP sockets on non-rooted devices)
  - Use `InetAddress.isReachable()` for each IP in subnet
  - Fallback: `Runtime.exec("ping -c 1 -W 1 <ip>")` for hosts that block Java ICMP
  - Gateway discovery via `ConnectivityManager.getLinkProperties().routes`
- Resolve device names via mDNS, NetBIOS, reverse DNS
- MAC vendor lookup from OUI database (bundled offline)
- MAC address retrieval via neighbor cache (`ip neigh show`) where available
- Check gateway, ping, UPnP (SSDP), Bonjour (mDNS), HTTP, IPv6 for each device
- Scan all available network interfaces (enumerate via `NetworkInterface.getNetworkInterfaces()`)

**Platform Constraints (Android 10+):**
- ARP cache (`/proc/net/arp`) is restricted by SELinux — not available without root
- MAC addresses may not be retrievable for all devices on non-rooted Android
- Subnet mask obtained from `LinkProperties` to determine scan range

---

### 2. Ping

**Purpose:** ICMP ping with realtime latency visualization.

**Layout:**
- Input field for host/IP + **GO** button
- Options: Count (∞, 10, 50, 100), Packet size (64, 128, 256, 512, 1024 bytes)
- Live status indicator + sent/lost counters
- **Realtime bar chart** showing latency per packet
- Stats summary: min, avg, max, jitter, loss %
- Scrollable log: sequence #, size, hop IP, latency (timeout marked in red)
- GO button becomes **STOP** while pinging

**Technical Implementation:**
- Use `Runtime.exec("ping")` — the only viable non-root path on Android (raw ICMP sockets require root)
- Parse ping output line by line for realtime updates via `BufferedReader`
- Calculate jitter as mean deviation of RTT
- Packet size option passed via `-s` flag to system ping command

---

### 3. Traceroute

**Purpose:** Visual traceroute with geolocation data displayed on a map.

**Layout:**
- Input field for host/IP + **GO** button
- Options: Max hops (30, 64), Protocol (ICMP, UDP, TCP)
- Progress bar: `Hop 12/30`
- **Toggle view:** MAP | LIST
- **Map view:** Route drawn on a map with geolocation pins per hop
- **List view:** Table with columns: #, IP, Hostname, Latency (ms)
- Non-responding hops displayed as `★ ★ ★`
- Tapping a hop shows detail popup: city, country, ISP, AS number, coordinates

**Technical Implementation:**
- Use `Runtime.exec("traceroute")` with output parsing (raw TTL manipulation requires root)
- Fallback: if `traceroute` binary not present, use `Runtime.exec("ping -t <ttl>")` with incrementing TTL
- Protocol option: `-I` (ICMP), `-U` (UDP), `-T` (TCP) flags passed to traceroute command
- **Geolocation:** MaxMind GeoLite2 offline DB (primary, bundled in APK), ip-api.com as fallback
- Geolocation results cached in memory LRU cache to avoid redundant lookups and respect ip-api.com 45 req/min rate limit
- Map rendered with OSMDroid (OpenStreetMap, no Google API key needed)

---

### 4. DNS / Whois

**Purpose:** DNS record lookup and WHOIS domain information.

**Layout:**
- Input field for domain/IP + **LOOKUP** button
- **Toggle tabs:** DNS | WHOIS

**DNS Tab:**
- DNS server selector dropdown: Google (8.8.8.8), Cloudflare (1.1.1.1), System default, Custom
- Results grouped by record type in collapsible sections:
  - A, AAAA, MX, NS, CNAME, TXT, SOA
- Each record shows value + TTL

**WHOIS Tab:**
- Domain info: Registrar, Created, Expires, Updated dates
- Registrant info: Name, Org, Country
- Name servers list
- **COPY RAW** button to copy raw WHOIS response to clipboard

**Technical Implementation:**
- DNS: Use `dnsjava` library or `InetAddress.getAllByName()` + raw UDP packets to DNS server
- WHOIS: TCP connection to whois server (port 43), parse response
- Support both domain lookup and reverse IP lookup

---

### 5. Port Scanner

**Purpose:** TCP port scanning with service identification.

**Layout:**
- Input field for host/IP + **SCAN** button
- Scan type dropdown:
  - Common (top 100 ports)
  - Well-known (1-1024)
  - All (1-65535)
  - Custom range (input: start - end)
- Timeout setting (200ms, 500ms, 1s, 2s)
- Thread count (10, 25, 50) — capped at 50 to prevent ANR on lower-end devices
- Progress bar: `██████░░░░ 62% (620/1000)` with `Scanning port 8443...`
- Results split into collapsible sections:
  - **OPEN** (default expanded): port, service name, response time
  - **CLOSED/FILTERED** (default collapsed): toggle to show
- Legend: 🟢 Open, 🔴 Closed, 🟡 Filtered
- **COPY RESULTS** and **SHARE** buttons

**Technical Implementation:**
- TCP connect scan using `Socket.connect()` with timeout
- Concurrent scanning via Kotlin coroutines (configurable thread pool)
- Service name lookup from bundled port-service mapping (IANA database)
- Filtered = connection timeout (no RST, no SYN-ACK)

---

### 6. Speed Test

**Purpose:** Measure download/upload speed, ping, and jitter.

**Layout:**
- Method selector: LibreSpeed | Direct (CDN)
- **Gauge speedometer** (animated arc) showing realtime speed during test
- 4 metric cards in 2x2 grid: Download (Mbps), Upload (Mbps), Ping (ms), Jitter (ms)
- **Realtime line graph** showing speed over time during test
- **History section:** list of previous test results (date, download, upload, ping)
- **START TEST** button

**Test Flow:** Ping measurement → Download test → Upload test → Results

**LibreSpeed Method:**
- Connect to public LibreSpeed servers
- Multi-stream download/upload for accurate measurement
- Standard LibreSpeed protocol

**Direct CDN Method:**
- Download: Fetch test files from `speed.cloudflare.com` (100MB test file), measure throughput
- Upload: POST data to `speed.cloudflare.com/__up` endpoint
- Download-only fallback if upload endpoint unavailable
- Simpler but less accurate than LibreSpeed

**Technical Implementation:**
- LibreSpeed: HTTP client with multi-connection download/upload
- Direct: OkHttp streaming download from CDN URLs, calculate bytes/time
- History stored in Room database
- Gauge animation using Compose Canvas

---

### 7. WiFi Signal Meter

**Purpose:** Monitor WiFi signal strength and scan surrounding hotspots.

**Layout:**
- **Connected WiFi card:** SSID, signal (dBm + bar), channel, band (2.4/5GHz), bandwidth, link speed, security type, BSSID
- **Signal strength realtime graph:** Y-axis dBm (-30 to -90), X-axis time, updates every 1s
- **Surrounding hotspots list:** All detected WiFi networks sorted by signal strength
  - Each item: SSID, signal dBm, channel, band, security, signal bar
- **Toggle view:** GRAPH | CHANNEL
- **Channel congestion view:**
  - 2.4GHz section: Ch 1-14 with bar showing number of APs per channel
  - 5GHz section: Ch 36-165 with bar showing number of APs per channel
  - Helps users find the least congested channel

**Technical Implementation:**
- Use `WifiManager.getScanResults()` for surrounding networks
- Use `WifiManager.getConnectionInfo()` for current connection
- Register `BroadcastReceiver` for `SCAN_RESULTS_AVAILABLE_ACTION`
- Signal polling every 1 second using coroutine timer (reads cached results)
- `WifiManager.startScan()` is throttled on Android 9+: max 4 scans per 2-minute period for foreground apps — surrounding networks list updates approximately every 30 seconds
- Requires `ACCESS_FINE_LOCATION` permission (Android requirement for WiFi scan)

---

## Required Permissions

| Permission | Purpose |
|------------|---------|
| `INTERNET` | All network operations |
| `ACCESS_NETWORK_STATE` | Network info, connectivity |
| `ACCESS_WIFI_STATE` | WiFi details, signal |
| `CHANGE_WIFI_STATE` | Trigger WiFi scan |
| `ACCESS_FINE_LOCATION` | WiFi scan results (Android 10+ requirement) |
| `ACCESS_COARSE_LOCATION` | Cell network info |
| `FOREGROUND_SERVICE` | Long-running operations (port scan, speed test, continuous ping) |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Required on Android 14 (API 34) for foreground services |
| `POST_NOTIFICATIONS` | Foreground service notification (Android 13+) |

---

## Project Structure

```
network-analyzer/
├── app/
│   └── src/main/
│       ├── java/com/networkanalyzer/
│       │   ├── MainActivity.kt
│       │   ├── ui/
│       │   │   ├── theme/
│       │   │   │   ├── Color.kt
│       │   │   │   ├── Theme.kt
│       │   │   │   └── Type.kt
│       │   │   ├── navigation/
│       │   │   │   ├── AppDrawer.kt
│       │   │   │   └── NavGraph.kt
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
│       │   │   ├── about/
│       │   │   │   └── AboutScreen.kt
│       │   │   └── components/
│       │   │       ├── GaugeSpeedometer.kt
│       │   │       ├── RealtimeChart.kt
│       │   │       └── ProgressCard.kt
│       │   ├── data/
│       │   │   ├── db/
│       │   │   │   ├── AppDatabase.kt
│       │   │   │   └── SpeedTestDao.kt
│       │   │   └── repository/
│       │   │       └── SpeedTestRepository.kt
│       │   ├── network/
│       │   │   ├── LanScanner.kt
│       │   │   ├── PingEngine.kt
│       │   │   ├── TracerouteEngine.kt
│       │   │   ├── DnsResolver.kt
│       │   │   ├── WhoisClient.kt
│       │   │   ├── PortScanner.kt
│       │   │   ├── SpeedTestEngine.kt
│       │   │   └── WifiAnalyzer.kt
│       │   ├── util/
│       │   │   ├── OuiDatabase.kt
│       │   │   ├── PortServiceMap.kt
│       │   │   └── IpGeolocator.kt
│       │   └── viewmodel/
│       │       ├── ScannerViewModel.kt
│       │       ├── PingViewModel.kt
│       │       ├── TracerouteViewModel.kt
│       │       ├── DnsViewModel.kt
│       │       ├── PortScanViewModel.kt
│       │       ├── SpeedTestViewModel.kt
│       │       ├── WifiViewModel.kt
│       │       └── SettingsViewModel.kt
│       ├── res/
│       │   ├── values/
│       │   │   └── strings.xml (English)
│       │   ├── values-vi/
│       │   │   └── strings.xml (Vietnamese)
│       │   └── raw/
│       │       ├── oui_database.txt
│       │       └── geolite2_city.mmdb
│       └── AndroidManifest.xml
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## Dependencies

```kotlin
// Compose BOM for consistent versions
implementation(platform("androidx.compose:compose-bom:2024.02.00"))
implementation("androidx.compose.material3:material3")
implementation("androidx.navigation:navigation-compose:2.7.7")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")

// Hilt DI
implementation("com.google.dagger:hilt-android:2.50")
ksp("com.google.dagger:hilt-compiler:2.50")
implementation("androidx.hilt:hilt-navigation-compose:1.1.0")

// Room Database
implementation("androidx.room:room-runtime:2.6.1")
implementation("androidx.room:room-ktx:2.6.1")
ksp("androidx.room:room-compiler:2.6.1")

// DataStore Preferences
implementation("androidx.datastore:datastore-preferences:1.0.0")

// Networking
implementation("com.squareup.okhttp3:okhttp:4.12.0")

// Map (Traceroute geolocation)
implementation("org.osmdroid:osmdroid-android:6.1.18")

// DNS
implementation("dnsjava:dnsjava:3.5.3")

// Coroutines
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
```

---

## Settings Screen

- **Default DNS server** (Google, Cloudflare, System, Custom)
- **Default scan type** for Port Scanner
- **Speed test method** default (LibreSpeed / Direct)
- **Language** override (System / English / Vietnamese)
- **Clear speed test history**

---

## Error Handling

- **Network errors** (unreachable, timeout, DNS failure): Inline error card within the screen with retry button
- **Permission denied:** Rationale dialog explaining why permission is needed + button to open app settings
- **No network state:** Snackbar at bottom with "No network connection" message
- **Long-running operations** (port scan, speed test): Cancel button always available; on failure, show partial results with error summary
- **Host not found:** Inline error below input field with suggestion to check hostname

## Background Task Handling

- Long-running operations (continuous ping, full port scan, speed test) run via **Foreground Service** with persistent notification showing progress
- User can leave the app and return — operation continues
- Notification provides cancel action
- Short operations (DNS lookup, single ping) run in ViewModel coroutine scope — cancelled on screen exit

## About Screen

- App name, version, build number
- Developer info and contact
- Open-source licenses (OssLicensesMenuActivity or custom list)
- Links: GitHub repository, privacy policy
- Credits: OSMDroid, dnsjava, LibreSpeed, MaxMind GeoLite2

---

## Key Design Decisions

1. **Navigation Drawer over Bottom Nav** — User preference for hamburger menu with separate screens per feature
2. **Dark theme with cyan accent** — Professional network tool aesthetic, easy on eyes for data-heavy screens
3. **Dual speed test methods** — LibreSpeed for accuracy, Direct CDN as fallback (no server dependency)
4. **Offline-first where possible** — OUI database bundled, port-service map bundled, GeoLite2 optional offline DB
5. **No ads, no premium** — Fully free app distributed via self-hosted apk-store
6. **Android 10+ minimum** — Balances device coverage (~85%) with modern API access
