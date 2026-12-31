    package com.quadro.vpn.core.parser

    import android.net.Uri
    import android.util.Base64
    import com.quadro.vpn.core.model.ProtocolType
    import com.quadro.vpn.core.model.ServerConfig
    import kotlinx.serialization.json.Json
    import kotlinx.serialization.json.jsonArray
    import kotlinx.serialization.json.jsonObject
    import kotlinx.serialization.json.jsonPrimitive
    import java.net.URLDecoder
    import java.util.UUID

    object ConfigParser {
        private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }

        fun parseBulk(input: String, providerId: String): List<ServerConfig> {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return emptyList()

            // Try direct JSON config (Xray / sing-box)
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                parseJsonConfig(trimmed, providerId)?.let { return listOf(it) }
            }

            // Try Base64 decoding if no scheme found
            val linesSource = if (!trimmed.contains("://")) {
                decodeBase64Safe(trimmed) ?: trimmed
            } else {
                trimmed
            }

            return linesSource
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .mapNotNull { parseSingleUri(it, providerId) }
                .toList()
        }

        fun parseSingleUri(raw: String, providerId: String): ServerConfig? {
            val lower = raw.lowercase()
            return when {
                lower.startsWith("vless://") -> parseStandardUri(raw, providerId, ProtocolType.VLESS)
                lower.startsWith("trojan://") -> parseStandardUri(raw, providerId, ProtocolType.TROJAN)
                lower.startsWith("hysteria2://") || lower.startsWith("hy2://") ->
                    parseStandardUri(raw, providerId, ProtocolType.HYSTERIA2, defaultTransport = "HYSTERIA", defaultSecurity = "TLS")
                lower.startsWith("tuic://") ->
                    parseStandardUri(raw, providerId, ProtocolType.TUIC, defaultTransport = "QUIC", defaultSecurity = "TLS")
                lower.startsWith("vmess://") -> parseVmess(raw, providerId)
                lower.startsWith("ss://") -> parseShadowsocks(raw, providerId)
                lower.startsWith("wg://") || lower.startsWith("wireguard://") ->
                    parseStandardUri(raw, providerId, ProtocolType.WIREGUARD, defaultTransport = "UDP", defaultSecurity = "NOISE")
                lower.startsWith("sstp://") ->
                    parseStandardUri(raw, providerId, ProtocolType.SSTP, defaultTransport = "TLS", defaultSecurity = "SSL")
                lower.startsWith("openconnect://") || lower.startsWith("oc://") ->
                    parseStandardUri(raw, providerId, ProtocolType.OPENCONNECT, defaultTransport = "TLS", defaultSecurity = "DTLS")
                else -> null
            }
        }

        private fun parseStandardUri(
            raw: String,
            providerId: String,
            protocol: ProtocolType,
            defaultTransport: String = "TCP",
            defaultSecurity: String = "TLS"
        ): ServerConfig? {
            return try {
                val uri = Uri.parse(raw)
                val host = uri.host ?: return null
                val port = if (uri.port > 0) uri.port else 443
                val remark = uri.fragment?.let { decodeUrl(it) }?.takeIf { it.isNotBlank() } ?: "$host:$port"
                val transport = (uri.getQueryParameter("type") ?: defaultTransport).uppercase()
                val security = (uri.getQueryParameter("security") ?: defaultSecurity).uppercase()
                ServerConfig(
                    id = UUID.randomUUID().toString(),
                    providerId = providerId,
                    name = remark,
                    countryCode = detectCountryCode(remark),
                    protocol = protocol.name,
                    transport = transport,
                    security = security,
                    formatBadge = "JSON",
                    host = host,
                    port = port,
                    rawUri = raw
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun parseVmess(raw: String, providerId: String): ServerConfig? {
            return try {
                val b64 = raw.removePrefix("vmess://").trim()
                val decoded = decodeBase64Safe(b64) ?: return null
                val obj = lenientJson.parseToJsonElement(decoded).jsonObject
                val ps = obj["ps"]?.jsonPrimitive?.content ?: "VMess Server"
                val host = obj["add"]?.jsonPrimitive?.content ?: return null
                val port = obj["port"]?.jsonPrimitive?.content?.toIntOrNull() ?: 443
                val net = (obj["net"]?.jsonPrimitive?.content ?: "TCP").uppercase()
                val tls = (obj["tls"]?.jsonPrimitive?.content ?: "NONE").ifBlank { "NONE" }.uppercase()
                ServerConfig(
                    id = UUID.randomUUID().toString(),
                    providerId = providerId,
                    name = ps,
                    countryCode = detectCountryCode(ps),
                    protocol = ProtocolType.VMESS.name,
                    transport = net,
                    security = tls,
                    formatBadge = "JSON",
                    host = host,
                    port = port,
                    rawUri = raw
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun parseShadowsocks(raw: String, providerId: String): ServerConfig? {
            return try {
                val withoutScheme = raw.removePrefix("ss://")
                val hashIdx = withoutScheme.indexOf('#')
                val remark = if (hashIdx >= 0) decodeUrl(withoutScheme.substring(hashIdx + 1)) else "Shadowsocks"
                val body = if (hashIdx >= 0) withoutScheme.substring(0, hashIdx) else withoutScheme
                val decodedBody = if (body.contains("@")) body else (decodeBase64Safe(body) ?: body)
                val atIdx = decodedBody.lastIndexOf('@')
                val hostPort = if (atIdx >= 0) decodedBody.substring(atIdx + 1) else decodedBody
                val parts = hostPort.substringBefore("?").split(":")
                val host = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return null
                val port = parts.getOrNull(1)?.toIntOrNull() ?: 8388
                ServerConfig(
                    id = UUID.randomUUID().toString(),
                    providerId = providerId,
                    name = remark.ifBlank { "$host:$port" },
                    countryCode = detectCountryCode(remark),
                    protocol = ProtocolType.SHADOWSOCKS.name,
                    transport = "TCP",
                    security = "AEAD",
                    formatBadge = "URI",
                    host = host,
                    port = port,
                    rawUri = raw
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun parseJsonConfig(rawJson: String, providerId: String): ServerConfig? {
            return try {
                val root = lenientJson.parseToJsonElement(rawJson).jsonObject
                val outbounds = root["outbounds"]?.jsonArray
                val firstOutbound = outbounds?.firstOrNull()?.jsonObject
                val protoStr = firstOutbound?.get("protocol")?.jsonPrimitive?.content ?: "JSON"
                val tag = firstOutbound?.get("tag")?.jsonPrimitive?.content ?: "Импортированный JSON"
                val protocol = when (protoStr.lowercase()) {
                    "vless" -> ProtocolType.VLESS
                    "vmess" -> ProtocolType.VMESS
                    "trojan" -> ProtocolType.TROJAN
                    "shadowsocks" -> ProtocolType.SHADOWSOCKS
                    "hysteria2" -> ProtocolType.HYSTERIA2
                    else -> ProtocolType.JSON
                }
                ServerConfig(
                    id = UUID.randomUUID().toString(),
                    providerId = providerId,
                    name = tag,
                    countryCode = detectCountryCode(tag),
                    protocol = protocol.name,
                    transport = "CUSTOM",
                    security = "TLS",
                    formatBadge = "JSON",
                    host = "custom.json",
                    port = 443,
                    rawJson = rawJson
                )
            } catch (_: Exception) {
                null
            }
        }

        fun decodeBase64Safe(value: String): String? {
            return try {
                val normalized = value.trim().replace("-", "+").replace("_", "/")
                val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
                String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
            } catch (_: Exception) {
                null
            }
        }

        private fun decodeUrl(s: String): String =
            try { URLDecoder.decode(s, "UTF-8") } catch (_: Exception) { s }

        fun detectCountryCode(name: String): String {
            val lower = name.lowercase()
            return when {
                lower.contains("герман") || lower.contains("germany") || lower.contains("🇩🇪") || lower.contains("de ") -> "DE"
                lower.contains("нидерл") || lower.contains("nether") || lower.contains("🇳🇱") || lower.contains("nl ") -> "NL"
                lower.contains("сша") || lower.contains("usa") || lower.contains("united states") || lower.contains("🇺🇸") -> "US"
                lower.contains("канад") || lower.contains("canada") || lower.contains("🇨🇦") -> "CA"
                lower.contains("латв") || lower.contains("latvia") || lower.contains("🇱🇻") -> "LV"
                lower.contains("молдов") || lower.contains("moldova") || lower.contains("🇲🇩") -> "MD"
                lower.contains("албан") || lower.contains("albania") || lower.contains("🇦🇱") -> "AL"
                lower.contains("турц") || lower.contains("turkey") || lower.contains("🇹🇷") -> "TR"
                lower.contains("украин") || lower.contains("ukraine") || lower.contains("🇺🇦") -> "UA"
                lower.contains("итал") || lower.contains("italy") || lower.contains("🇮🇹") -> "IT"
                lower.contains("испан") || lower.contains("spain") || lower.contains("🇪🇸") -> "ES"
                lower.contains("таиланд") || lower.contains("thailand") || lower.contains("🇹🇭") -> "TH"
                lower.contains("инди") || lower.contains("india") || lower.contains("🇮🇳") -> "IN"
                lower.contains("казахст") || lower.contains("kazakh") || lower.contains("🇰🇿") -> "KZ"
                lower.contains("финлянд") || lower.contains("finland") || lower.contains("🇫🇮") -> "FI"
                lower.contains("франц") || lower.contains("france") || lower.contains("🇫🇷") -> "FR"
                lower.contains("польш") || lower.contains("poland") || lower.contains("🇵🇱") -> "PL"
                lower.contains("швец") || lower.contains("sweden") || lower.contains("🇸🇪") -> "SE"
                lower.contains("япон") || lower.contains("japan") || lower.contains("🇯🇵") -> "JP"
                lower.contains("сингап") || lower.contains("singapore") || lower.contains("🇸🇬") -> "SG"
                else -> "UN"
            }
        }

        fun countryFlagEmoji(code: String): String = when (code.uppercase()) {
            "DE" -> "🇩🇪"
            "NL" -> "🇳🇱"
            "US" -> "🇺🇸"
            "CA" -> "🇨🇦"
            "LV" -> "🇱🇻"
            "MD" -> "🇲🇩"
            "AL" -> "🇦🇱"
            "TR" -> "🇹🇷"
            "UA" -> "🇺🇦"
            "IT" -> "🇮🇹"
            "ES" -> "🇪🇸"
            "TH" -> "🇹🇭"
            "IN" -> "🇮🇳"
            "KZ" -> "🇰🇿"
            "FI" -> "🇫🇮"
            "FR" -> "🇫🇷"
            "PL" -> "🇵🇱"
            "SE" -> "🇸🇪"
            "JP" -> "🇯🇵"
            "SG" -> "🇸🇬"
            else -> "🌐"
        }
    }
    