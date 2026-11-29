package com.ducknet53.wifiradar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ducknet53.wifiradar.scanner.DeviceInfo
import com.ducknet53.wifiradar.scanner.NetworkScanner
import com.ducknet53.wifiradar.scanner.WifiNetworkInfo
import com.ducknet53.wifiradar.speed.SpeedTester
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SpeedPhase { IDLE, PING, DOWNLOAD, UPLOAD, DONE, ERROR }

class WiFiRadarViewModel(application: Application) : AndroidViewModel(application) {

    private val _wifiInfo = MutableStateFlow<WifiNetworkInfo?>(null)
    val wifiInfo: StateFlow<WifiNetworkInfo?> = _wifiInfo.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _scannedCount = MutableStateFlow(0)
    val scannedCount: StateFlow<Int> = _scannedCount.asStateFlow()

    private val _devices = MutableStateFlow<List<DeviceInfo>>(emptyList())
    val devices: StateFlow<List<DeviceInfo>> = _devices.asStateFlow()

    private val _scanDone = MutableStateFlow(false)
    val scanDone: StateFlow<Boolean> = _scanDone.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    private val _speedPhase = MutableStateFlow(SpeedPhase.IDLE)
    val speedPhase: StateFlow<SpeedPhase> = _speedPhase.asStateFlow()

    private val _pingMs = MutableStateFlow(-1.0)
    val pingMs: StateFlow<Double> = _pingMs.asStateFlow()

    private val _downloadMbps = MutableStateFlow(0.0)
    val downloadMbps: StateFlow<Double> = _downloadMbps.asStateFlow()

    private val _uploadMbps = MutableStateFlow(0.0)
    val uploadMbps: StateFlow<Double> = _uploadMbps.asStateFlow()

    private val _liveMbps = MutableStateFlow(0.0)
    val liveMbps: StateFlow<Double> = _liveMbps.asStateFlow()

    private val _speedError = MutableStateFlow<String?>(null)
    val speedError: StateFlow<String?> = _speedError.asStateFlow()

    private var scanJob: Job? = null
    private var speedJob: Job? = null

    init {
        refreshWifiInfo()
    }

    fun refreshWifiInfo() {
        _wifiInfo.value = NetworkScanner.getWifiInfo(getApplication())
    }

    fun startScan() {
        val info = _wifiInfo.value ?: run {
            refreshWifiInfo()
            _wifiInfo.value
        }
        if (info == null) {
            _scanError.value = "Wi-Fi agi bulunamadi. Wi-Fi'a bagli oldugundan emin ol."
            return
        }
        if (_scanning.value) return
        _scanError.value = null
        _scanDone.value = false
        _devices.value = emptyList()
        _scannedCount.value = 0
        _scanning.value = true
        scanJob = viewModelScope.launch {
            try {
                NetworkScanner.scan(
                    subnetPrefix = info.subnetPrefix,
                    ownIp = info.ipAddress,
                    onProgress = { scanned, _ -> _scannedCount.value = scanned },
                    onDevice = { device ->
                        _devices.update { current ->
                            (current + device).sortedBy { it.ip.split(".").last().toIntOrNull() ?: 0 }
                        }
                    }
                )
                _scanDone.value = true
            } catch (e: Exception) {
                _scanError.value = "Tarama sirasinda hata: ${e.message}"
            } finally {
                _scanning.value = false
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        _scanning.value = false
    }

    fun startSpeedTest() {
        if (_speedPhase.value == SpeedPhase.PING ||
            _speedPhase.value == SpeedPhase.DOWNLOAD ||
            _speedPhase.value == SpeedPhase.UPLOAD
        ) return
        _speedError.value = null
        _pingMs.value = -1.0
        _downloadMbps.value = 0.0
        _uploadMbps.value = 0.0
        _liveMbps.value = 0.0
        speedJob = viewModelScope.launch {
            _speedPhase.value = SpeedPhase.PING
            val ping = SpeedTester.pingAverage()
            _pingMs.value = ping
            if (ping < 0) {
                _speedPhase.value = SpeedPhase.ERROR
                _speedError.value = "Ping olculemedi. Internet baglantini kontrol et."
                return@launch
            }
            _speedPhase.value = SpeedPhase.DOWNLOAD
            val down = SpeedTester.downloadMbps { live -> _liveMbps.value = live }
            _downloadMbps.value = down
            if (down < 0) {
                _speedPhase.value = SpeedPhase.ERROR
                _speedError.value = "Indirme hizi olculemedi. Internet baglantini kontrol et."
                return@launch
            }
            _speedPhase.value = SpeedPhase.UPLOAD
            val up = SpeedTester.uploadMbps { live -> _liveMbps.value = live }
            _uploadMbps.value = up
            if (up < 0) {
                _speedPhase.value = SpeedPhase.ERROR
                _speedError.value = "Yukleme hizi olculemedi. Internet baglantini kontrol et."
                return@launch
            }
            _liveMbps.value = 0.0
            _speedPhase.value = SpeedPhase.DONE
        }
    }
}
