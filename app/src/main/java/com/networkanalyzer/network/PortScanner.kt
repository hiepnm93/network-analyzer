package com.networkanalyzer.network

import com.networkanalyzer.util.PortServiceMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import javax.inject.Inject

enum class PortState { OPEN, CLOSED, FILTERED }

data class PortResult(
    val port: Int,
    val state: PortState,
    val serviceName: String,
    val responseTimeMs: Long = 0
)

class PortScanner @Inject constructor() {

    fun scan(
        host: String,
        ports: List<Int>,
        timeoutMs: Int = 500,
        concurrency: Int = 50
    ): Flow<Pair<Int, PortResult>> = flow {
        val total = ports.size
        var scanned = 0

        val dispatcher = Dispatchers.IO.limitedParallelism(concurrency)

        ports.chunked(concurrency).forEach { chunk ->
            val results = withContext(dispatcher) {
                chunk.map { port ->
                    async {
                        scanPort(host, port, timeoutMs)
                    }
                }.awaitAll()
            }

            for (result in results) {
                scanned++
                val progress = ((scanned * 100) / total).coerceIn(0, 100)
                emit(Pair(progress, result))
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun scanPort(host: String, port: Int, timeoutMs: Int): PortResult {
        val serviceName = PortServiceMap.getServiceName(port)
        return try {
            val start = System.currentTimeMillis()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            val elapsed = System.currentTimeMillis() - start
            PortResult(port = port, state = PortState.OPEN, serviceName = serviceName, responseTimeMs = elapsed)
        } catch (e: ConnectException) {
            PortResult(port = port, state = PortState.CLOSED, serviceName = serviceName)
        } catch (e: SocketTimeoutException) {
            PortResult(port = port, state = PortState.FILTERED, serviceName = serviceName)
        } catch (e: Exception) {
            PortResult(port = port, state = PortState.FILTERED, serviceName = serviceName)
        }
    }

    fun getPortRange(
        scanType: String,
        customStart: Int = 1,
        customEnd: Int = 1024
    ): List<Int> = when (scanType) {
        "common" -> PortServiceMap.commonPorts
        "well-known" -> (1..1024).toList()
        "all" -> (1..65535).toList()
        "custom" -> (customStart.coerceIn(1, 65535)..customEnd.coerceIn(1, 65535)).toList()
        else -> PortServiceMap.commonPorts
    }
}
