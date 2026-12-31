    package com.quadro.vpn.ui

    import android.app.Application
    import android.content.Intent
    import android.net.VpnService
    import android.os.Build
    import android.provider.Settings
    import androidx.lifecycle.AndroidViewModel
    import androidx.lifecycle.viewModelScope
    import com.quadro.vpn.core.model.*
    import com.quadro.vpn.core.network.PingEngine
    import com.quadro.vpn.core.network.SubscriptionFetcher
    import com.quadro.vpn.core.parser.ConfigParser
    import com.quadro.vpn.core.storage.QuadroRepository
    import com.quadro.vpn.core.storage.TunnelLogStore
    import com.quadro.vpn.core.util.AppIconManager
    import com.quadro.vpn.vpn.CoreBridge
    import com.quadro.vpn.vpn.QuadroVpnService
    import kotlinx.coroutines.Job
    import kotlinx.coroutines.withTimeoutOrNull
    import kotlinx.coroutines.async
    import kotlinx.coroutines.awaitAll
    import kotlinx.coroutines.flow.*
    import kotlinx.coroutines.launch
    import kotlinx.serialization.encodeToString
    import kotlinx.serialization.json.Json
    import java.security.MessageDigest
    import java.util.UUID

    class QuadroViewModel(app: Application) : AndroidViewModel(app) {

        private val repo = QuadroRepository(app)
        private val json = Json { encodeDefaults = true }

        val settings: StateFlow<AppSettings> = repo.settingsFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

        val providers: StateFlow<List<ProviderProfile>> = repo.providersFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

        private val _livePingOverrides = MutableStateFlow<Map<String, Int>>(emptyMap())
        private var pingJob: Job? = null

        val servers: StateFlow<List<ServerConfig>> = combine(repo.serversFlow, _livePingOverrides) { list, overrides ->
            if (overrides.isEmpty()) list else list.map { srv -> overrides[srv.id]?.let { srv.copy(pingMs = it) } ?: srv }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

        val selectedServerId: StateFlow<String?> = repo.selectedServerIdFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        val routingProfiles: StateFlow<List<RoutingProfile>> = repo.routingProfilesFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, QuadroRepository.defaultRoutingProfiles())

        val connectionState: StateFlow<ConnectionState> = QuadroVpnService.state
        val speedText: StateFlow<String> = QuadroVpnService.speedText
        val connectedSince: StateFlow<Long?> = QuadroVpnService.connectedSinceMillis
        val logs: StateFlow<List<TunnelLogEntry>> = TunnelLogStore.logs

        private val _snackbarMessage = MutableSharedFlow<String>()
        val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

        private val _isBusy = MutableStateFlow(false)
        val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _pingingServerIds = MutableStateFlow<Set<String>>(emptySet())
    val pingingServerIds: StateFlow<Set<String>> = _pingingServerIds.asStateFlow()

        private val _vpnPermissionRequest = MutableSharedFlow<Intent>()
        val vpnPermissionRequest: SharedFlow<Intent> = _vpnPermissionRequest.asSharedFlow()

        val deviceHwid: String by lazy {
            val raw = Settings.Secure.getString(app.contentResolver, Settings.Secure.ANDROID_ID)
                ?: "${Build.MANUFACTURER}-${Build.MODEL}"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            val hex = digest.joinToString("") { "%02X".format(it) }.take(32)
            "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20, 28)}"
        }

        fun updateSettings(transform: (AppSettings) -> AppSettings) {
            viewModelScope.launch {
                val updated = transform(settings.value)
                repo.saveSettings(updated)
            }
        }

        fun selectServer(serverId: String) {
            viewModelScope.launch {
                repo.saveSelectedServerId(serverId)
                if (connectionState.value == ConnectionState.CONNECTED) {
                    connectSelected()
                }
            }
        }

        fun toggleConnection() {
        TunnelLogStore.log(LogLevel.INFO, "TUNNEL_VM", "Button tapped (state=${connectionState.value}, servers=${servers.value.size})")
            when (connectionState.value) {
                ConnectionState.CONNECTED, ConnectionState.CONNECTING -> disconnect()
                ConnectionState.DISCONNECTED -> connectSelected()
                ConnectionState.DISCONNECTING -> Unit
            }
        }

        fun connectSelected() {
            val target = servers.value.find { it.id == selectedServerId.value } ?: servers.value.firstOrNull()
            if (target == null) {
                notify("Сначала импортируйте конфиг или подписку")
                return
            }
            viewModelScope.launch {
                if (selectedServerId.value != target.id) repo.saveSelectedServerId(target.id)
                val prepareIntent = VpnService.prepare(getApplication())
                if (prepareIntent != null && !settings.value.hideIconProxyOnly) {
                    _vpnPermissionRequest.emit(prepareIntent)
                } else {
                    startVpnServiceInternal(target)
                }
            }
        }

        fun onVpnPermissionGranted() {
            val target = servers.value.find { it.id == selectedServerId.value } ?: servers.value.firstOrNull() ?: return
            startVpnServiceInternal(target)
        }

        private fun startVpnServiceInternal(server: ServerConfig) {
            val ctx = getApplication<Application>()
            val provider = providers.value.find { it.id == server.providerId }
            val activeRouting = routingProfiles.value.find { it.id == settings.value.activeRoutingProfileId }
            val intent = Intent(ctx, QuadroVpnService::class.java).apply {
                action = QuadroVpnService.ACTION_START
                putExtra(QuadroVpnService.EXTRA_SERVER_JSON, json.encodeToString(server))
                putExtra(QuadroVpnService.EXTRA_SETTINGS_JSON, json.encodeToString(settings.value))
                activeRouting?.let { putExtra(QuadroVpnService.EXTRA_ROUTING_JSON, json.encodeToString(it)) }
                putExtra(QuadroVpnService.EXTRA_DNS_OVERRIDE, provider?.tunnelDnsOverride.orEmpty())
            }
            runCatching {
            TunnelLogStore.log(LogLevel.INFO, "TUNNEL_VM", "Starting service for ${server.name} (${server.protocol} ${server.transport} ${server.security})")
            ctx.startForegroundService(intent)
        }.onFailure { err ->
            TunnelLogStore.log(LogLevel.ERROR, "TUNNEL_VM", "startForegroundService failed: ${err.message}")
            notify("Ошибка запуска VPN-сервиса: ${err.message}")
        }
        }

        fun disconnect() {
            val ctx = getApplication<Application>()
            ctx.startService(Intent(ctx, QuadroVpnService::class.java).setAction(QuadroVpnService.ACTION_STOP))
        }

        fun importInput(rawInput: String) {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) {
                notify("Вставьте ссылку, подписку или конфиг")
                return
            }
            viewModelScope.launch {
                _isBusy.value = true
                try {
                    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                        val result = SubscriptionFetcher.fetchSubscription(
                            url = trimmed,
                            userAgent = settings.value.userAgent,
                            hwid = if (settings.value.sendHwid) deviceHwid else null
                        )
                        result.onSuccess { fetched ->
                            val newProviders = providers.value.filterNot { it.id == fetched.provider.id } + fetched.provider
                            val newServers = servers.value.filterNot { it.providerId == fetched.provider.id } + fetched.servers
                            repo.saveProviders(newProviders)
                            repo.saveServers(newServers)
                            if (selectedServerId.value == null && fetched.servers.isNotEmpty()) {
                                repo.saveSelectedServerId(fetched.servers.first().id)
                            }
                            TunnelLogStore.log(
                                LogLevel.INFO,
                                "SUBFETCH",
                                "Imported '${fetched.provider.name}' (${fetched.servers.size} servers) in ${fetched.durationMs}ms"
                            )
                            notify("Добавлено серверов: ${fetched.servers.size}")
                        }.onFailure { err ->
                            TunnelLogStore.log(LogLevel.ERROR, "SUBFETCH", "Failed to fetch subscription: ${err.message}")
                            notify("Ошибка загрузки подписки: ${err.message}")
                        }
                    } else {
                        val manualProvider = providers.value.find { it.subscriptionUrl == null && it.name == "Мои конфиги" }
                            ?: ProviderProfile(
                                id = UUID.randomUUID().toString(),
                                name = "Мои конфиги",
                                subscriptionUrl = null
                            )
                        val parsed = ConfigParser.parseBulk(trimmed, manualProvider.id)
                        if (parsed.isEmpty()) {
                            notify("Не удалось распознать формат конфигурации")
                        } else {
                            val updatedProviders = if (providers.value.any { it.id == manualProvider.id }) {
                                providers.value.map {
                                    if (it.id == manualProvider.id) it.copy(lastUpdatedMillis = System.currentTimeMillis()) else it
                                }
                            } else {
                                providers.value + manualProvider
                            }
                            val updatedServers = servers.value + parsed
                            repo.saveProviders(updatedProviders)
                            repo.saveServers(updatedServers)
                            if (selectedServerId.value == null) {
                                repo.saveSelectedServerId(parsed.first().id)
                            }
                            TunnelLogStore.log(LogLevel.INFO, "IMPORT", "Imported ${parsed.size} config(s)")
                            notify("Импортировано конфигов: ${parsed.size}")
                        }
                    }
                } finally {
                    _pingingServerIds.value = emptySet()
                    _isBusy.value = false
                }
            }
        }

        fun addManualProtocolServer(
            protocol: ProtocolType,
            name: String,
            host: String,
            port: Int,
            username: String,
            password: String
        ) {
            if (host.isBlank()) {
                notify("Укажите адрес сервера")
                return
            }
            val scheme = if (protocol == ProtocolType.SSTP) "sstp" else "openconnect"
            val authPart = if (username.isNotBlank()) "$username:$password@" else ""
            val uri = "$scheme://$authPart$host:$port#${name.ifBlank { host }}"
            importInput(uri)
        }

        fun refreshProvider(providerId: String) {
            val provider = providers.value.find { it.id == providerId } ?: return
            val url = provider.subscriptionUrl
            if (url.isNullOrBlank()) {
                notify("Локальный провайдер не требует обновления по URL")
                return
            }
            viewModelScope.launch {
                _isBusy.value = true
                try {
                    SubscriptionFetcher.fetchSubscription(
                        url = url,
                        existingProvider = provider,
                        userAgent = settings.value.userAgent,
                        hwid = if (settings.value.sendHwid) deviceHwid else null
                    ).onSuccess { fetched ->
                        repo.saveProviders(providers.value.map { if (it.id == providerId) fetched.provider else it })
                        repo.saveServers(servers.value.filterNot { it.providerId == providerId } + fetched.servers)
                        TunnelLogStore.log(LogLevel.INFO, "SUBFETCH", "Updated '${fetched.provider.name}': ${fetched.servers.size} servers")
                        notify("Обновлено: ${fetched.provider.name} (${fetched.servers.size})")
                        if (settings.value.pingOnUpdate) pingProvider(providerId)
                    }.onFailure { err ->
                        TunnelLogStore.log(LogLevel.ERROR, "SUBFETCH", "Update failed: ${err.message}")
                        notify("Ошибка обновления: ${err.message}")
                    }
                } finally {
                    _isBusy.value = false
                }
            }
        }

        fun refreshAllProviders() {
            providers.value.filter { !it.subscriptionUrl.isNullOrBlank() }.forEach { refreshProvider(it.id) }
        }

        fun updateProvider(updated: ProviderProfile) {
            viewModelScope.launch {
                repo.saveProviders(providers.value.map { if (it.id == updated.id) updated else it })
                notify("Настройки провайдера сохранены")
            }
        }

        fun deleteProvider(providerId: String) {
            viewModelScope.launch {
                repo.saveProviders(providers.value.filterNot { it.id == providerId })
                val remaining = servers.value.filterNot { it.providerId == providerId }
                repo.saveServers(remaining)
                if (remaining.none { it.id == selectedServerId.value }) {
                    repo.saveSelectedServerId(remaining.firstOrNull()?.id)
                }
                notify("Провайдер удалён")
            }
        }

        fun pingProvider(providerId: String? = null) {
            pingJob?.cancel()
            pingJob = viewModelScope.launch {
                _isBusy.value = true
                CoreBridge.init(getApplication())
                val targetList = if (providerId == null) servers.value else servers.value.filter { it.providerId == providerId }
                val targetIds = targetList.map { it.id }.toSet()
                _pingingServerIds.value = targetIds
                try {
                    val provider = providerId?.let { id -> providers.value.find { it.id == id } }
                    val protoName = provider?.pingProtocol ?: settings.value.globalPingProtocol
                    val proto = runCatching { PingProtocol.valueOf(protoName) }.getOrDefault(PingProtocol.QUADRO_PING)
                    val url = provider?.pingUrl ?: settings.value.globalPingUrl

                    val results = targetList.map { srv ->
                        async {
                            val ms = withTimeoutOrNull(4500L) {
                                PingEngine.pingServer(srv, proto, url, timeoutMs = 3500)
                            } ?: -1
                            _livePingOverrides.update { it + (srv.id to ms) }
                            _pingingServerIds.update { it - srv.id }
                            srv.id to ms
                        }
                    }.awaitAll().toMap()

                    val updated = repo.serversFlow.first().map { srv ->
                        results[srv.id]?.let { srv.copy(pingMs = it) } ?: srv
                    }
                    repo.saveServers(updated)
                    _livePingOverrides.value = emptyMap()
                    TunnelLogStore.log(LogLevel.INFO, "PING", "Tested ${results.size} server(s) via ${proto.label}")
                    notify("Пинг завершён (${results.size})")
                } finally {
                    _pingingServerIds.value = emptySet()
                    _isBusy.value = false
                }
            }
        }

        fun regenerateSocksCredentials() {
            val randomSuffix = UUID.randomUUID().toString().replace("-", "").take(7)
            val randomPass = UUID.randomUUID().toString().replace("-", "").take(12)
            updateSettings {
                it.copy(socksUsername = "quadro_$randomSuffix", socksPassword = randomPass)
            }
            notify("Логин и пароль SOCKS5 обновлены")
        }

        fun selectAppIcon(iconId: String) {
            AppIconManager.applyIcon(getApplication(), iconId)
            updateSettings { it.copy(appIconId = iconId) }
            notify("Иконка приложения изменена")
        }

        fun resetSettings() {
            viewModelScope.launch {
                repo.resetAllSettings()
                notify("Настройки сброшены по умолчанию")
            }
        }

        fun buildBackupJson(): String =
            repo.exportBackupJson(providers.value, servers.value, routingProfiles.value, settings.value)

        fun restoreBackup(rawJson: String) {
            viewModelScope.launch {
                repo.parseBackupJson(rawJson).onSuccess { bundle ->
                    repo.saveProviders(bundle.providers)
                    repo.saveServers(bundle.servers)
                    repo.saveRoutingProfiles(bundle.routingProfiles.ifEmpty { QuadroRepository.defaultRoutingProfiles() })
                    val newPass = UUID.randomUUID().toString().replace("-", "").take(12)
                    repo.saveSettings(bundle.settings.copy(socksPassword = newPass))
                    notify("Восстановлено: ${bundle.providers.size} провайдеров, ${bundle.servers.size} серверов")
                }.onFailure {
                    notify("Ошибка чтения файла резервной копии")
                }
            }
        }

        fun handleDeepLink(uri: android.net.Uri) {
            if (uri.scheme != "quadro") return
            when (uri.host?.lowercase()) {
                "connect", "open" -> connectSelected()
                "disconnect", "close" -> disconnect()
                "toggle" -> toggleConnection()
                "import" -> {
                    val b64 = uri.path?.removePrefix("/").orEmpty()
                    val decoded = ConfigParser.decodeBase64Safe(b64) ?: b64
                    importInput(decoded)
                }
                "add" -> {
                    val targetUrl = uri.path?.removePrefix("/").orEmpty()
                    importInput(targetUrl)
                }
                "routing" -> {
                    notify("Профиль маршрутизации получен по ссылке")
                }
            }
        }

        fun notify(msg: String) {
            viewModelScope.launch { _snackbarMessage.emit(msg) }
        }
    }
    