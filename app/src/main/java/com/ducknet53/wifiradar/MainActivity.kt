package com.ducknet53.wifiradar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ducknet53.wifiradar.scanner.DeviceInfo
import com.ducknet53.wifiradar.ui.RadarView
import com.ducknet53.wifiradar.ui.SpeedGauge
import com.ducknet53.wifiradar.ui.theme.NeonCyan
import com.ducknet53.wifiradar.ui.theme.NeonPink
import com.ducknet53.wifiradar.ui.theme.WiFiRadarTheme

class MainActivity : ComponentActivity() {

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* sonuc ViewModel uzerinden tekrar okunur */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WiFiRadarTheme {
                WiFiRadarScreen(
                    onRequestLocationPermission = {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WiFiRadarScreen(
    onRequestLocationPermission: () -> Unit,
    viewModel: WiFiRadarViewModel = viewModel()
) {
    var selectedTab by remember { mutableStateOf(0) }
    val wifiInfo by viewModel.wifiInfo.collectAsState()
    val scanning by viewModel.scanning.collectAsState()
    val scannedCount by viewModel.scannedCount.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val scanDone by viewModel.scanDone.collectAsState()
    val scanError by viewModel.scanError.collectAsState()

    val speedPhase by viewModel.speedPhase.collectAsState()
    val pingMs by viewModel.pingMs.collectAsState()
    val downloadMbps by viewModel.downloadMbps.collectAsState()
    val uploadMbps by viewModel.uploadMbps.collectAsState()
    val liveMbps by viewModel.liveMbps.collectAsState()
    val speedError by viewModel.speedError.collectAsState()

    // Konum izni yoksa SSID okunamaz; acilista bir kez iste
    LaunchedEffect(Unit) {
        onRequestLocationPermission()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "WiFiRadar",
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color(0xFF0E0E1E)
            )
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Ağ Tarayıcı") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Hız Testi") }
            )
        }

        if (selectedTab == 0) {
            ScanTab(
                ssid = wifiInfo?.ssid ?: "",
                ip = wifiInfo?.ipAddress ?: "-",
                subnet = wifiInfo?.subnetPrefix?.let { it + "0/24" } ?: "-",
                gateway = wifiInfo?.gateway ?: "-",
                scanning = scanning,
                scannedCount = scannedCount,
                devices = devices,
                scanDone = scanDone,
                scanError = scanError,
                onScanClick = {
                    if (scanning) viewModel.stopScan() else viewModel.startScan()
                },
                onRefreshNetwork = { viewModel.refreshWifiInfo() }
            )
        } else {
            SpeedTab(
                phase = speedPhase,
                pingMs = pingMs,
                downloadMbps = downloadMbps,
                uploadMbps = uploadMbps,
                liveMbps = liveMbps,
                speedError = speedError,
                onStartClick = { viewModel.startSpeedTest() }
            )
        }
    }
}

@Composable
fun ScanTab(
    ssid: String,
    ip: String,
    subnet: String,
    gateway: String,
    scanning: Boolean,
    scannedCount: Int,
    devices: List<DeviceInfo>,
    scanDone: Boolean,
    scanError: String?,
    onScanClick: () -> Unit,
    onRefreshNetwork: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF17172E))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (ssid.isNotBlank()) "Ağ: $ssid" else "Ağ: bilinmiyor (konum izni gerekli olabilir)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "IP adresin: $ip", color = Color.White.copy(alpha = 0.85f))
                Text(text = "Alt ağ: $subnet", color = Color.White.copy(alpha = 0.85f))
                Text(text = "Ağ geçidi: $gateway", color = Color.White.copy(alpha = 0.85f))
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onRefreshNetwork) {
                    Text("Ağ Bilgisini Yenile")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        RadarView(devices = devices, scanning = scanning)

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onScanClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black)
        ) {
            Text(
                text = if (scanning) "Taramayı Durdur" else "Ağı Tara",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (scanning || scanDone) {
            Text(
                text = "$scannedCount / 254 tarandı  •  ${devices.size} cihaz bulundu",
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = scannedCount / 254f,
                modifier = Modifier.fillMaxWidth(),
                color = NeonCyan,
                trackColor = Color.White.copy(alpha = 0.15f)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        if (scanError != null) {
            Text(text = scanError, color = NeonPink)
            Spacer(modifier = Modifier.height(8.dp))
        }
        if (scanDone && devices.isEmpty()) {
            Text(
                text = "Aktif cihaz bulunamadı. Wi-Fi'a bağlı olduğundan emin ol.",
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(devices) { device ->
                DeviceCard(device = device)
            }
        }
    }
}

@Composable
fun DeviceCard(device: DeviceInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17172E))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = device.ip, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = "${device.latencyMs} ms", color = NeonCyan)
            }
            Text(
                text = device.hostname,
                color = Color.White.copy(alpha = 0.85f)
            )
            Text(
                text = "Üretici: ${device.vendor}" +
                    if (device.mac.isNotBlank()) "  •  MAC: ${device.mac}" else "",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp
            )
            if (device.openPorts.isNotEmpty()) {
                Text(
                    text = "Açık portlar: ${device.openPorts.joinToString(", ")}",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun SpeedTab(
    phase: SpeedPhase,
    pingMs: Double,
    downloadMbps: Double,
    uploadMbps: Double,
    liveMbps: Double,
    speedError: String?,
    onStartClick: () -> Unit
) {
    val running = phase == SpeedPhase.PING ||
        phase == SpeedPhase.DOWNLOAD ||
        phase == SpeedPhase.UPLOAD
    val gaugeValue = when (phase) {
        SpeedPhase.DOWNLOAD, SpeedPhase.UPLOAD -> liveMbps
        SpeedPhase.DONE -> downloadMbps
        else -> if (running) liveMbps else 0.0
    }
    val gaugeLabel = when (phase) {
        SpeedPhase.IDLE -> "Hazır"
        SpeedPhase.PING -> "Ping ölçülüyor…"
        SpeedPhase.DOWNLOAD -> "İndirme ölçülüyor…"
        SpeedPhase.UPLOAD -> "Yükleme ölçülüyor…"
        SpeedPhase.DONE -> "Test tamamlandı"
        SpeedPhase.ERROR -> "Hata"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        SpeedGauge(valueMbps = gaugeValue, label = gaugeLabel)
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onStartClick,
            enabled = !running,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black)
        ) {
            Text(
                text = if (running) "Test Çalışıyor…" else "Hız Testini Başlat",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ResultCard(
                title = "Ping",
                value = if (pingMs >= 0) "%.0f ms".format(pingMs) else "-",
                modifier = Modifier.weight(1f)
            )
            ResultCard(
                title = "İndirme",
                value = if (downloadMbps > 0) "%.1f Mbps".format(downloadMbps) else "-",
                modifier = Modifier.weight(1f)
            )
            ResultCard(
                title = "Yükleme",
                value = if (uploadMbps > 0) "%.1f Mbps".format(uploadMbps) else "-",
                modifier = Modifier.weight(1f)
            )
        }

        if (speedError != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = speedError, color = NeonPink)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Testler Cloudflare hız testi sunucularına karşı yapılır. " +
                "İndirme 20 MB, yükleme 8 MB veri ile en fazla 15 saniye sürer.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 13.sp
        )
    }
}

@Composable
fun ResultCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17172E))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}
