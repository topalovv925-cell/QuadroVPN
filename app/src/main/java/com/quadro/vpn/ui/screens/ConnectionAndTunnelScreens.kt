    package com.quadro.vpn.ui.screens

    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.horizontalScroll
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.platform.LocalClipboardManager
    import androidx.compose.ui.text.AnnotatedString
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.core.model.*
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.components.*
    import com.quadro.vpn.ui.theme.LocalQuadroPalette

    @Composable
    fun ConnectionSettingsScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Соединение", onBack = onBack, actionText = "Готово", onAction = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp)
            ) {
                SectionLabel("Плитка в шторке")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Notifications,
                        title = "Добавить Quadro в шторку",
                        subtitle = "Подключение и отключение без открытия приложения",
                        onClick = { vm.notify("Откройте редактирование шторки Android и перетащите плитку Quadro") }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.PowerSettingsNew,
                        title = "Сервер и статус",
                        subtitle = "Выключите, чтобы оставить только логотип Quadro",
                        checked = settings.tileShowServerAndStatus,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(tileShowServerAndStatus = v) } }
                    )
                }

                Spacer(Modifier.height(14.dp))
                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.Bolt,
                        title = "Автоподключение",
                        subtitle = "Подключаться при запуске приложения",
                        checked = settings.autoConnectOnLaunch,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(autoConnectOnLaunch = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.PowerSettingsNew,
                        title = "Автоподключение при загрузке устройства",
                        subtitle = "Подключаться после включения устройства",
                        checked = settings.autoConnectOnBoot,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(autoConnectOnBoot = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Shield,
                        iconTint = p.danger,
                        title = "Kill Switch",
                        subtitle = "Блокировать интернет без туннеля",
                        checked = settings.killSwitch,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(killSwitch = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Lan,
                        title = "Разрешить LAN подключения",
                        subtitle = "Исключить локальную сеть из туннеля",
                        checked = settings.allowLan,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(allowLan = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.WifiTethering,
                        title = "Доступ через хотспот",
                        subtitle = "Привязать SOCKS5/HTTP прокси к 0.0.0.0 для устройств в Wi-Fi/хотспоте. Нужны логин/пароль.",
                        checked = settings.hotspotAccess,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(hotspotAccess = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.AltRoute,
                        title = "LAN через прокси",
                        subtitle = "Направить локальный трафик через прокси",
                        checked = settings.lanViaProxy,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(lanViaProxy = v) } }
                    )
                }
            }
        }
    }

    @Composable
    fun TunnelSettingsScreen(
        vm: QuadroViewModel,
        onBack: () -> Unit,
        onOpenRouting: () -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val clipboard = LocalClipboardManager.current
        val settings by vm.settings.collectAsState()
        var portText by remember(settings.socksPort) { mutableStateOf(settings.socksPort.toString()) }

        val memOptions = listOf(40, 60, 80, 100, 150, 200)

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Туннель", onBack = onBack, actionText = "Готово", onAction = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DropdownSelectorCard(
                    title = "Режим туннеля",
                    currentLabel = runCatching { TunnelMode.valueOf(settings.tunnelMode).label }.getOrDefault("TUN + Proxy"),
                    options = TunnelMode.entries.map { it.name to it.label },
                    onSelect = { v -> vm.updateSettings { it.copy(tunnelMode = v) } }
                )

                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.AltRoute,
                        title = "Профили маршрутизации",
                        subtitle = "Включить расширенные настройки маршрутизации",
                        checked = settings.routingProfilesEnabled,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(routingProfilesEnabled = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Settings,
                        title = "Настройки маршрутизации",
                        trailingText = "Изменить",
                        onClick = onOpenRouting
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.NetworkCheck,
                        title = "Скорость в уведомлении",
                        subtitle = "Показывать скорость загрузки/отдачи в уведомлении",
                        checked = settings.speedInNotification,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(speedInNotification = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Bolt,
                        title = "Держать устройство активным",
                        subtitle = "Удерживать wakelock во время работы (актуально для Xiaomi/HyperOS)",
                        checked = settings.keepDeviceAwake,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(keepDeviceAwake = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Tune,
                        title = "Фрагментирование",
                        subtitle = "Обход DPI через фрагментацию пакетов",
                        checked = settings.fragmentationEnabled,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(fragmentationEnabled = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Sync,
                        title = "Мультиплексирование (Mux)",
                        subtitle = "Объединение соединений в один канал",
                        checked = settings.muxEnabled,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(muxEnabled = v) } }
                    )
                }

                DropdownSelectorCard(
                    title = "Тип IP",
                    currentLabel = runCatching { IpVersionMode.valueOf(settings.ipVersionMode).label }.getOrDefault("Авто"),
                    options = IpVersionMode.entries.map { it.name to it.label },
                    onSelect = { v -> vm.updateSettings { it.copy(ipVersionMode = v) } }
                )

                DropdownSelectorCard(
                    title = "DNS",
                    currentLabel = settings.tunnelDns,
                    options = listOf(
                        "Внутренний (скрытый)" to "Внутренний (скрытый)",
                        "Cloudflare (1.1.1.1)" to "Cloudflare (1.1.1.1)",
                        "Google (8.8.8.8)" to "Google (8.8.8.8)",
                        "AdGuard (94.140.14.14)" to "AdGuard (94.140.14.14)"
                    ),
                    onSelect = { v -> vm.updateSettings { it.copy(tunnelDns = v) } }
                )

                DropdownSelectorCard(
                    title = "MTU туннеля",
                    currentLabel = settings.tunnelMtu,
                    options = listOf("Авто" to "Авто", "1280" to "1280", "1400" to "1400", "1500" to "1500", "9000" to "9000"),
                    onSelect = { v -> vm.updateSettings { it.copy(tunnelMtu = v) } }
                )

                QuadroCard {
                    Text("Память", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(
                        if (settings.unlimitedMemory) "Без ограничения" else "Предел ${settings.memoryLimitMb} MB",
                        color = p.textSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        memOptions.forEach { mb ->
                            val active = !settings.unlimitedMemory && settings.memoryLimitMb == mb
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) p.accent else p.surfaceVariant,
                                border = BorderStroke(1.dp, if (active) p.accent else p.border),
                                modifier = Modifier.clickable {
                                    vm.updateSettings { it.copy(memoryLimitMb = mb, unlimitedMemory = false) }
                                }
                            ) {
                                Text(
                                    "$mb MB",
                                    color = if (active) p.onAccent else p.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    QuadroToggleRow(
                        title = "Снять ограничение",
                        subtitle = "Для мощных устройств. Больше памяти — стабильнее при высокой нагрузке.",
                        checked = settings.unlimitedMemory,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(unlimitedMemory = v) } }
                    )
                }

                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.VisibilityOff,
                        title = "Скрыть значок (proxy-only)",
                        subtitle = "Запускать локальный HTTP/SOCKS5 прокси без туннеля. Android не покажет значок VPN.",
                        checked = settings.hideIconProxyOnly,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(hideIconProxyOnly = v) } }
                    )
                }

                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.Lock,
                        iconTint = p.danger,
                        title = "SOCKS5 авторизация",
                        subtitle = "Защищает локальный прокси от приложений, сканирующих порты",
                        checked = settings.socksAuthEnabled,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(socksAuthEnabled = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    CopyableFieldRow("Логин", settings.socksUsername) {
                        clipboard.setText(AnnotatedString(settings.socksUsername)); vm.notify("Логин скопирован")
                    }
                    CopyableFieldRow("Пароль", "••••••••••••") {
                        clipboard.setText(AnnotatedString(settings.socksPassword)); vm.notify("Пароль скопирован")
                    }
                    CopyableFieldRow("Адрес", if (settings.hotspotAccess) "0.0.0.0" else settings.socksAddress) {
                        clipboard.setText(AnnotatedString(settings.socksAddress)); vm.notify("Адрес скопирован")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Порт", color = p.textSecondary, fontSize = 13.sp)
                            Text("1024..65535, по умолчанию 10808", color = p.textSecondary.copy(alpha = 0.7f), fontSize = 11.sp)
                        }
                        OutlinedTextField(
                            value = portText,
                            onValueChange = { v ->
                                portText = v.filter { it.isDigit() }.take(5)
                                portText.toIntOrNull()?.takeIf { it in 1024..65535 }?.let { port ->
                                    vm.updateSettings { it.copy(socksPort = port) }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.width(105.dp)
                        )
                    }
                    TextButton(onClick = { vm.regenerateSocksCredentials() }) {
                        Icon(Icons.Default.Refresh, null, tint = p.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Сбросить логин/пароль", color = p.accent)
                    }
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Block,
                        iconTint = p.danger,
                        title = "Блокировать UDP",
                        subtitle = "Сломает DNS-over-UDP, QUIC, голосовые звонки, игры",
                        checked = settings.blockUdp,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(blockUdp = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Lock,
                        title = "HTTP-прокси авторизация",
                        subtitle = "Защитить HTTP-прокси на порту ${settings.socksPort + 1} теми же логином/паролем",
                        checked = settings.httpProxyAuth,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(httpProxyAuth = v) } }
                    )
                }

                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.CallSplit,
                        title = "Маршрутизация по домену (routeOnly)",
                        subtitle = "Использовать SNI/host из сниффинга только для выбора маршрута, не подменяя адрес соединения",
                        checked = settings.routeOnly,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(routeOnly = v) } }
                    )
                }
            }
        }
    }

    @Composable
    private fun CopyableFieldRow(label: String, value: String, onCopy: () -> Unit) {
        val p = LocalQuadroPalette.current
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = p.textSecondary, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
            Text(value, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.ContentCopy, null, tint = p.accent, modifier = Modifier.size(16.dp))
            }
        }
    }

    @Composable
    fun RoutingSettingsScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()
        val profiles by vm.routingProfiles.collectAsState()

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Маршрутизация", onBack = onBack)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                profiles.forEach { profile ->
                    val active = settings.activeRoutingProfileId == profile.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) p.accentSoft else p.surface,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) p.accent else p.border),
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.updateSettings { it.copy(activeRoutingProfileId = profile.id) }
                        }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(profile.name, color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp, modifier = Modifier.weight(1f))
                                if (active) Icon(Icons.Default.CheckCircle, null, tint = p.accent)
                            }
                            if (profile.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(profile.description, color = p.textSecondary, fontSize = 12.5.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            profile.rules.forEach { r ->
                                Text("• [${r.action}] ${r.name}", color = p.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
    