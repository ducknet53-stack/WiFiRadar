package com.ducknet53.wifiradar.speed

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Gercek olcumler: TCP ping, Cloudflare hiz testi uclarina karsi
 * indirme ve yukleme. Hicbir deger uydurulmaz; basarisizlikta -1 doner.
 */
object SpeedTester {

    private val PING_HOSTS = listOf(
        "8.8.8.8" to 53,
        "1.1.1.1" to 53,
        "8.8.4.4" to 53
    )

    suspend fun pingAverage(rounds: Int = 4): Double = withContext(Dispatchers.IO) {
        val samples = mutableListOf<Long>()
        repeat(rounds) {
            for ((host, port) in PING_HOSTS) {
                val t0 = System.nanoTime()
                val ok = runCatching {
                    Socket().use { it.connect(InetSocketAddress(host, port), 1500) }
                    true
                }.getOrDefault(false)
                if (ok) samples.add((System.nanoTime() - t0) / 1_000_000)
            }
        }
        if (samples.isEmpty()) -1.0 else samples.average()
    }

    suspend fun downloadMbps(onSpeed: (Double) -> Unit): Double = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://speed.cloudflare.com/__down?bytes=20000000")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 20000
            conn.requestMethod = "GET"
            conn.connect()
            val buffer = ByteArray(32 * 1024)
            var totalBytes = 0L
            val startNs = System.nanoTime()
            var lastReportNs = startNs
            BufferedInputStream(conn.inputStream).use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    totalBytes += read
                    val nowNs = System.nanoTime()
                    val elapsedSec = (nowNs - startNs) / 1_000_000_000.0
                    if (elapsedSec > 0 && nowNs - lastReportNs > 200_000_000) {
                        onSpeed(totalBytes * 8.0 / elapsedSec / 1_000_000.0)
                        lastReportNs = nowNs
                    }
                    if (elapsedSec > 15.0) break
                }
            }
            conn.disconnect()
            val elapsedSec = (System.nanoTime() - startNs) / 1_000_000_000.0
            if (totalBytes == 0L || elapsedSec <= 0) -1.0
            else totalBytes * 8.0 / elapsedSec / 1_000_000.0
        }.getOrDefault(-1.0)
    }

    suspend fun uploadMbps(onSpeed: (Double) -> Unit): Double = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://speed.cloudflare.com/__up")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 5000
            conn.readTimeout = 20000
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/octet-stream")
            conn.setChunkedStreamingMode(64 * 1024)
            conn.connect()
            val chunk = Random.nextBytes(64 * 1024)
            val totalToSend = 8L * 1024 * 1024
            var sent = 0L
            val startNs = System.nanoTime()
            var lastReportNs = startNs
            BufferedOutputStream(conn.outputStream).use { output ->
                while (sent < totalToSend) {
                    val toWrite = minOf(chunk.size.toLong(), totalToSend - sent).toInt()
                    output.write(chunk, 0, toWrite)
                    sent += toWrite
                    val nowNs = System.nanoTime()
                    val elapsedSec = (nowNs - startNs) / 1_000_000_000.0
                    if (elapsedSec > 0 && nowNs - lastReportNs > 200_000_000) {
                        onSpeed(sent * 8.0 / elapsedSec / 1_000_000.0)
                        lastReportNs = nowNs
                    }
                    if (elapsedSec > 15.0) break
                }
                output.flush()
            }
            // Sunucu cevabini bekle (yuklemenin tamamlandigini dogrular)
            runCatching { conn.responseCode }
            conn.disconnect()
            val elapsedSec = (System.nanoTime() - startNs) / 1_000_000_000.0
            if (sent == 0L || elapsedSec <= 0) -1.0
            else sent * 8.0 / elapsedSec / 1_000_000.0
        }.getOrDefault(-1.0)
    }
}
