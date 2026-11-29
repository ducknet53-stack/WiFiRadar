package com.ducknet53.wifiradar.scanner

import android.content.Context
import android.net.wifi.WifiManager
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class DeviceInfo(
    val ip: String,
    val hostname: String,
    val mac: String,
    val vendor: String,
    val latencyMs: Long,
    val openPorts: List<Int>
)

data class WifiNetworkInfo(
    val ssid: String,
    val ipAddress: String,
    val subnetPrefix: String,
    val netmask: String,
    val gateway: String
)

object NetworkScanner {

    val COMMON_PORTS = listOf(21, 22, 23, 53, 80, 139, 443, 445, 548, 631, 8080, 8443, 9000)

    // Kucuk, yerlesik OUI alt kumesi (yaygin ureticiler). Liste tam degildir;
    // eslesmeyen MAC adresleri icin "Bilinmiyor" gosterilir, tahmin uretilmez.
    private val OUI_VENDORS = mapOf(
        "00:03:93" to "Apple", "00:05:02" to "Apple", "00:0A:27" to "Apple",
        "00:0A:95" to "Apple", "00:0D:93" to "Apple", "00:11:24" to "Apple",
        "00:14:51" to "Apple", "00:16:CB" to "Apple", "00:17:F2" to "Apple",
        "00:19:E3" to "Apple", "00:1B:63" to "Apple", "00:1D:4F" to "Apple",
        "00:1E:52" to "Apple", "00:1F:5B" to "Apple", "00:1F:F3" to "Apple",
        "00:21:E9" to "Apple", "00:22:41" to "Apple", "00:23:12" to "Apple",
        "00:23:32" to "Apple", "00:23:6C" to "Apple", "00:23:DF" to "Apple",
        "00:24:36" to "Apple", "00:25:00" to "Apple", "00:25:4B" to "Apple",
        "00:25:BC" to "Apple", "00:26:08" to "Apple", "00:26:4A" to "Apple",
        "00:26:B0" to "Apple", "00:26:BB" to "Apple",
        "00:12:17" to "Samsung", "00:12:47" to "Samsung", "00:12:FB" to "Samsung",
        "00:13:77" to "Samsung", "00:15:99" to "Samsung", "00:16:32" to "Samsung",
        "00:16:6B" to "Samsung", "00:16:6C" to "Samsung", "00:17:C9" to "Samsung",
        "00:17:D5" to "Samsung", "00:18:AF" to "Samsung", "00:1A:8A" to "Samsung",
        "00:1B:98" to "Samsung", "00:1C:43" to "Samsung", "00:1C:CC" to "Samsung",
        "00:1D:F6" to "Samsung", "00:1E:7D" to "Samsung", "00:1F:CC" to "Samsung",
        "00:21:19" to "Samsung", "00:21:D1" to "Samsung", "00:21:EC" to "Samsung",
        "00:23:39" to "Samsung", "00:23:D6" to "Samsung", "00:23:D7" to "Samsung",
        "00:24:54" to "Samsung", "00:24:90" to "Samsung", "00:25:66" to "Samsung",
        "00:26:37" to "Samsung", "00:26:5D" to "Samsung",
        "00:9E:C8" to "Xiaomi", "10:2A:B3" to "Xiaomi", "14:F6:5A" to "Xiaomi",
        "18:59:36" to "Xiaomi", "28:6C:07" to "Xiaomi", "34:80:B3" to "Xiaomi",
        "50:64:2B" to "Xiaomi", "64:CC:2E" to "Xiaomi", "68:DF:DD" to "Xiaomi",
        "7C:1D:D9" to "Xiaomi", "8C:BE:BE" to "Xiaomi", "AC:C1:EE" to "Xiaomi",
        "F0:B2:8B" to "Xiaomi",
        "00:18:82" to "Huawei", "00:1E:10" to "Huawei", "00:22:A1" to "Huawei",
        "00:25:68" to "Huawei", "00:25:9E" to "Huawei", "00:46:4B" to "Huawei",
        "00:66:4B" to "Huawei", "04:02:1F" to "Huawei", "04:BD:70" to "Huawei",
        "08:19:A6" to "Huawei", "0C:37:DC" to "Huawei", "10:1B:54" to "Huawei",
        "10:47:80" to "Huawei", "20:2B:C1" to "Huawei", "20:A6:CD" to "Huawei",
        "00:23:CD" to "TP-Link", "00:27:19" to "TP-Link", "14:CC:20" to "TP-Link",
        "18:A6:F7" to "TP-Link", "1C:3B:F3" to "TP-Link", "30:B5:C2" to "TP-Link",
        "50:C7:BF" to "TP-Link", "60:E3:27" to "TP-Link", "64:70:02" to "TP-Link",
        "6C:3B:6B" to "TP-Link", "78:8C:B5" to "TP-Link", "84:16:F9" to "TP-Link",
        "8C:DE:F9" to "TP-Link", "90:F6:52" to "TP-Link", "A4:2B:B0" to "TP-Link",
        "B0:4E:26" to "TP-Link", "C0:25:A5" to "TP-Link", "C0:4A:00" to "TP-Link",
        "D8:0D:17" to "TP-Link", "EC:08:6B" to "TP-Link", "F4:EC:38" to "TP-Link",
        "00:09:5B" to "Netgear", "00:0F:B5" to "Netgear", "00:14:6C" to "Netgear",
        "00:18:4D" to "Netgear", "00:1B:2F" to "Netgear", "00:1E:2A" to "Netgear",
        "00:22:3F" to "Netgear", "00:24:B2" to "Netgear", "00:26:F2" to "Netgear",
        "08:BD:43" to "Netgear", "20:4E:7F" to "Netgear", "28:C6:8E" to "Netgear",
        "44:94:FC" to "Netgear", "6C:B0:CE" to "Netgear", "9C:3D:CF" to "Netgear",
        "A0:04:60" to "Netgear", "A0:21:B7" to "Netgear", "B0:39:56" to "Netgear",
        "C0:3F:0E" to "Netgear", "C8:3A:35" to "Netgear", "E0:46:9A" to "Netgear",
        "00:13:D4" to "ASUS", "00:15:F2" to "ASUS", "00:17:31" to "ASUS",
        "00:18:F3" to "ASUS", "00:1A:92" to "ASUS", "00:1B:FC" to "ASUS",
        "00:1D:60" to "ASUS", "00:1E:8C" to "ASUS", "00:22:15" to "ASUS",
        "00:24:8C" to "ASUS", "04:92:26" to "ASUS", "08:62:66" to "ASUS",
        "10:BF:48" to "ASUS", "10:C3:7B" to "ASUS", "14:DA:E9" to "ASUS",
        "1C:87:2C" to "ASUS", "2C:56:DC" to "ASUS", "30:85:A9" to "ASUS",
        "34:97:F6" to "ASUS", "38:2C:4A" to "ASUS", "40:16:7E" to "ASUS",
        "44:D9:E7" to "ASUS", "4C:ED:FB" to "ASUS", "54:04:A6" to "ASUS",
        "58:11:22" to "ASUS", "60:45:CB" to "ASUS", "70:8B:CD" to "ASUS",
        "7C:2F:80" to "ASUS", "88:D7:F6" to "ASUS", "90:2B:34" to "ASUS",
        "9C:5C:8E" to "ASUS", "AC:22:0B" to "ASUS", "AC:9E:17" to "ASUS",
        "B0:6E:BF" to "ASUS", "C8:60:00" to "ASUS", "D0:17:C2" to "ASUS",
        "E0:3F:49" to "ASUS", "F0:79:59" to "ASUS", "FC:34:97" to "ASUS",
        "00:1A:11" to "Google", "3C:5A:B4" to "Google", "54:60:09" to "Google",
        "94:EB:2C" to "Google", "A4:77:33" to "Google", "F4:F5:D8" to "Google",
        "18:B4:30" to "Google",
        "00:FC:8B" to "Amazon", "0C:47:C9" to "Amazon", "34:D2:70" to "Amazon",
        "40:B4:CD" to "Amazon", "44:65:0D" to "Amazon", "50:DC:E7" to "Amazon",
        "68:37:E9" to "Amazon", "74:C2:46" to "Amazon", "84:D6:D0" to "Amazon",
        "A0:02:DC" to "Amazon", "AC:63:BE" to "Amazon", "B4:7C:9C" to "Amazon",
        "F0:27:2D" to "Amazon", "FC:A1:83" to "Amazon",
        "00:02:B3" to "Intel", "00:03:47" to "Intel", "00:04:23" to "Intel",
        "00:07:E9" to "Intel", "00:0C:F1" to "Intel", "00:0E:0C" to "Intel",
        "00:11:11" to "Intel", "00:12:F0" to "Intel", "00:13:02" to "Intel",
        "00:13:20" to "Intel", "00:13:CE" to "Intel", "00:13:E8" to "Intel",
        "00:15:00" to "Intel", "00:15:17" to "Intel", "00:16:6F" to "Intel",
        "00:16:76" to "Intel", "00:16:EA" to "Intel", "00:16:EB" to "Intel",
        "00:18:DE" to "Intel", "00:19:D1" to "Intel", "00:19:D2" to "Intel",
        "00:1B:77" to "Intel", "00:1C:BF" to "Intel", "00:1C:C0" to "Intel",
        "00:1D:E0" to "Intel", "00:1D:E1" to "Intel", "00:1E:64" to "Intel",
        "00:1E:65" to "Intel", "00:1E:67" to "Intel", "00:1F:3B" to "Intel",
        "00:1F:3C" to "Intel", "00:21:5C" to "Intel", "00:21:6A" to "Intel",
        "00:21:6B" to "Intel", "00:22:FA" to "Intel", "00:22:FB" to "Intel",
        "00:23:14" to "Intel", "00:24:D6" to "Intel", "00:24:D7" to "Intel",
        "00:26:C6" to "Intel", "00:26:C7" to "Intel", "00:27:0E" to "Intel",
        "00:27:10" to "Intel", "00:90:27" to "Intel", "04:CE:14" to "Intel",
        "08:11:96" to "Intel",
        "B8:27:EB" to "Raspberry Pi", "DC:A6:32" to "Raspberry Pi",
        "E4:5F:01" to "Raspberry Pi",
        "00:01:4A" to "Sony", "00:04:1F" to "Sony", "00:0A:8A" to "Sony",
        "00:13:A9" to "Sony", "00:16:FE" to "Sony", "00:19:63" to "Sony",
        "00:1A:80" to "Sony", "00:1D:BA" to "Sony", "00:1E:7C" to "Sony",
        "00:1F:A4" to "Sony", "00:21:3D" to "Sony", "00:22:4E" to "Sony",
        "00:23:4B" to "Sony", "00:24:BE" to "Sony", "00:26:86" to "Sony",
        "08:00:46" to "Sony", "30:10:B3" to "Sony", "38:EC:E4" to "Sony",
        "58:3F:54" to "Sony", "68:17:29" to "Sony", "78:66:6B" to "Sony",
        "90:2E:1C" to "Sony", "A0:8F:3C" to "Sony", "AC:9B:0A" to "Sony",
        "B4:52:7D" to "Sony", "D0:12:42" to "Sony", "D4:36:39" to "Sony",
        "E8:D3:90" to "Sony",
        "08:00:27" to "VirtualBox",
        "00:05:69" to "VMware", "00:0C:29" to "VMware", "00:1C:14" to "VMware",
        "00:50:56" to "VMware",
        "00:1C:62" to "LG", "00:1E:75" to "LG", "00:1F:6B" to "LG",
        "00:24:83" to "LG", "34:4D:F7" to "LG", "64:89:9A" to "LG",
        "78:5A:EB" to "LG", "A0:39:F7" to "LG", "AC:5F:3E" to "LG",
        "CC:1A:FA" to "LG", "DC:0B:1A" to "LG",
        "00:01:E6" to "HP", "00:02:A5" to "HP", "00:08:02" to "HP",
        "00:0B:CD" to "HP", "00:0D:9D" to "HP", "00:0E:7F" to "HP",
        "00:11:0A" to "HP", "00:11:85" to "HP", "00:12:79" to "HP",
        "00:13:21" to "HP", "00:14:C2" to "HP", "00:15:60" to "HP",
        "00:16:35" to "HP", "00:17:08" to "HP", "00:17:A4" to "HP",
        "00:18:71" to "HP", "00:18:FE" to "HP", "00:19:BB" to "HP",
        "00:1A:4B" to "HP", "00:1B:78" to "HP", "00:1C:27" to "HP",
        "00:1C:C4" to "HP", "00:1E:0B" to "HP", "00:1F:29" to "HP",
        "00:21:5A" to "HP", "00:22:64" to "HP", "00:23:7D" to "HP",
        "00:24:81" to "HP", "00:25:B3" to "HP", "00:26:55" to "HP",
        "00:06:5B" to "Dell", "00:08:74" to "Dell", "00:0B:DB" to "Dell",
        "00:0D:56" to "Dell", "00:0F:1F" to "Dell", "00:11:43" to "Dell",
        "00:12:3F" to "Dell", "00:13:72" to "Dell", "00:14:22" to "Dell",
        "00:15:C5" to "Dell", "00:18:8B" to "Dell", "00:19:B9" to "Dell",
        "00:1A:A0" to "Dell", "00:1C:23" to "Dell", "00:1D:09" to "Dell",
        "00:1E:4F" to "Dell", "00:1E:C9" to "Dell", "00:21:70" to "Dell",
        "00:21:9B" to "Dell", "00:22:19" to "Dell", "00:23:AE" to "Dell",
        "00:24:E8" to "Dell", "00:25:64" to "Dell", "00:26:B9" to "Dell"
    )

