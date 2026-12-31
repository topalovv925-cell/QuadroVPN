    package com.quadro.vpn.ui.screens

    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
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
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.core.model.*
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.components.*
    import com.quadro.vpn.ui.theme.LocalQuadroPalette

    @Composable
    fun ProviderGlobalSettingsScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()
        val intervalLabels = mapOf(30 to "30 мин", 60 to "1 час", 120 to "2 часа", 360 to "6 часов", 720 to "12 часов", 1440 to "24 часа")

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Настройки провайдеров", onBack = onBack, actionText = "Готово", onAction = onBack)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)
            ) {
                SectionLabel("Обновить")
                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.Refresh,
                        title = "Автообновление",
                        subtitle = "Автоматически обновлять провайдеров",
                        checked = settings.autoUpdateProviders,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(autoUpdateProviders = v) } }
                    )
                    Spacer(Modifier.height(6.dp))
                    DropdownSelectorCard(
                        title = "Интервал обновления",
                        currentLabel = intervalLabels[settings.globalUpdateIntervalMinutes] ?: "2 часа",
                        options = intervalLabels.map { it.key.toString() to it.value },
                        onSelect = { v -> vm.updateSettings { it.copy(globalUpdateIntervalMinutes = v.toIntOrNull() ?: 120) } }
                    )
                    Spacer(Modifier.height(6.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Notifications,
                        title = "Уведомлять об обновлениях",
                        subtitle = "Показывать уведомление при обновлении",
                        checked = settings.notifyOnUpdate,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(notifyOnUpdate = v) } }
                    )
                }

                SectionLabel("Обновлять при запуске")
                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.DownloadDone,
                        title = "Обновлять при запуске",
                        subtitle = "Обновлять провайдеров при открытии приложения",
                        checked = settings.updateOnLaunch,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(updateOnLaunch = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Speed,
                        title = "Пинг при запуске",
                        subtitle = "Тестировать задержку серверов при открытии",
                        checked = settings.pingOnLaunch,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(pingOnLaunch = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Sync,
                        title = "Пинг при обновлении",
                        subtitle = "Тестировать задержку серверов после обновления провайдеров",
                        checked = settings.pingOnUpdate,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(pingOnUpdate = v) } }
                    )
                }

                SectionLabel("Сеть")
                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.Smartphone,
                        title = "Отправлять HWID",
                        subtitle = "Отправлять ID устройства при обновлении",
                        checked = settings.sendHwid,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(sendHwid = v) } }
                    )
                }

                SectionLabel("User-Agent")
                OutlinedTextField(
                    value = settings.userAgent,
                    onValueChange = { v -> vm.updateSettings { it.copy(userAgent = v) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                SectionLabel("Список серверов")
                QuadroCard {
                    ServerSortOrder.entries.forEachIndexed { idx, order ->
                        val selected = settings.globalSortOrder == order.name
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                vm.updateSettings { it.copy(globalSortOrder = order.name) }
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(order.label, color = p.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            if (selected) Icon(Icons.Default.Check, null, tint = p.accent)
                        }
                        if (idx < ServerSortOrder.entries.lastIndex) HorizontalDivider(color = p.border)
                    }
                }
            }
        }
    }

    @Composable
    fun PingSettingsScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Настройки пинга", onBack = onBack, actionText = "Готово", onAction = onBack)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DropdownSelectorCard(
                    title = "Протокол пинга",
                    currentLabel = runCatching { PingProtocol.valueOf(settings.globalPingProtocol).label }.getOrDefault("Quadro Ping"),
                    options = PingProtocol.entries.map { it.name to it.label },
                    onSelect = { v -> vm.updateSettings { it.copy(globalPingProtocol = v) } }
                )
                OutlinedTextField(
                    value = settings.globalPingUrl,
                    onValueChange = { v -> vm.updateSettings { it.copy(globalPingUrl = v) } },
                    label = { Text("URL проверки пинга") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorCard(
                    title = "Способ отображения",
                    currentLabel = runCatching { PingDisplayMode.valueOf(settings.globalPingDisplayMode).label }.getOrDefault("Время (мс)"),
                    options = PingDisplayMode.entries.map { it.name to it.label },
                    onSelect = { v -> vm.updateSettings { it.copy(globalPingDisplayMode = v) } }
                )
            }
        }
    }
    