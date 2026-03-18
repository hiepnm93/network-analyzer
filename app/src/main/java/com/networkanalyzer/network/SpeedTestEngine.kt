package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import javax.inject.Inject
import kotlin.math.sqrt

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

class SpeedTestEngine @Inject constructor(
    private val client: OkHttpClient
) {
    companion object {
        private const val CLOUDFLARE_DOWN = "https://speed.cloudflare.com/__down"
        private const val CLOUDFLARE_UP   = "https://speed.cloudflare.com/__up"
        private const val DOWNLOAD_BYTES  = 25_000_000L   // 25 MB
        private const val UPLOAD_BYTES    = 10_000_000    // 10 MB
        private const val PING_REPS       = 5
    }

    fun runDirectTest(): Flow<SpeedTestProgress> = flow {
        // ── PING phase ─────────────────────────────────────────────────────────
        val rtts = mutableListOf<Double>()
        repeat(PING_REPS) { i ->
            val t0 = System.nanoTime()
            try {
                val req = Request.Builder()
                    .url("$CLOUDFLARE_DOWN?bytes=1")
                    .head()
                    .build()
                client.newCall(req).execute().use { /* just need the response */ }
            } catch (_: Exception) { }
            val rtt = (System.nanoTime() - t0) / 1_000_000.0
            rtts.add(rtt)
            val avgSoFar = rtts.average()
            emit(SpeedTestProgress(
                phase = SpeedTestPhase.PING,
                speedMbps = 0.0,
                progressPercent = ((i + 1) * 100 / PING_REPS),
                pingMs = avgSoFar
            ))
        }

        val pingMs = rtts.average()
        val jitterMs = if (rtts.size > 1) {
            val mean = pingMs
            val variance = rtts.map { (it - mean) * (it - mean) }.average()
            sqrt(variance)
        } else 0.0

        // ── DOWNLOAD phase ──────────────────────────────────────────────────────
        val downloadMbps: Double = try {
            val req = Request.Builder()
                .url("$CLOUDFLARE_DOWN?bytes=$DOWNLOAD_BYTES")
                .get()
                .build()
            val t0 = System.nanoTime()
            var bytesRead = 0L
            client.newCall(req).execute().use { response ->
                val body = response.body
                if (body != null) {
                    val buf = ByteArray(65_536)
                    val source = body.byteStream()
                    while (true) {
                        val n = source.read(buf)
                        if (n == -1) break
                        bytesRead += n
                        val elapsed = (System.nanoTime() - t0) / 1_000_000_000.0
                        if (elapsed > 0) {
                            val mbps = (bytesRead * 8.0) / (elapsed * 1_000_000.0)
                            val pct = ((bytesRead.toDouble() / DOWNLOAD_BYTES) * 100).toInt().coerceIn(0, 99)
                            emit(SpeedTestProgress(
                                phase = SpeedTestPhase.DOWNLOAD,
                                speedMbps = mbps,
                                progressPercent = pct,
                                pingMs = pingMs,
                                jitterMs = jitterMs
                            ))
                        }
                    }
                }
            }
            val totalElapsed = (System.nanoTime() - t0) / 1_000_000_000.0
            if (totalElapsed > 0) (bytesRead * 8.0) / (totalElapsed * 1_000_000.0) else 0.0
        } catch (_: Exception) { 0.0 }

        emit(SpeedTestProgress(
            phase = SpeedTestPhase.DOWNLOAD,
            speedMbps = downloadMbps,
            progressPercent = 100,
            pingMs = pingMs,
            jitterMs = jitterMs
        ))

        // ── UPLOAD phase ────────────────────────────────────────────────────────
        val uploadMbps: Double = try {
            var uploadedBytes = 0L
            val t0 = System.nanoTime()
            val progressBody = object : RequestBody() {
                override fun contentType() = "application/octet-stream".toMediaType()
                override fun contentLength() = UPLOAD_BYTES.toLong()
                override fun writeTo(sink: BufferedSink) {
                    val chunk = ByteArray(65_536)
                    var remaining = UPLOAD_BYTES
                    while (remaining > 0) {
                        val toWrite = minOf(chunk.size, remaining)
                        sink.write(chunk, 0, toWrite)
                        uploadedBytes += toWrite
                        remaining -= toWrite
                    }
                }
            }
            val uploadReq = Request.Builder()
                .url(CLOUDFLARE_UP)
                .post(progressBody)
                .build()

            client.newCall(uploadReq).execute().use { /* consume */ }
            val totalElapsed = (System.nanoTime() - t0) / 1_000_000_000.0
            if (totalElapsed > 0) (UPLOAD_BYTES * 8.0) / (totalElapsed * 1_000_000.0) else 0.0
        } catch (_: Exception) { 0.0 }

        emit(SpeedTestProgress(
            phase = SpeedTestPhase.UPLOAD,
            speedMbps = uploadMbps,
            progressPercent = 100,
            pingMs = pingMs,
            jitterMs = jitterMs
        ))

        // ── COMPLETE ────────────────────────────────────────────────────────────
        emit(SpeedTestProgress(
            phase = SpeedTestPhase.COMPLETE,
            speedMbps = downloadMbps,
            progressPercent = 100,
            pingMs = pingMs,
            jitterMs = jitterMs
        ))
    }.flowOn(Dispatchers.IO)
}