    fun vendorFromMac(mac: String): String {
        if (mac.isBlank()) return "Bilinmiyor"
        val oui = mac.uppercase().take(8)
        return OUI_VENDORS[oui] ?: "Bilinmiyor"
    }

    fun readArpTable(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        runCatching {
            File("/proc/net/arp").readLines().drop(1).forEach { line ->
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size >= 4) {
                    val mac = parts[3].uppercase()
                    if (mac != "00:00:00:00:00:00") result[parts[0]] = mac
                }
            }
        }
        return result
    }

    fun getWifiInfo(context: Context): WifiNetworkInfo? {
        return runCatching {
            @Suppress("DEPRECATION")
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val info = wifi.connectionInfo ?: return null
            @Suppress("DEPRECATION")
            val dhcp = wifi.dhcpInfo
            val ip = intToIp(info.ipAddress)
            if (ip == "0.0.0.0") return null
            val parts = ip.split(".")
            if (parts.size != 4) return null
            val ssid = info.ssid?.replace("\"", "")?.takeIf { it != "<unknown ssid>" } ?: ""
            WifiNetworkInfo(
                ssid = ssid,
                ipAddress = ip,
                subnetPrefix = parts[0] + "." + parts[1] + "." + parts[2] + ".",
                netmask = intToIp(dhcp.netmask),
                gateway = intToIp(dhcp.gateway)
            )
        }.getOrNull()
    }

    private fun intToIp(value: Int): String {
        return listOf(value and 0xFF, (value shr 8) and 0xFF, (value shr 16) and 0xFF, (value shr 24) and 0xFF)
            .joinToString(".")
    }

    private fun pingHost(ip: String): Long? {
        val start = System.nanoTime()
        val reachable = runCatching {
            InetAddress.getByName(ip).isReachable(150)
        }.getOrDefault(false)
        if (reachable) return (System.nanoTime() - start) / 1_000_000
        // ICMP kapaliysa TCP ile dene (80 / 443)
        for (port in listOf(80, 443)) {
            val t0 = System.nanoTime()
            val ok = runCatching {
                Socket().use { it.connect(InetSocketAddress(ip, port), 150) }
                true
            }.getOrDefault(false)
            if (ok) return (System.nanoTime() - t0) / 1_000_000
        }
        return null
    }

    private fun scanPorts(ip: String): List<Int> {
        val open = mutableListOf<Int>()
        for (port in COMMON_PORTS) {
            val ok = runCatching {
                Socket().use { it.connect(InetSocketAddress(ip, port), 100) }
                true
            }.getOrDefault(false)
            if (ok) open.add(port)
        }
        return open
    }

    suspend fun scan(
        subnetPrefix: String,
        ownIp: String,
        onProgress: (scanned: Int, found: Int) -> Unit,
        onDevice: (DeviceInfo) -> Unit
    ) = coroutineScope {
        val arp = withContext(Dispatchers.IO) { readArpTable() }
        val semaphore = Semaphore(48)
        val scanned = AtomicInteger(0)
        val found = AtomicInteger(0)
        val jobs = (1..254).map { host ->
            async(Dispatchers.IO) {
                val ip = "$subnetPrefix$host"
                if (ip != ownIp) {
                    semaphore.acquire()
                    try {
                        val latency = pingHost(ip)
                        if (latency != null) {
                            val mac = arp[ip] ?: ""
                            val hostname = withTimeoutOrNull(800) {
                                withContext(Dispatchers.IO) {
                                    InetAddress.getByName(ip).canonicalHostName
                                }
                            } ?: ip
                            val ports = scanPorts(ip)
                            found.incrementAndGet()
                            onDevice(
                                DeviceInfo(
                                    ip = ip,
                                    hostname = hostname,
                                    mac = mac,
                                    vendor = vendorFromMac(mac),
                                    latencyMs = latency,
                                    openPorts = ports
                                )
                            )
                        }
                    } finally {
                        semaphore.release()
                    }
                }
                val done = scanned.incrementAndGet()
                onProgress(done, found.get())
            }
        }
        jobs.awaitAll()
    }
}
