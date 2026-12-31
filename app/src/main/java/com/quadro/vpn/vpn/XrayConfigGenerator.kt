package com.quadro.vpn.vpn

import android.net.Uri
import android.util.Base64
import com.quadro.vpn.core.model.AppSettings
import com.quadro.vpn.core.model.RoutingProfile
import com.quadro.vpn.core.model.ServerConfig
import kotlinx.serialization.json.*

object XrayConfigGenerator {
    private val prettyJson = Json { prettyPrint = true }

    private val privateCidrs = listOf(
        "10.0.0.0/8",
        "172.16.0.0/12",
        "192.168.0.0/16",
        "127.0.0.0/8",
        "169.254.0.0/16",
        "fc00::/7",
        "fe80::/10"
    )

    private fun expandIpEntries(entries: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (raw in entries) {
            val item = raw.trim()
            if (item.isBlank()) continue
            when {
                item.equals("geoip:private", ignoreCase = true) -> out.addAll(privateCidrs)
                item.startsWith("geoip:", ignoreCase = true) -> {
                    // geoip.dat is not bundled; skip unsupported geoip tags to prevent Xray startup failure
                }
                else -> out.add(item)
            }
        }
        return out.distinct()
    }

    private fun sanitizeDomains(entries: List<String>): List<String> {
        return entries.map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("geosite:", ignoreCase = true) }
            .distinct()
    }

    fun generateForPing(server: ServerConfig, settings: AppSettings = AppSettings()): String {
        if (!server.rawJson.isNullOrBlank()) return server.rawJson
        val root = buildJsonObject {
            putJsonObject("log") {
                put("loglevel", "none")
            }
            putJsonArray("inbounds") {}
            putJsonArray("outbounds") {
                add(buildProxyOutbound(server, settings))
                addJsonObject {
                    put("tag", "direct")
                    put("protocol", "freedom")
                }
            }
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root)
    }

    fun generate(
        server: ServerConfig,
        settings: AppSettings,
        routingProfile: RoutingProfile?,
        dnsOverride: String = "",
        enableTun: Boolean = true
    ): String {
        if (!server.rawJson.isNullOrBlank()) return server.rawJson

        val listenAddr = if (settings.hotspotAccess) "0.0.0.0" else settings.socksAddress
        val socksPort = settings.socksPort
        val httpPort = socksPort + 1
        val mtu = settings.tunnelMtu.toIntOrNull()?.coerceIn(1280, 9000) ?: 1500

        val dnsServers = buildJsonArray {
            val effectiveDns = dnsOverride.ifBlank { settings.tunnelDns }
            when {
                effectiveDns.startsWith("http") || effectiveDns.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$")) -> add(effectiveDns)
                effectiveDns.contains("Cloudflare") -> add("1.1.1.1")
                effectiveDns.contains("Google") -> add("8.8.8.8")
                effectiveDns.contains("AdGuard") -> add("94.140.14.14")
                else -> {
                    add("1.1.1.1")
                    add("8.8.8.8")
                }
            }
        }

        val root = buildJsonObject {
            putJsonObject("log") {
                put("loglevel", settings.logLevel.lowercase())
            }
            putJsonObject("dns") {
                put("servers", dnsServers)
            }
            putJsonArray("inbounds") {
                if (enableTun) {
                    addJsonObject {
                        put("tag", "tun")
                        put("port", 0)
                        put("protocol", "tun")
                        putJsonObject("settings") {
                            put("name", "xray0")
                            put("MTU", mtu)
                        }
                        putJsonObject("sniffing") {
                            put("enabled", settings.trafficSniffing)
                            put("routeOnly", settings.routeOnly)
                            putJsonArray("destOverride") {
                                add("http")
                                add("tls")
                                add("quic")
                            }
                        }
                    }
                }
                addJsonObject {
                    put("tag", "socks")
                    put("port", socksPort)
                    put("listen", listenAddr)
                    put("protocol", "socks")
                    putJsonObject("sniffing") {
                        put("enabled", settings.trafficSniffing)
                        put("routeOnly", settings.routeOnly)
                        putJsonArray("destOverride") {
                            add("http")
                            add("tls")
                            add("quic")
                        }
                    }
                    putJsonObject("settings") {
                        put("udp", !settings.blockUdp)
                        if (settings.socksAuthEnabled && settings.socksPassword.isNotBlank()) {
                            put("auth", "password")
                            putJsonArray("accounts") {
                                addJsonObject {
                                    put("user", settings.socksUsername)
                                    put("pass", settings.socksPassword)
                                }
                            }
                        } else {
                            put("auth", "noauth")
                        }
                    }
                }
                addJsonObject {
                    put("tag", "http")
                    put("port", httpPort)
                    put("listen", listenAddr)
                    put("protocol", "http")
                    if (settings.hotspotAccess && settings.httpProxyAuth && settings.socksPassword.isNotBlank()) {
                        putJsonObject("settings") {
                            putJsonArray("accounts") {
                                addJsonObject {
                                    put("user", settings.socksUsername)
                                    put("pass", settings.socksPassword)
                                }
                            }
                        }
                    }
                }
            }
            putJsonArray("outbounds") {
                add(buildProxyOutbound(server, settings))
                addJsonObject {
                    put("tag", "direct")
                    put("protocol", "freedom")
                    if (settings.fragmentationEnabled) {
                        putJsonObject("settings") {
                            putJsonObject("fragment") {
                                put("packets", "tlshello")
                                put("length", "10-20")
                                put("interval", "10-20")
                            }
                        }
                    }
                }
                addJsonObject {
                    put("tag", "block")
                    put("protocol", "blackhole")
                }
            }
            putJsonObject("routing") {
                put("domainStrategy", "AsIs")
                putJsonArray("rules") {
                    if (settings.allowLan && !settings.lanViaProxy) {
                        val lanIps = expandIpEntries(settings.excludedCidrs)
                        if (lanIps.isNotEmpty()) {
                            addJsonObject {
                                put("type", "field")
                                putJsonArray("ip") {
                                    lanIps.forEach { add(it) }
                                }
                                put("outboundTag", "direct")
                            }
                        }
                    }
                    if (settings.routingProfilesEnabled && routingProfile != null) {
                        routingProfile.rules.filter { it.enabled }.forEach { rule ->
                            val cleanDomains = sanitizeDomains(rule.domains)
                            val cleanIps = expandIpEntries(rule.ips)
                            if (cleanDomains.isNotEmpty() || cleanIps.isNotEmpty()) {
                                addJsonObject {
                                    put("type", "field")
                                    if (cleanDomains.isNotEmpty()) {
                                        putJsonArray("domain") { cleanDomains.forEach { add(it) } }
                                    }
                                    if (cleanIps.isNotEmpty()) {
                                        putJsonArray("ip") { cleanIps.forEach { add(it) } }
                                    }
                                    put("outboundTag", rule.action.lowercase())
                                }
                            }
                        }
                    }
                }
            }
            putJsonObject("policy") {
                putJsonObject("levels") {
                    putJsonObject("0") {
                        put("connIdle", settings.idleTimeoutSec)
                    }
                }
            }
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root)
    }

    private fun decodeBase64Safe(value: String): String {
        return runCatching {
            val padded = value.replace('-', '+').replace('_', '/')
            val bytes = Base64.decode(padded, Base64.DEFAULT)
            String(bytes, Charsets.UTF_8)
        }.getOrDefault(value)
    }

    private fun buildHysteria2Outbound(server: ServerConfig): JsonObject {
        val uri = runCatching { Uri.parse(server.rawUri) }.getOrNull()
        val auth = uri?.userInfo ?: ""
        val sni = uri?.getQueryParameter("sni")?.takeIf { it.isNotBlank() }
            ?: uri?.getQueryParameter("peer")?.takeIf { it.isNotBlank() }
            ?: server.host
        val insecure = uri?.getQueryParameter("insecure")?.let { it == "1" || it.equals("true", ignoreCase = true) } == true ||
            uri?.getQueryParameter("allowInsecure")?.let { it == "1" || it.equals("true", ignoreCase = true) } == true
        val obfs = uri?.getQueryParameter("obfs")?.lowercase().orEmpty()
        val obfsPassword = uri?.getQueryParameter("obfs-password").orEmpty()
        val alpnParam = uri?.getQueryParameter("alpn")

        return buildJsonObject {
            put("tag", "proxy")
            put("protocol", "hysteria")
            putJsonObject("settings") {
                put("version", 2)
                put("address", server.host)
                put("port", server.port)
            }
            putJsonObject("streamSettings") {
                put("network", "hysteria")
                put("security", "tls")
                putJsonObject("tlsSettings") {
                    put("serverName", sni)
                    putJsonArray("alpn") {
                        if (!alpnParam.isNullOrBlank()) {
                            alpnParam.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { add(it) }
                        } else {
                            add("h3")
                        }
                    }
                    if (insecure) {
                        put("allowInsecure", true)
                    }
                }
                putJsonObject("hysteriaSettings") {
                    put("version", 2)
                    if (auth.isNotBlank()) {
                        put("auth", auth)
                    }
                }
                if (obfs == "salamander" && obfsPassword.isNotBlank()) {
                    putJsonObject("finalmask") {
                        putJsonArray("udp") {
                            addJsonObject {
                                put("type", "salamander")
                                putJsonObject("settings") {
                                    put("password", obfsPassword)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun buildProxyOutbound(server: ServerConfig, settings: AppSettings): JsonObject {
        val proto = server.protocol.lowercase()

        // Native Xray-core v26.11.9 Hysteria2 outbound
        if (proto == "hysteria2" || proto == "hysteria" || proto == "hy2") {
            return buildHysteria2Outbound(server)
        }

        // Special handling for vmess://<base64-json>
        if (proto == "vmess" && server.rawUri.startsWith("vmess://", ignoreCase = true)) {
            val decoded = decodeBase64Safe(server.rawUri.removePrefix("vmess://").substringBefore("#"))
            val vmessObj = runCatching { Json.parseToJsonElement(decoded).jsonObject }.getOrNull()
            if (vmessObj != null) {
                val addr = vmessObj["add"]?.jsonPrimitive?.contentOrNull ?: server.host
                val port = vmessObj["port"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: server.port
                val id = vmessObj["id"]?.jsonPrimitive?.contentOrNull ?: ""
                val net = vmessObj["net"]?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty().ifBlank { "tcp" }
                val tls = vmessObj["tls"]?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty().ifBlank { "none" }
                val sni = vmessObj["sni"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: vmessObj["host"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: addr
                val path = vmessObj["path"]?.jsonPrimitive?.contentOrNull ?: "/"
                val hostHeader = vmessObj["host"]?.jsonPrimitive?.contentOrNull ?: ""

                return buildJsonObject {
                    put("tag", "proxy")
                    put("protocol", "vmess")
                    putJsonObject("settings") {
                        putJsonArray("vnext") {
                            addJsonObject {
                                put("address", addr)
                                put("port", port)
                                putJsonArray("users") {
                                    addJsonObject {
                                        put("id", id)
                                        put("alterId", vmessObj["aid"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0)
                                        put("security", vmessObj["scy"]?.jsonPrimitive?.contentOrNull ?: "auto")
                                    }
                                }
                            }
                        }
                    }
                    putJsonObject("streamSettings") {
                        put("network", net)
                        put("security", tls)
                        if (tls == "tls") {
                            putJsonObject("tlsSettings") {
                                put("serverName", sni)
                                put("fingerprint", vmessObj["fp"]?.jsonPrimitive?.contentOrNull ?: "chrome")
                            }
                        }
                        if (net == "ws") {
                            putJsonObject("wsSettings") {
                                put("path", path)
                                if (hostHeader.isNotBlank()) {
                                    putJsonObject("headers") { put("Host", hostHeader) }
                                }
                            }
                        } else if (net == "grpc") {
                            putJsonObject("grpcSettings") {
                                put("serviceName", path)
                            }
                        }
                    }
                }
            }
        }

        val uri = runCatching { Uri.parse(server.rawUri) }.getOrNull()
        val userInfo = uri?.userInfo ?: ""
        val net = (uri?.getQueryParameter("type") ?: server.transport).lowercase().ifBlank { "tcp" }
        val sec = (uri?.getQueryParameter("security") ?: server.security).lowercase().ifBlank { "none" }
        val sni = uri?.getQueryParameter("sni")?.takeIf { it.isNotBlank() }
            ?: uri?.getQueryParameter("peer")?.takeIf { it.isNotBlank() }
            ?: server.host
        val fp = uri?.getQueryParameter("fp")?.takeIf { it.isNotBlank() } ?: "chrome"

        return buildJsonObject {
            put("tag", "proxy")
            put("protocol", proto)
            putJsonObject("settings") {
                when (proto) {
                    "trojan" -> {
                        putJsonArray("servers") {
                            addJsonObject {
                                put("address", server.host)
                                put("port", server.port)
                                put("password", userInfo)
                            }
                        }
                    }
                    "shadowsocks" -> {
                        val decodedInfo = if (userInfo.contains(":")) userInfo else decodeBase64Safe(userInfo)
                        val method = decodedInfo.substringBefore(":").ifBlank { "aes-256-gcm" }
                        val pass = decodedInfo.substringAfter(":", "")
                        putJsonArray("servers") {
                            addJsonObject {
                                put("address", server.host)
                                put("port", server.port)
                                put("method", method)
                                put("password", pass)
                            }
                        }
                    }
                    else -> {
                        putJsonArray("vnext") {
                            addJsonObject {
                                put("address", server.host)
                                put("port", server.port)
                                putJsonArray("users") {
                                    addJsonObject {
                                        put("id", userInfo)
                                        put("encryption", uri?.getQueryParameter("encryption") ?: "none")
                                        if (proto == "vmess") {
                                            put("alterId", 0)
                                            put("security", "auto")
                                        }
                                        uri?.getQueryParameter("flow")?.takeIf { it.isNotBlank() }?.let { put("flow", it) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            putJsonObject("streamSettings") {
                put("network", net)
                put("security", sec)
                if (sec == "reality") {
                    putJsonObject("realitySettings") {
                        put("serverName", sni)
                        put("publicKey", uri?.getQueryParameter("pbk") ?: "")
                        put("shortId", uri?.getQueryParameter("sid") ?: "")
                        put("fingerprint", fp)
                        uri?.getQueryParameter("spx")?.takeIf { it.isNotBlank() }?.let { put("spiderX", it) }
                    }
                } else if (sec == "tls") {
                    putJsonObject("tlsSettings") {
                        put("serverName", sni)
                        put("fingerprint", fp)
                        val alpnParam = uri?.getQueryParameter("alpn")
                        if (!alpnParam.isNullOrBlank()) {
                            putJsonArray("alpn") {
                                alpnParam.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { add(it) }
                            }
                        }
                        if (uri?.getQueryParameter("allowInsecure") == "1" || uri?.getQueryParameter("insecure") == "1") {
                            put("allowInsecure", true)
                        }
                    }
                }
                when (net) {
                    "ws" -> {
                        putJsonObject("wsSettings") {
                            put("path", uri?.getQueryParameter("path") ?: "/")
                            uri?.getQueryParameter("host")?.takeIf { it.isNotBlank() }?.let { h ->
                                putJsonObject("headers") { put("Host", h) }
                            }
                        }
                    }
                    "grpc" -> {
                        putJsonObject("grpcSettings") {
                            put("serviceName", uri?.getQueryParameter("serviceName") ?: "")
                            uri?.getQueryParameter("mode")?.takeIf { it.isNotBlank() }?.let { put("multiMode", it == "multi") }
                        }
                    }
                    "httpupgrade" -> {
                        putJsonObject("httpupgradeSettings") {
                            put("path", uri?.getQueryParameter("path") ?: "/")
                            uri?.getQueryParameter("host")?.takeIf { it.isNotBlank() }?.let { put("host", it) }
                        }
                    }
                    "xhttp", "splithttp" -> {
                        putJsonObject("xhttpSettings") {
                            put("path", uri?.getQueryParameter("path") ?: "/")
                            uri?.getQueryParameter("host")?.takeIf { it.isNotBlank() }?.let { put("host", it) }
                            uri?.getQueryParameter("mode")?.takeIf { it.isNotBlank() }?.let { put("mode", it) }
                        }
                    }
                }
            }
            if (settings.muxEnabled && proto != "vless" && proto != "hysteria" && proto != "hysteria2") {
                putJsonObject("mux") {
                    put("enabled", true)
                    put("concurrency", 8)
                }
            }
        }
    }
}
