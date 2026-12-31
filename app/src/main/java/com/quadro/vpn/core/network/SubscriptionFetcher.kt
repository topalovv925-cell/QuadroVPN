    package com.quadro.vpn.core.network

    import com.quadro.vpn.core.model.ProviderProfile
    import com.quadro.vpn.core.model.ServerConfig
    import com.quadro.vpn.core.parser.ConfigParser
    import kotlinx.coroutines.Dispatchers
    import kotlinx.coroutines.withContext
    import okhttp3.OkHttpClient
    import okhttp3.Request
    import java.util.UUID
    import java.util.concurrent.TimeUnit

    data class SubscriptionFetchResult(
        val provider: ProviderProfile,
        val servers: List<ServerConfig>,
        val httpCode: Int,
        val durationMs: Long
    )

    object SubscriptionFetcher {
        private val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        suspend fun fetchSubscription(
            url: String,
            existingProvider: ProviderProfile? = null,
            userAgent: String = "Quadro/1.0.0/android",
            hwid: String? = null
        ): Result<SubscriptionFetchResult> = withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent)
                if (!hwid.isNullOrBlank()) {
                    reqBuilder.header("x-hwid", hwid)
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val elapsed = System.currentTimeMillis() - start
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                    }
                    val body = resp.body?.string().orEmpty()
                    val providerId = existingProvider?.id ?: UUID.randomUUID().toString()

                    // Parse standard VPN subscription headers
                    val userInfo = resp.header("subscription-userinfo").orEmpty()
                    var upload = 0L
                    var download = 0L
                    var total = 0L
                    var expire: Long? = null
                    userInfo.split(";").forEach { part ->
                        val kv = part.trim().split("=")
                        if (kv.size == 2) {
                            val v = kv[1].trim().toLongOrNull() ?: 0L
                            when (kv[0].trim().lowercase()) {
                                "upload" -> upload = v
                                "download" -> download = v
                                "total" -> total = v
                                "expire" -> if (v > 0) expire = v
                            }
                        }
                    }

                    val rawTitle = resp.header("profile-title")
                    val parsedTitle = when {
                        rawTitle == null -> existingProvider?.name ?: "Подписка"
                        rawTitle.startsWith("base64:") ->
                            ConfigParser.decodeBase64Safe(rawTitle.removePrefix("base64:")) ?: existingProvider?.name ?: "Подписка"
                        else -> rawTitle
                    }
                    val supportUrl = resp.header("support-url") ?: existingProvider?.supportUrl
                    val webUrl = resp.header("profile-web-page-url") ?: existingProvider?.websiteUrl
                    val announceRaw = resp.header("announce")
                    val announcement = when {
                        announceRaw == null -> existingProvider?.announcement
                        announceRaw.startsWith("base64:") -> ConfigParser.decodeBase64Safe(announceRaw.removePrefix("base64:"))
                        else -> announceRaw
                    }
                    val updateHours = resp.header("profile-update-interval")?.toIntOrNull()

                    val provider = (existingProvider ?: ProviderProfile(
                        id = providerId,
                        name = parsedTitle,
                        subscriptionUrl = url
                    )).copy(
                        name = existingProvider?.name?.takeIf { it.isNotBlank() } ?: parsedTitle,
                        subscriptionUrl = url,
                        usedBytes = upload + download,
                        totalBytes = total,
                        expireTimestampSec = expire,
                        supportUrl = supportUrl,
                        websiteUrl = webUrl,
                        announcement = announcement,
                        updateIntervalMinutes = updateHours?.times(60) ?: (existingProvider?.updateIntervalMinutes ?: 60),
                        lastUpdatedMillis = System.currentTimeMillis()
                    )

                    val servers = ConfigParser.parseBulk(body, provider.id)
                    Result.success(SubscriptionFetchResult(provider, servers, resp.code, elapsed))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    