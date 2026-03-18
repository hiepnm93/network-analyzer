package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import javax.inject.Inject
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.sqrt

data class PingResult(
    val sequence: Int,
    val bytes: Int,
    val host: String,
    val ttl: Int,
    val timeMs: Double,
    val isTimeout: Boolean
)

data class PingStats(
    val sent: Int,
    val received: Int,
    val lost: Int,
    val minMs: Double,
    val avgMs: Double,
    val maxMs: Double,
    val jitterMs: Double
)

class PingEngine @Inject constructor() {

    // Matches: "64 bytes from 8.8.8.8: icmp_seq=1 ttl=118 time=12.3 ms"
    private val replyRegex = Regex(
        """(\d+) bytes from ([^:]+).*icmp_seq=(\d+).*ttl=(\d+).*time=([\d.]+)"""
    )

    fun ping(host: String, count: Int = -1, packetSize: Int = 64): Flow<PingResult> = flow {
        val args = mutableListOf("ping", "-s", packetSize.toString())
        if (count > 0) {
            args += listOf("-c", count.toString())
        }
        args += host

        val process = Runtime.getRuntime().exec(args.toTypedArray())
        var seqFallback = 0

        try {
            process.inputStream.bufferedReader().use { reader ->
                var line: String?
                while (coroutineContext.isActive) {
                    line = reader.readLine() ?: break

                    val match = replyRegex.find(line)
                    if (match != null) {
                        val (bytesStr, fromHost, seqStr, ttlStr, timeStr) = match.destructured
                        emit(
                            PingResult(
                                sequence = seqStr.toInt(),
                                bytes = bytesStr.toInt(),
                                host = fromHost.trim(),
                                ttl = ttlStr.toInt(),
                                timeMs = timeStr.toDouble(),
                                isTimeout = false
                            )
                        )
                        seqFallback++
                    } else if (line.contains("Request timeout", ignoreCase = true) ||
                        line.contains("100% packet loss", ignoreCase = true)
                    ) {
                        emit(
                            PingResult(
                                sequence = seqFallback++,
                                bytes = 0,
                                host = host,
                                ttl = 0,
                                timeMs = 0.0,
                                isTimeout = true
                            )
                        )
                    }
                }
            }
        } finally {
            process.destroy()
        }
    }.flowOn(Dispatchers.IO)

    fun calculateStats(results: List<PingResult>): PingStats {
        val sent = results.size
        val successful = results.filter { !it.isTimeout }
        val received = successful.size
        val lost = sent - received

        if (successful.isEmpty()) {
            return PingStats(
                sent = sent,
                received = 0,
                lost = lost,
                minMs = 0.0,
                avgMs = 0.0,
                maxMs = 0.0,
                jitterMs = 0.0
            )
        }

        val times = successful.map { it.timeMs }
        val minMs = times.min()
        val maxMs = times.max()
        val avgMs = times.average()

        // Jitter: mean of absolute differences between consecutive RTTs
        val jitterMs = if (times.size < 2) {
            0.0
        } else {
            times.zipWithNext { a, b -> abs(b - a) }.average()
        }

        return PingStats(
            sent = sent,
            received = received,
            lost = lost,
            minMs = minMs,
            avgMs = avgMs,
            maxMs = maxMs,
            jitterMs = jitterMs
        )
    }
}
