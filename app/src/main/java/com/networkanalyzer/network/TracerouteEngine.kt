package com.networkanalyzer.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

data class TracerouteHop(
    val hopNumber: Int,
    val ip: String,
    val hostname: String,
    val timeMs: Double,
    val isTimeout: Boolean
)

class TracerouteEngine @Inject constructor() {

    // Matches: "  1  192.168.1.1  1.234 ms"
    private val hopRegex = Regex("""^\s*(\d+)\s+(\S+)\s+([\d.]+)\s+ms""")

    // Matches: "  2  * * *" or "  2  *"
    private val timeoutRegex = Regex("""^\s*(\d+)\s+\*""")

    fun trace(
        host: String,
        maxHops: Int = 30,
        protocol: String = "ICMP"
    ): Flow<TracerouteHop> = flow {
        val protocolFlag = when (protocol.uppercase()) {
            "UDP" -> "-U"
            "TCP" -> "-T"
            else  -> "-I"   // ICMP default
        }

        val cmd = "traceroute $protocolFlag -m $maxHops -n -w 2 $host"
        val process = Runtime.getRuntime().exec(cmd)

        try {
            process.inputStream.bufferedReader().use { reader ->
                var line: String?
                while (coroutineContext.isActive) {
                    line = reader.readLine() ?: break

                    val hopMatch = hopRegex.find(line)
                    if (hopMatch != null) {
                        val (hopStr, ip, timeStr) = hopMatch.destructured
                        emit(
                            TracerouteHop(
                                hopNumber = hopStr.toInt(),
                                ip = ip,
                                hostname = ip,
                                timeMs = timeStr.toDouble(),
                                isTimeout = false
                            )
                        )
                        continue
                    }

                    val timeoutMatch = timeoutRegex.find(line)
                    if (timeoutMatch != null) {
                        val (hopStr) = timeoutMatch.destructured
                        emit(
                            TracerouteHop(
                                hopNumber = hopStr.toInt(),
                                ip = "",
                                hostname = "",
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
}
