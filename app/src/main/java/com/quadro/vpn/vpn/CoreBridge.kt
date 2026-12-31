package com.quadro.vpn.vpn

import android.content.Context
import com.quadro.vpn.core.model.LogLevel
import com.quadro.vpn.core.storage.TunnelLogStore
import go.Seq
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray

object CoreBridge {
    private var controller: CoreController? = null
    @Volatile
    private var initialized = false

    val isRunning: Boolean
        get() = runCatching { controller?.isRunning == true }.getOrDefault(false)

    private val callbackHandler = object : CoreCallbackHandler {
        override fun startup(): Long {
            TunnelLogStore.log(LogLevel.INFO, "CORE", "Xray-core started")
            return 0L
        }

        override fun shutdown(): Long {
            TunnelLogStore.log(LogLevel.INFO, "CORE", "Xray-core stopped")
            return 0L
        }

        override fun onEmitStatus(p0: Long, p1: String?): Long {
            if (!p1.isNullOrBlank()) {
                TunnelLogStore.log(LogLevel.INFO, "CORE", p1)
            }
            return 0L
        }
    }

    fun init(context: Context) {
        if (initialized) return
        runCatching {
            Seq.setContext(context.applicationContext)
            Libv2ray.initCoreEnv(context.filesDir.absolutePath, "")
            if (controller == null) {
                controller = Libv2ray.newCoreController(callbackHandler)
            }
            initialized = true
            TunnelLogStore.log(LogLevel.INFO, "CORE", "Loaded Xray version: ${Libv2ray.checkVersionX()}")
        }.onFailure { err ->
            TunnelLogStore.log(LogLevel.ERROR, "CORE", "Core init failed: ${err.message}")
        }
    }

    fun startCore(xrayJsonConfig: String, tunFd: Int?): Result<Unit> {
        return runCatching {
            val ctrl = controller ?: Libv2ray.newCoreController(callbackHandler).also { controller = it }
            TunnelLogStore.log(
                LogLevel.INFO,
                "CORE",
                "Starting Xray-core (config=${xrayJsonConfig.length} bytes, tunFd=${tunFd ?: -1})"
            )
            ctrl.startLoop(xrayJsonConfig, tunFd ?: -1)
        }
    }

    fun measureOutboundDelay(xrayJsonConfig: String, testUrl: String = "https://www.gstatic.com/generate_204"): Int {
        return runCatching {
            val ms = Libv2ray.measureOutboundDelay(xrayJsonConfig, testUrl.ifBlank { "https://www.gstatic.com/generate_204" })
            if (ms > 0L) ms.toInt() else -1
        }.getOrDefault(-1)
    }

    fun stopCore() {
        runCatching {
            if (controller?.isRunning == true) {
                controller?.stopLoop()
            }
        }.onFailure { err ->
            TunnelLogStore.log(LogLevel.WARNING, "CORE", "Stop error: ${err.message}")
        }
    }
}
