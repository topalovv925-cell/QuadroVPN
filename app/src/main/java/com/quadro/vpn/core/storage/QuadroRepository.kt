    package com.quadro.vpn.core.storage

    import android.content.Context
    import androidx.datastore.preferences.core.edit
    import androidx.datastore.preferences.core.stringPreferencesKey
    import androidx.datastore.preferences.preferencesDataStore
    import com.quadro.vpn.core.model.*
    import kotlinx.coroutines.flow.Flow
    import kotlinx.coroutines.flow.map
    import kotlinx.serialization.encodeToString
    import kotlinx.serialization.json.Json

    private val Context.dataStore by preferencesDataStore(name = "quadro_prefs")

    class QuadroRepository(private val context: Context) {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

        private val KEY_SETTINGS = stringPreferencesKey("settings_json")
        private val KEY_PROVIDERS = stringPreferencesKey("providers_json")
        private val KEY_SERVERS = stringPreferencesKey("servers_json")
        private val KEY_SELECTED_SERVER = stringPreferencesKey("selected_server_id")
        private val KEY_ROUTING_PROFILES = stringPreferencesKey("routing_profiles_json")

        val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
            prefs[KEY_SETTINGS]?.let {
                runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull()
            } ?: AppSettings()
        }

        val providersFlow: Flow<List<ProviderProfile>> = context.dataStore.data.map { prefs ->
            prefs[KEY_PROVIDERS]?.let {
                runCatching { json.decodeFromString<List<ProviderProfile>>(it) }.getOrNull()
            } ?: emptyList()
        }

        val serversFlow: Flow<List<ServerConfig>> = context.dataStore.data.map { prefs ->
            prefs[KEY_SERVERS]?.let {
                runCatching { json.decodeFromString<List<ServerConfig>>(it) }.getOrNull()
            } ?: emptyList()
        }

        val selectedServerIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
            prefs[KEY_SELECTED_SERVER]
        }

        val routingProfilesFlow: Flow<List<RoutingProfile>> = context.dataStore.data.map { prefs ->
            prefs[KEY_ROUTING_PROFILES]?.let {
                runCatching { json.decodeFromString<List<RoutingProfile>>(it) }.getOrNull()
            } ?: defaultRoutingProfiles()
        }

        suspend fun saveSettings(settings: AppSettings) {
            context.dataStore.edit { it[KEY_SETTINGS] = json.encodeToString(settings) }
        }

        suspend fun saveProviders(providers: List<ProviderProfile>) {
            context.dataStore.edit { it[KEY_PROVIDERS] = json.encodeToString(providers) }
        }

        suspend fun saveServers(servers: List<ServerConfig>) {
            context.dataStore.edit { it[KEY_SERVERS] = json.encodeToString(servers) }
        }

        suspend fun saveSelectedServerId(id: String?) {
            context.dataStore.edit {
                if (id == null) it.remove(KEY_SELECTED_SERVER) else it[KEY_SELECTED_SERVER] = id
            }
        }

        suspend fun saveRoutingProfiles(profiles: List<RoutingProfile>) {
            context.dataStore.edit { it[KEY_ROUTING_PROFILES] = json.encodeToString(profiles) }
        }

        suspend fun resetAllSettings() {
            context.dataStore.edit {
                it[KEY_SETTINGS] = json.encodeToString(AppSettings())
            }
        }

        fun exportBackupJson(
            providers: List<ProviderProfile>,
            servers: List<ServerConfig>,
            routingProfiles: List<RoutingProfile>,
            settings: AppSettings
        ): String {
            // Strip SOCKS5 password as required for security
            val sanitizedSettings = settings.copy(socksPassword = "")
            val bundle = QuadroBackupBundle(
                providers = providers,
                servers = servers,
                routingProfiles = routingProfiles,
                settings = sanitizedSettings
            )
            return json.encodeToString(bundle)
        }

        fun parseBackupJson(raw: String): Result<QuadroBackupBundle> = runCatching {
            json.decodeFromString<QuadroBackupBundle>(raw)
        }

        companion object {
            fun defaultRoutingProfiles(): List<RoutingProfile> = listOf(
                RoutingProfile(
                    id = "default_smart",
                    name = "Умная маршрутизация",
                    description = "Локальные сети и российские домены напрямую, остальной трафик через туннель",
                    rules = listOf(
                        RoutingRule(
                            name = "Локальные адреса (LAN)",
                            action = "DIRECT",
                            ips = listOf("geoip:private", "10.0.0.0/8", "192.168.0.0/16")
                        ),
                        RoutingRule(
                            name = "Локальные домены (.ru / .рф)",
                            action = "DIRECT",
                            domains = listOf("geosite:category-ru", "domain:.ru")
                        ),
                        RoutingRule(
                            name = "Блокировка рекламы",
                            action = "BLOCK",
                            domains = listOf("geosite:category-ads-all")
                        )
                    )
                ),
                RoutingProfile(
                    id = "global_proxy",
                    name = "Весь трафик (Global)",
                    description = "Направлять весь трафик через VPN-туннель, кроме LAN",
                    rules = listOf(
                        RoutingRule(name = "LAN", action = "DIRECT", ips = listOf("geoip:private"))
                    )
                )
            )
        }
    }
    