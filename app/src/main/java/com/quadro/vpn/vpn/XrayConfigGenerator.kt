    package com.quadro.vpn.vpn

    import android.net.Uri
    import com.quadro.vpn.core.model.AppSettings
    import com.quadro.vpn.core.model.RoutingProfile
    import com.quadro.vpn.core.model.ServerConfig
    import kotlinx.serialization.json.*

    object XrayConfigGenerator {
        private val prettyJson = Json { prettyPrint = true }

        fun generate(
            server: ServerConfig,
            settings: AppSettings,
            routingProfile: RoutingProfile?,
            dnsOverride: String = ""
        ): String {
            if (!server.rawJson.isNullOrBlank()) return server.rawJson

            val listenAddr = if (settings.hotspotAccess) "0.0.0.0" else settings.socksAddress
            val socksPort = settings.socksPort
            val httpPort = socksPort + 1

            val dnsServers = buildJsonArray {
                val effectiveDns = dnsOverride.ifBlank { settings.tunnelDns }
                when {
                    effectiveDns.startsWith("http") || effectiveDns.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$")) -> add(effectiveDns)
                    effectiveDns.contains("Cloudflare") -> add("1.1.1.1")
                    effectiveDns.contains("Google") -> add("8.8.8.8")
                    effectiveDns.contains("AdGuard") -> add("94.140.14.14")
                    else -> {
                        add("https+local://1.1.1.1/dns-query")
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
                    addJsonObject {
                        put("tag", "socks")
                        put("port", socksPort)
                        put("listen", listenAddr)
                        put("protocol", "socks")
                        putJsonObject("sniffing") {
                            put("enabled", settings.trafficSniffing)
                            put("routeOnly", settings.routeOnly)
                            putJsonArray("destOverride") {
                                add("http"); add("tls"); add("quic")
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
                    put("domainStrategy", "IPIfNonMatch")
                    putJsonArray("rules") {
                        if (settings.allowLan && !settings.lanViaProxy) {
                            addJsonObject {
                                put("type", "field")
                                putJsonArray("ip") {
                                    settings.excludedCidrs.forEach { add(it) }
                                }
                                put("outboundTag", "direct")
                            }
                        }
                        if (settings.routingProfilesEnabled && routingProfile != null) {
                            routingProfile.rules.filter { it.enabled }.forEach { rule ->
                                addJsonObject {
                                    put("type", "field")
                                    if (rule.domains.isNotEmpty()) {
                                        putJsonArray("domain") { rule.domains.forEach { add(it) } }
                                    }
                                    if (rule.ips.isNotEmpty()) {
                                        putJsonArray("ip") { rule.ips.forEach { add(it) } }
                                    }
                                    put("outboundTag", rule.action.lowercase())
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

        private fun buildProxyOutbound(server: ServerConfig, settings: AppSettings): JsonObject {
            val uri = runCatching { Uri.parse(server.rawUri) }.getOrNull()
            val userId = uri?.userInfo ?: ""
            return buildJsonObject {
                put("tag", "proxy")
                put("protocol", server.protocol.lowercase())
                putJsonObject("settings") {
                    putJsonArray("vnext") {
                        addJsonObject {
                            put("address", server.host)
                            put("port", server.port)
                            putJsonArray("users") {
                                addJsonObject {
                                    put("id", userId)
                                    put("encryption", uri?.getQueryParameter("encryption") ?: "none")
                                    uri?.getQueryParameter("flow")?.let { put("flow", it) }
                                }
                            }
                        }
                    }
                }
                putJsonObject("streamSettings") {
                    put("network", server.transport.lowercase())
                    put("security", server.security.lowercase())
                    if (server.security.equals("REALITY", ignoreCase = true)) {
                        putJsonObject("realitySettings") {
                            put("serverName", uri?.getQueryParameter("sni") ?: server.host)
                            put("publicKey", uri?.getQueryParameter("pbk") ?: "")
                            put("shortId", uri?.getQueryParameter("sid") ?: "")
                            put("fingerprint", uri?.getQueryParameter("fp") ?: "chrome")
                        }
                    }
                }
                if (settings.muxEnabled) {
                    putJsonObject("mux") {
                        put("enabled", true)
                        put("concurrency", 8)
                    }
                }
            }
        }
    }
    