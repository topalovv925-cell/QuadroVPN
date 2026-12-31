    package com.quadro.vpn.ui.screens

    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.horizontalScroll
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.platform.LocalClipboardManager
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.core.model.*
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.components.FestiveGarlandBar
    import com.quadro.vpn.ui.components.ProviderCard
    import com.quadro.vpn.ui.theme.LocalQuadroPalette

    @Composable
    fun ServersScreen(
        vm: QuadroViewModel,
        onOpenAddConfig: () -> Unit,
        onOpenProviderSettings: (ProviderProfile) -> Unit,
        onShareProvider: (ProviderProfile) -> Unit,
        onOpenUrl: (String) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val clipboard = LocalClipboardManager.current
        val settings by vm.settings.collectAsState()
        val providers by vm.providers.collectAsState()
        val servers by vm.servers.collectAsState()
        val selectedServerId by vm.selectedServerId.collectAsState()
        val pingingServerIds by vm.pingingServerIds.collectAsState()

        var searchQuery by remember { mutableStateOf("") }
        var selectedProtocol by remember { mutableStateOf("Все") }
        var allExpanded by remember { mutableStateOf(true) }
        var sortOrder by remember {
            mutableStateOf(runCatching { ServerSortOrder.valueOf(settings.globalSortOrder) }.getOrDefault(ServerSortOrder.DEFAULT))
        }
        val expandedMap = remember { mutableStateMapOf<String, Boolean>() }

        val availableProtocols = remember(servers) {
            listOf("Все") + servers.map { it.protocol }.distinct().sorted()
        }
        val pingMode = runCatching { PingDisplayMode.valueOf(settings.globalPingDisplayMode) }
            .getOrDefault(PingDisplayMode.TIME_MS)

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)

            // Header + Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Серверы", color = p.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${servers.size} серверов · ${providers.size} провайдера",
                        color = p.textSecondary,
                        fontSize = 12.5.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallHeaderBtn(if (allExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown) {
                        allExpanded = !allExpanded
                        providers.forEach { expandedMap[it.id] = allExpanded }
                    }
                    SmallHeaderBtn(Icons.Default.SwapVert) {
                        sortOrder = when (sortOrder) {
                            ServerSortOrder.DEFAULT -> ServerSortOrder.BY_PING
                            ServerSortOrder.BY_PING -> ServerSortOrder.BY_NAME
                            ServerSortOrder.BY_NAME -> ServerSortOrder.DEFAULT
                        }
                        vm.notify("Сортировка: ${sortOrder.label}")
                    }
                    SmallHeaderBtn(Icons.Default.Refresh) { vm.refreshAllProviders() }
                    SmallHeaderBtn(Icons.Default.Speed) { vm.pingProvider(null) }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(p.accent)
                            .clickable(onClick = onOpenAddConfig),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Добавить", tint = p.onAccent, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Search field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск серверов...", color = p.textSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = p.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.accent,
                    unfocusedBorderColor = p.border,
                    focusedContainerColor = p.surface,
                    unfocusedContainerColor = p.surface,
                    focusedTextColor = p.textPrimary,
                    unfocusedTextColor = p.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            // Protocol filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableProtocols.forEach { proto ->
                    val active = selectedProtocol == proto
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) p.accent else p.surface,
                        border = BorderStroke(1.dp, if (active) p.accent else p.border),
                        modifier = Modifier.clickable { selectedProtocol = proto }
                    ) {
                        Text(
                            text = proto,
                            color = if (active) p.onAccent else p.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 105.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(providers, key = { it.id }) { provider ->
                    val filtered = remember(servers, provider.id, searchQuery, selectedProtocol, sortOrder) {
                        servers.filter { it.providerId == provider.id }
                            .filter { selectedProtocol == "Все" || it.protocol.equals(selectedProtocol, true) }
                            .filter { searchQuery.isBlank() || it.name.contains(searchQuery, true) || it.host.contains(searchQuery, true) }
                            .let { list ->
                                when (sortOrder) {
                                    ServerSortOrder.BY_PING -> list.sortedBy { if (it.pingMs == null || it.pingMs < 0) Int.MAX_VALUE else it.pingMs }
                                    ServerSortOrder.BY_NAME -> list.sortedBy { it.name.lowercase() }
                                    ServerSortOrder.DEFAULT -> list
                                }
                            }
                    }
                    val expanded = expandedMap[provider.id] ?: provider.keepExpanded
                    ProviderCard(
                        provider = provider,
                        servers = filtered,
                        selectedServerId = selectedServerId,
                        expanded = expanded,
                        pingDisplayMode = runCatching { PingDisplayMode.valueOf(provider.pingDisplayMode) }.getOrDefault(pingMode),
                        onToggleExpand = { expandedMap[provider.id] = !expanded },
                        onRefresh = { vm.refreshProvider(provider.id) },
                        onPing = { vm.pingProvider(provider.id) },
                        onOpenSettings = { onOpenProviderSettings(provider) },
                        onShare = { onShareProvider(provider) },
                        onSendToTv = { vm.notify("Код отправки на TV скопирован") },
                        onDelete = { vm.deleteProvider(provider.id) },
                        onOpenUrl = onOpenUrl,
                        onSelectServer = { vm.selectServer(it) },
                        pingingServerIds = pingingServerIds
                    )
                }

                // Bottom quick import bar (matching screenshot 2692)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenAddConfig,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentSoft, contentColor = p.accent)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Добавить", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                val clip = clipboard.getText()?.text.orEmpty()
                                if (clip.isBlank()) vm.notify("Буфер обмена пуст") else vm.importInput(clip)
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, p.border),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = p.surface, contentColor = p.textPrimary)
                        ) {
                            Icon(Icons.Default.ContentPaste, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Вставить", fontWeight = FontWeight.Medium)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = p.surface,
                            border = BorderStroke(1.dp, p.border),
                            modifier = Modifier.size(48.dp).clickable(onClick = onOpenAddConfig)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "QR", tint = p.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SmallHeaderBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
        val p = LocalQuadroPalette.current
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.border),
            modifier = Modifier.size(38.dp).clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
    