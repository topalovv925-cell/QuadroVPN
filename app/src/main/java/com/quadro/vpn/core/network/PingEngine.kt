package com.quadro.vpn.core.network

import com.quadro.vpn.core.model.PingProtocol
import com.quadro.vpn.core.model.ServerConfig
import com.quadro.vpn.vpn.CoreBridge
import com.quadro.vpn.vpn.XrayConfigGenerator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object PingEngine {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val xrayPingExecutor = Executors.newCachedThreadPool { r ->
        Thread(r, "quadro-xray-ping").apply { isDaemon = true }
    }

    suspend fun pingServer(
        server: ServerConfig,
        protocol: PingProtocol,
        testUrl: String = "https://www.gstatic.com/generate_204",
        timeoutMs: Int = 3500
    ): Int = withContext(Dispatchers.IO) {
        if (server.host.isBlank() || server.host == "custom.json") return@withContext -1
        val protoLower = server.protocol.lowercase()
        val effectiveUrl = testUrl.ifBlank { "https://www.gstatic.com/generate_204" }

        // Hysteria2 / QUIC / UDP protocols cannot be tested with TCP connect; use Xray real outbound delay with hard 4s timeout
        if (protoLower == "hysteria2" || protoLower == "hysteria" || protoLower == "hy2") {
            return@withContext xrayDelayPing(server, effectiveUrl, timeoutMs.coerceAtLeast(4000).toLong())
        }

        return@withContext when (protocol) {
            PingProtocol.TCP_CONNECT, PingProtocol.QUADRO_PING -> tcpPing(server.host, server.port, timeoutMs)
            PingProtocol.HTTP_GET -> httpPing(effectiveUrl, "GET")
            PingProtocol.HTTP_HEAD -> httpPing(effectiveUrl, "HEAD")
        }
    }

    private suspend fun xrayDelayPing(server: ServerConfig, testUrl: String, timeoutMs: Long): Int {
        val deferred = CompletableDeferred<Int>()
        xrayPingExecutor.execute {
            val ms = runCatching {
                val cfg = XrayConfigGenerator.generateForPing(server)
                CoreBridge.measureOutboundDelay(cfg, testUrl)
            }.getOrDefault(-1)
            deferred.complete(ms)
        }
        return withTimeoutOrNull(timeoutMs) { deferred.await() } ?: -1
    }

    private fun tcpPing(host: String, port: Int, timeoutMs: Int): Int {
        return try {
            val start = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            -1
        }
    }

    private fun httpPing(url: String, method: String): Int {
        return try {
            val start = System.nanoTime()
            val req = Request.Builder().url(url).method(method, null).build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 204) {
                    ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
                } else -1
            }
        } catch (_: Exception) {
            -1
        }
    }
}
