    package com.quadro.vpn.ui.screens

    import android.app.ActivityManager
    import android.content.Context
    import androidx.compose.animation.core.*
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.Image
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.draw.scale
    import androidx.compose.ui.graphics.Brush
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.res.painterResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.R
    import com.quadro.vpn.core.model.*
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.components.*
    import com.quadro.vpn.ui.theme.LocalQuadroPalette
    import kotlinx.coroutines.delay

    @Composable
    fun HomeScreen(
        vm: QuadroViewModel,
        onOpenAddConfig: () -> Unit,
        onOpenProviderSettings: (ProviderProfile) -> Unit,
        onOpenRouting: () -> Unit,
        onShareProvider: (ProviderProfile) -> Unit,
        onOpenUrl: (String) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()
        val providers by vm.providers.collectAsState()
        val servers by vm.servers.collectAsState()
        val selectedServerId by vm.selectedServerId.collectAsState()
        val connState by vm.connectionState.collectAsState()
        val speedText by vm.speedText.collectAsState()
        val connectedSince by vm.connectedSince.collectAsState()
        val pingingServerIds by vm.pingingServerIds.collectAsState()

        val visibleProviders = remember(providers) { providers.filter { it.showOnHome } }
        val expandedState = remember { mutableStateMapOf<String, Boolean>() }

        var elapsedText by remember { mutableStateOf("00:00:00") }
        LaunchedEffect(connectedSince, connState) {
            while (connState == ConnectionState.CONNECTED && connectedSince != null) {
                val sec = ((System.currentTimeMillis() - (connectedSince ?: 0L)) / 1000L).coerceAtLeast(0L)
                elapsedText = String.format("%02d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60)
                delay(1000)
            }
        }

        val isCompact = settings.connectionStyle == ConnectionStyle.COMPACT.name
        val pingMode = runCatching { PingDisplayMode.valueOf(settings.globalPingDisplayMode) }
            .getOrDefault(PingDisplayMode.TIME_MS)

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)

            // Quadro Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.quadro_logo),
                    contentDescription = "Quadro",
                    modifier = Modifier.size(34.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "QUADRO",
                    color = p.accent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = p.surfaceVariant,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Text(
                        text = "v1.0.0",
                        color = p.textSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (settings.showMemoryMonitor) {
                    MemoryChip()
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(
                    onClick = onOpenRouting,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surface)
                        .border(1.dp, p.border, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Public, contentDescription = "Маршрутизация", tint = p.accent, modifier = Modifier.size(20.dp))
                }
            }

            val heroBlock: @Composable () -> Unit = {
                ConnectHeroSection(
                    state = connState,
                    compact = isCompact,
                    activeServerName = servers.find { it.id == selectedServerId }?.name,
                    elapsedText = elapsedText,
                    speedText = speedText,
                    isPinging = pingingServerIds.isNotEmpty(),
                    onToggle = { vm.toggleConnection() }
                )
            }

            if (settings.pinConnectButton && !isCompact) {
                heroBlock()
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!settings.pinConnectButton || isCompact) {
                    item { heroBlock() }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ТЕКУЩИЙ ПРОВАЙДЕР",
                            color = p.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                        TextButton(onClick = onOpenAddConfig, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Icon(Icons.Default.Add, null, tint = p.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Импорт", color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (visibleProviders.isEmpty()) {
                    item {
                        QuadroCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.CloudDownload, null, tint = p.accent, modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("Нет импортированных конфигов", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Добавьте подписку URL, ссылку VLESS / Hysteria2 / VMess / Trojan или файл JSON",
                                    color = p.textSecondary,
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = onOpenAddConfig,
                                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Импортировать конфиг", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(visibleProviders, key = { it.id }) { provider ->
                        val provServers = remember(servers, provider.id, provider.sortOrder) {
                            val list = servers.filter { it.providerId == provider.id }
                            when (runCatching { ServerSortOrder.valueOf(provider.sortOrder) }.getOrDefault(ServerSortOrder.DEFAULT)) {
                                ServerSortOrder.BY_PING -> list.sortedBy { if (it.pingMs == null || it.pingMs < 0) Int.MAX_VALUE else it.pingMs }
                                ServerSortOrder.BY_NAME -> list.sortedBy { it.name.lowercase() }
                                ServerSortOrder.DEFAULT -> list
                            }
                        }
                        val expanded = expandedState[provider.id] ?: provider.keepExpanded
                        ProviderCard(
                            provider = provider,
                            servers = provServers,
                            selectedServerId = selectedServerId,
                            expanded = expanded,
                            pingDisplayMode = runCatching { PingDisplayMode.valueOf(provider.pingDisplayMode) }.getOrDefault(pingMode),
                            onToggleExpand = { expandedState[provider.id] = !expanded },
                            onRefresh = { vm.refreshProvider(provider.id) },
                            onPing = { vm.pingProvider(provider.id) },
                            onOpenSettings = { onOpenProviderSettings(provider) },
                            onShare = { onShareProvider(provider) },
                            onSendToTv = { vm.notify("Код отправки на Android TV скопирован") },
                            onDelete = { vm.deleteProvider(provider.id) },
                            onOpenUrl = onOpenUrl,
                            onSelectServer = { vm.selectServer(it) },
                            pingingServerIds = pingingServerIds
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun ConnectHeroSection(
        state: ConnectionState,
        compact: Boolean,
        activeServerName: String?,
        elapsedText: String,
        speedText: String,
        isPinging: Boolean = false,
        onToggle: () -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val isConnected = state == ConnectionState.CONNECTED
        val isTransitioning = state == ConnectionState.CONNECTING || state == ConnectionState.DISCONNECTING

        val infinite = rememberInfiniteTransition(label = "pulse")
        val pulse by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulseScale"
        )

        if (compact) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onToggle),
                shape = RoundedCornerShape(20.dp),
                color = if (isConnected) p.accentSoft else p.surface,
                border = BorderStroke(1.5.dp, if (isConnected) p.accent else p.border)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isConnected) p.accent else p.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (isConnected) p.onAccent else p.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (state) {
                                ConnectionState.CONNECTED -> "Защищено · $elapsedText"
                                ConnectionState.CONNECTING -> "Подключение..."
                                ConnectionState.DISCONNECTING -> "Отключение..."
                                ConnectionState.DISCONNECTED -> if (isPinging) "Пинг серверов..." else "Нажмите для подключения"
                            },
                            color = p.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isConnected) speedText else (activeServerName ?: "Сервер не выбран"),
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .scale(if (isTransitioning) pulse else 1f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = if (isConnected) {
                                listOf(p.accent.copy(alpha = 0.28f), p.bg)
                            } else {
                                listOf(p.surfaceVariant, p.bg)
                            }
                        )
                    )
                    .border(
                        width = 2.5.dp,
                        brush = Brush.sweepGradient(
                            if (isConnected) listOf(p.accent, p.success, p.accent)
                            else listOf(p.border, p.accent.copy(alpha = 0.45f), p.border)
                        ),
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .background(if (isConnected) p.accent else p.surface)
                        .border(1.dp, if (isConnected) p.accent else p.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = "Подключить",
                        tint = if (isConnected) p.onAccent else p.accent,
                        modifier = Modifier.size(52.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = when (state) {
                    ConnectionState.CONNECTED -> if (isPinging) "Пинг серверов..." else "Подключено · $elapsedText"
                    ConnectionState.CONNECTING -> "Установка туннеля..."
                    ConnectionState.DISCONNECTING -> "Разрыв соединения..."
                    ConnectionState.DISCONNECTED -> if (isPinging) "Пинг серверов..." else "Нажмите для подключения"
                },
                color = if (isConnected) p.accent else p.textSecondary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (isConnected) {
                Spacer(Modifier.height(4.dp))
                Text(speedText, color = p.textSecondary, fontSize = 12.sp)
            } else if (!activeServerName.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(activeServerName, color = p.textPrimary.copy(alpha = 0.8f), fontSize = 12.5.sp)
            }
        }
    }

    @Composable
    private fun MemoryChip() {
        val p = LocalQuadroPalette.current
        val ctx = LocalContext.current
        var memMb by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            while (true) {
                am.getMemoryInfo(info)
                val runtime = Runtime.getRuntime()
                memMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)).toInt().coerceAtLeast(12)
                delay(2500)
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.border)
        ) {
            Text(
                text = "${memMb} MB",
                color = p.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
    }
    