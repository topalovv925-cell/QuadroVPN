    package com.quadro.vpn.vpn

    import android.app.Notification
    import android.app.NotificationChannel
    import android.app.NotificationManager
    import android.app.PendingIntent
import android.content.pm.ServiceInfo
    import android.content.BroadcastReceiver
    import android.content.Context
    import android.content.Intent
    import android.content.IntentFilter
    import android.net.TrafficStats
    import android.net.VpnService
    import android.os.Build
    import android.os.ParcelFileDescriptor
    import android.os.PowerManager
    import androidx.core.app.NotificationCompat
    import com.quadro.vpn.MainActivity
    import com.quadro.vpn.R
    import com.quadro.vpn.core.model.*
    import com.quadro.vpn.core.storage.TunnelLogStore
    import kotlinx.coroutines.*
    import kotlinx.coroutines.flow.MutableStateFlow
    import kotlinx.coroutines.flow.StateFlow
    import kotlinx.coroutines.flow.asStateFlow
    import kotlinx.serialization.json.Json

    class QuadroVpnService : VpnService() {

        private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var vpnInterface: ParcelFileDescriptor? = null
        private var wakeLock: PowerManager.WakeLock? = null
        private var statsJob: Job? = null
        private var screenOffReceiver: BroadcastReceiver? = null
        private val json = Json { ignoreUnknownKeys = true }

        companion object {
            const val ACTION_START = "com.quadro.vpn.ACTION_START"
            const val ACTION_STOP = "com.quadro.vpn.ACTION_STOP"
            const val EXTRA_SERVER_JSON = "server_json"
            const val EXTRA_SETTINGS_JSON = "settings_json"
            const val EXTRA_ROUTING_JSON = "routing_json"
            const val EXTRA_DNS_OVERRIDE = "dns_override"

            private const val CHANNEL_ID = "quadro_vpn_channel"
            private const val NOTIF_ID = 1042

            private val _state = MutableStateFlow(ConnectionState.DISCONNECTED)
            val state: StateFlow<ConnectionState> = _state.asStateFlow()

            private val _activeServerName = MutableStateFlow<String?>(null)
            val activeServerName: StateFlow<String?> = _activeServerName.asStateFlow()

            private val _connectedSinceMillis = MutableStateFlow<Long?>(null)
            val connectedSinceMillis: StateFlow<Long?> = _connectedSinceMillis.asStateFlow()

            private val _speedText = MutableStateFlow("↓ 0 KB/s · ↑ 0 KB/s")
            val speedText: StateFlow<String> = _speedText.asStateFlow()
        }

        override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
            when (intent?.action) {
                ACTION_STOP -> {
                    stopTunnel()
                    return START_NOT_STICKY
                }
                ACTION_START -> {
                    val serverStr = intent.getStringExtra(EXTRA_SERVER_JSON)
                    val settingsStr = intent.getStringExtra(EXTRA_SETTINGS_JSON)
                    val routingStr = intent.getStringExtra(EXTRA_ROUTING_JSON)
                    val dnsOverride = intent.getStringExtra(EXTRA_DNS_OVERRIDE).orEmpty()

                    val server = serverStr?.let { runCatching { json.decodeFromString<ServerConfig>(it) }.getOrNull() }
                    val settings = settingsStr?.let { runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull() }
                        ?: AppSettings()
                    val routing = routingStr?.let { runCatching { json.decodeFromString<RoutingProfile>(it) }.getOrNull() }

                    if (server != null) {
                        startTunnel(server, settings, routing, dnsOverride)
                    }
                }
            }
            return START_STICKY
        }

        private fun startTunnel(
            server: ServerConfig,
            settings: AppSettings,
            routing: RoutingProfile?,
            dnsOverride: String
        ) {
            _state.value = ConnectionState.CONNECTING
            _activeServerName.value = server.name
            createNotificationChannel()
            TunnelLogStore.log(LogLevel.INFO, "SERVICE", "startTunnel: ${server.name} (${server.protocol}/${server.transport}/${server.security})")
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIF_ID, buildNotification("Подключение к ${server.name}..."), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, buildNotification("Подключение к ${server.name}..."))
            }
        }.onFailure { err ->
            TunnelLogStore.log(LogLevel.ERROR, "SERVICE", "startForeground failed: ${err.message}")
        }

            serviceScope.launch {
                try {
                    var tunFd: Int? = null
                    val proxyOnly = settings.hideIconProxyOnly || settings.tunnelMode == TunnelMode.PROXY_ONLY.name

                    if (!proxyOnly) {
                        val builder = Builder()
                            .setSession("Quadro — ${server.name}")
                            .setMtu(settings.tunnelMtu.toIntOrNull() ?: 1500)
                            .addAddress("10.26.0.2", 30)
                            .addRoute("0.0.0.0", 0)
                            .addDnsServer(resolveDnsIp(dnsOverride.ifBlank { settings.tunnelDns }))

                        if (settings.ipVersionMode == IpVersionMode.IPV6.name || settings.ipVersionMode == IpVersionMode.DUAL.name) {
                            builder.addAddress("fd26::2", 126)
                            builder.addRoute("::", 0)
                        }

                        // Per-App Proxy routing
                        if (settings.perAppEnabled && settings.selectedAppPackages.isNotEmpty()) {
                            if (settings.perAppMode == PerAppProxyMode.BYPASS.name) {
                                settings.selectedAppPackages.forEach { pkg ->
                                    runCatching { builder.addDisallowedApplication(pkg) }
                                }
                                runCatching { builder.addDisallowedApplication(packageName) }
                            } else {
                                settings.selectedAppPackages.forEach { pkg ->
                                    if (pkg != packageName) runCatching { builder.addAllowedApplication(pkg) }
                                }
                            }
                        } else {
                            runCatching { builder.addDisallowedApplication(packageName) }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            builder.setMetered(false)
                        }

                        vpnInterface = builder.establish()
                        tunFd = vpnInterface?.fd
                    }

                    if (settings.keepDeviceAwake) {
                        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "QuadroVPN::TunnelWakeLock")
                        wakeLock?.acquire(10 * 60 * 60 * 1000L)
                    }

                    if (settings.disconnectOnLock) {
                        registerScreenOffReceiver()
                    }

                    val xrayJson = XrayConfigGenerator.generate(server, settings, routing, dnsOverride, !proxyOnly)
CoreBridge.init(this@QuadroVpnService)
                    CoreBridge.startCore(xrayJson, tunFd).getOrThrow()

                    _state.value = ConnectionState.CONNECTED
                    _connectedSinceMillis.value = System.currentTimeMillis()
                    TunnelLogStore.log(
                        LogLevel.INFO,
                        "TUNNEL",
                        "Connected to ${server.name} (${server.protocol} · ${server.host}:${server.port})"
                    )
                    updateNotification("Подключено: ${server.name}")
                    startTrafficMonitor(server.name, settings.speedInNotification)
                    QuadroTileService.requestTileUpdate(this@QuadroVpnService)
                } catch (e: Exception) {
                    TunnelLogStore.log(LogLevel.ERROR, "TUNNEL", "Connection failed: ${e.message}")
                    stopTunnel()
                }
            }
        }

        private fun startTrafficMonitor(serverName: String, showSpeedInNotif: Boolean) {
            statsJob?.cancel()
            statsJob = serviceScope.launch {
                var lastRx = TrafficStats.getTotalRxBytes()
                var lastTx = TrafficStats.getTotalTxBytes()
                while (isActive && _state.value == ConnectionState.CONNECTED) {
                    delay(1500)
                    val rx = TrafficStats.getTotalRxBytes()
                    val tx = TrafficStats.getTotalTxBytes()
                    val downKb = ((rx - lastRx).coerceAtLeast(0L) / 1024L * 1000L / 1500L)
                    val upKb = ((tx - lastTx).coerceAtLeast(0L) / 1024L * 1000L / 1500L)
                    lastRx = rx
                    lastTx = tx
                    val formatted = "↓ ${downKb} KB/s · ↑ ${upKb} KB/s"
                    _speedText.value = formatted
                    if (showSpeedInNotif) {
                        updateNotification("$serverName · $formatted")
                    }
                }
            }
        }

        private fun stopTunnel() {
            if (_state.value == ConnectionState.DISCONNECTED && vpnInterface == null) return
            _state.value = ConnectionState.DISCONNECTING
            statsJob?.cancel()
            unregisterScreenOffReceiver()
            CoreBridge.stopCore()
            runCatching { vpnInterface?.close() }
            vpnInterface = null
            runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
            wakeLock = null
            _state.value = ConnectionState.DISCONNECTED
            _connectedSinceMillis.value = null
            _speedText.value = "↓ 0 KB/s · ↑ 0 KB/s"
            TunnelLogStore.log(LogLevel.INFO, "TUNNEL", "Tunnel disconnected")
            QuadroTileService.requestTileUpdate(this)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }

        private fun registerScreenOffReceiver() {
            unregisterScreenOffReceiver()
            screenOffReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                        TunnelLogStore.log(LogLevel.INFO, "POWER", "Screen locked — disconnecting tunnel")
                        stopTunnel()
                    }
                }
            }
            registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
        }

        private fun unregisterScreenOffReceiver() {
            screenOffReceiver?.let { runCatching { unregisterReceiver(it) } }
            screenOffReceiver = null
        }

        private fun resolveDnsIp(dns: String): String = when {
            dns.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$")) -> dns
            dns.contains("Google") -> "8.8.8.8"
            dns.contains("AdGuard") -> "94.140.14.14"
            else -> "1.1.1.1"
        }

        private fun createNotificationChannel() {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Quadro VPN",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }

        private fun buildNotification(text: String): Notification {
            val openIntent = PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val stopIntent = PendingIntent.getService(
                this, 1, Intent(this, QuadroVpnService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            return NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_quadro_tile)
                .setContentTitle("Quadro VPN")
                .setContentText(text)
                .setOngoing(true)
                .setContentIntent(openIntent)
                .addAction(0, "Отключить", stopIntent)
                .build()
        }

        private fun updateNotification(text: String) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(NOTIF_ID, buildNotification(text))
        }

        override fun onDestroy() {
            stopTunnel()
            serviceScope.cancel()
            super.onDestroy()
        }
    }
    
