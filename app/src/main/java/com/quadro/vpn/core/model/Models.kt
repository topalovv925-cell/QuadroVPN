    package com.quadro.vpn.core.model

    import kotlinx.serialization.Serializable
    import java.util.UUID

    enum class ProtocolType(val displayName: String) {
        VLESS("VLESS"),
        VMESS("VMess"),
        TROJAN("Trojan"),
        SHADOWSOCKS("Shadowsocks"),
        HYSTERIA2("Hysteria2"),
        TUIC("TUIC"),
        WIREGUARD("WireGuard"),
        SSTP("SSTP"),
        OPENCONNECT("OpenConnect"),
        JSON("JSON"),
        UNKNOWN("Custom")
    }

    enum class PingDisplayMode(val label: String) {
        TIME_MS("Время (мс)"),
        INDICATOR("Индикатор"),
        BOTH("Оба"),
        DOTS("Точки")
    }

    enum class PingProtocol(val label: String) {
        QUADRO_PING("Quadro Ping"),
        TCP_CONNECT("TCP Connect"),
        HTTP_GET("HTTP GET"),
        HTTP_HEAD("HTTP HEAD")
    }

    enum class ServerSortOrder(val label: String) {
        DEFAULT("По умолчанию"),
        BY_PING("По пингу"),
        BY_NAME("По имени")
    }

    enum class ConnectionStyle(val label: String) {
        CLASSIC("Классический"),
        COMPACT("Компактный")
    }

    enum class AppThemeMode(val label: String, val subtitle: String) {
        GOLD("Золотая", "Обсидиан с золотым акцентом Quadro"),
        AUTO("Авто", "Следует за системной темой"),
        EMERALD("Изумрудная", "Тёмный лес с изумрудным акцентом"),
        LIGHT("Светлая", "Светлый режим с мягкими цветами"),
        DARK("Тёмная", "Чистый тёмный с сапфировым акцентом")
    }

    enum class PerAppProxyMode(val label: String) {
        BYPASS("Обход"),
        TUNNEL_ONLY("Только через туннель")
    }

    enum class TunnelMode(val label: String) {
        TUN_AND_PROXY("TUN + Proxy"),
        TUN_ONLY("TUN"),
        PROXY_ONLY("Proxy")
    }

    enum class IpVersionMode(val label: String) {
        AUTO("Авто"),
        IPV4("IPv4"),
        IPV6("IPv6"),
        DUAL("IPv4 + IPv6")
    }

    enum class LogLevel(val label: String) {
        NONE("Выключены"),
        ERROR("Error"),
        WARNING("Warning"),
        INFO("Info"),
        DEBUG("Debug")
    }

    enum class ConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        DISCONNECTING
    }

    @Serializable
    data class ServerConfig(
        val id: String = UUID.randomUUID().toString(),
        val providerId: String,
        val name: String,
        val countryCode: String = "UN",
        val protocol: String = ProtocolType.VLESS.name,
        val transport: String = "TCP",
        val security: String = "REALITY",
        val formatBadge: String = "JSON",
        val host: String = "",
        val port: Int = 443,
        val rawUri: String = "",
        val rawJson: String? = null,
        val pingMs: Int? = null,          // null = not tested, -1 = unreachable (n/a)
        val isFavorite: Boolean = false
    )

    @Serializable
    data class ProviderProfile(
        val id: String = UUID.randomUUID().toString(),
        val name: String,
        val subscriptionUrl: String? = null,
        val showOnHome: Boolean = true,
        val keepExpanded: Boolean = true,
        val supportUrl: String? = null,
        val websiteUrl: String? = null,
        val announcement: String? = null,
        val usedBytes: Long = 0L,
        val totalBytes: Long = 0L,        // 0 = unlimited
        val expireTimestampSec: Long? = null,
        val lastUpdatedMillis: Long = System.currentTimeMillis(),
        val customIntervalEnabled: Boolean = false,
        val updateIntervalMinutes: Int = 60,
        val pingDisplayMode: String = PingDisplayMode.TIME_MS.name,
        val pingProtocol: String = PingProtocol.QUADRO_PING.name,
        val pingUrl: String = "https://www.gstatic.com/generate_204",
        val sortOrder: String = ServerSortOrder.DEFAULT.name,
        val connectionStyle: String = ConnectionStyle.CLASSIC.name,
        val tunnelDnsOverride: String = ""
    )

    @Serializable
    data class RoutingRule(
        val id: String = UUID.randomUUID().toString(),
        val name: String,
        val action: String = "DIRECT",    // DIRECT, PROXY, BLOCK
        val domains: List<String> = emptyList(),
        val ips: List<String> = emptyList(),
        val enabled: Boolean = true
    )

    @Serializable
    data class RoutingProfile(
        val id: String = UUID.randomUUID().toString(),
        val name: String,
        val description: String = "",
        val rules: List<RoutingRule> = emptyList()
    )

    @Serializable
    data class AppSettings(
        // Per-app proxy
        val perAppEnabled: Boolean = false,
        val perAppMode: String = PerAppProxyMode.BYPASS.name,
        val hideSystemApps: Boolean = true,
        val selectedAppPackages: Set<String> = emptySet(),

        // Appearance
        val themeMode: String = AppThemeMode.GOLD.name,
        val materialYou: Boolean = false,
        val amoledBlack: Boolean = false,
        val festiveDecor: Boolean = true,
        val textScale: Float = 1.0f,
        val connectionStyle: String = ConnectionStyle.CLASSIC.name,
        val pinConnectButton: Boolean = true,
        val languageCode: String = "auto",
        val appIconId: String = "default",
        val hapticFeedback: Boolean = true,

        // Connection
        val tileShowServerAndStatus: Boolean = true,
        val autoConnectOnLaunch: Boolean = false,
        val autoConnectOnBoot: Boolean = false,
        val killSwitch: Boolean = false,
        val allowLan: Boolean = true,
        val hotspotAccess: Boolean = false,
        val lanViaProxy: Boolean = false,

        // Tunnel
        val tunnelMode: String = TunnelMode.TUN_AND_PROXY.name,
        val routingProfilesEnabled: Boolean = true,
        val activeRoutingProfileId: String = "default_smart",
        val speedInNotification: Boolean = false,
        val keepDeviceAwake: Boolean = false,
        val fragmentationEnabled: Boolean = false,
        val muxEnabled: Boolean = false,
        val ipVersionMode: String = IpVersionMode.AUTO.name,
        val tunnelDns: String = "Внутренний (скрытый)",
        val tunnelMtu: String = "Авто",
        val memoryLimitMb: Int = 100,
        val unlimitedMemory: Boolean = false,
        val hideIconProxyOnly: Boolean = false,
        val socksAuthEnabled: Boolean = true,
        val socksUsername: String = "quadro_user",
        val socksPassword: String = "qdr_9x4k2m8p",
        val socksAddress: String = "127.0.0.1",
        val socksPort: Int = 10808,
        val blockUdp: Boolean = false,
        val httpProxyAuth: Boolean = true,
        val routeOnly: Boolean = true,

        // Providers global
        val autoUpdateProviders: Boolean = true,
        val globalUpdateIntervalMinutes: Int = 120,
        val notifyOnUpdate: Boolean = false,
        val updateOnLaunch: Boolean = true,
        val pingOnLaunch: Boolean = false,
        val pingOnUpdate: Boolean = false,
        val sendHwid: Boolean = true,
        val userAgent: String = "Quadro/1.0.0/android",
        val globalSortOrder: String = ServerSortOrder.DEFAULT.name,

        // Ping global
        val globalPingProtocol: String = PingProtocol.QUADRO_PING.name,
        val globalPingUrl: String = "https://www.gstatic.com/generate_204",
        val globalPingDisplayMode: String = PingDisplayMode.TIME_MS.name,

        // Performance & Advanced
        val disconnectOnLock: Boolean = false,
        val showMemoryMonitor: Boolean = false,
        val idleTimeoutSec: Int = 300,
        val maxTcpConnections: Int = 256,
        val maxUdpConnections: Int = 128,
        val trafficSniffing: Boolean = true,
        val excludedCidrs: List<String> = listOf("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16"),

        // Debug & Logs
        val logLevel: String = LogLevel.INFO.name,
        val logRetentionHours: Int = 1
    )

    @Serializable
    data class TunnelLogEntry(
        val id: Long,
        val timestamp: String,
        val level: String,
        val tag: String,
        val message: String
    )

    @Serializable
    data class QuadroBackupBundle(
        val version: Int = 1,
        val exportedAtMillis: Long = System.currentTimeMillis(),
        val providers: List<ProviderProfile> = emptyList(),
        val servers: List<ServerConfig> = emptyList(),
        val routingProfiles: List<RoutingProfile> = emptyList(),
        val settings: AppSettings = AppSettings()
    )
    