    package com.quadro.vpn.vpn

    import com.quadro.vpn.core.model.LogLevel
    import com.quadro.vpn.core.storage.TunnelLogStore

    /**
     * Bridge to native Xray-core / sing-box AAR (e.g. AndroidLibXrayLite).
     * Drop libxray.aar into app/libs/ and invoke its start/stop methods here.
     */
    object CoreBridge {
        @Volatile
        var isRunning: Boolean = false
            private set

        fun startCore(xrayJsonConfig: String, tunFd: Int?): Result<Unit> {
            return runCatching {
                TunnelLogStore.log(
                    LogLevel.INFO,
                    "CORE",
                    "Starting QuadroCore engine (config=${xrayJsonConfig.length} bytes, tunFd=${tunFd ?: "proxy-only"})"
                )
                // Hook for native library when libxray.aar is placed in app/libs/:
                // Libv2ray.newV2RayPoint(...).runLoop(...)
                isRunning = true
            }
        }

        fun stopCore() {
            if (isRunning) {
                TunnelLogStore.log(LogLevel.INFO, "CORE", "Stopping QuadroCore engine")
                isRunning = false
            }
        }
    }
    