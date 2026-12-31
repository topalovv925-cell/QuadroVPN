    package com.quadro.vpn.ui.screens

    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.core.model.*
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.components.*
    import com.quadro.vpn.ui.theme.LocalQuadroPalette

    @Composable
    fun SettingsScreen(
        vm: QuadroViewModel,
        onNavigate: (String) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()
        var showResetDialog by remember { mutableStateOf(false) }

        val themeLabel = runCatching { AppThemeMode.valueOf(settings.themeMode).label }.getOrDefault("Золотая")
        val proxyLabel = if (!settings.perAppEnabled) "Выкл" else runCatching { PerAppProxyMode.valueOf(settings.perAppMode).label }.getOrDefault("Обход")
        val pingLabel = runCatching { PingProtocol.valueOf(settings.globalPingProtocol).label }.getOrDefault("Quadro Ping")
        val logLabel = "${runCatching { LogLevel.valueOf(settings.logLevel).label }.getOrDefault("Info")} · ${settings.logRetentionHours}ч"

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)

            Text(
                text = "Настройки",
                color = p.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 110.dp)
            ) {
                SectionLabel("Прокси по приложениям")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Apps,
                        title = "Прокси по приложениям",
                        trailingText = proxyLabel,
                        onClick = { onNavigate("per_app_proxy") }
                    )
                }

                SectionLabel("Оформление")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Palette,
                        title = "Оформление",
                        trailingText = themeLabel,
                        onClick = { onNavigate("appearance") }
                    )
                }

                SectionLabel("Соединение")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Bolt,
                        title = "Соединение",
                        trailingText = "Настроить",
                        onClick = { onNavigate("connection") }
                    )
                }

                SectionLabel("Туннель")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Layers,
                        title = "Туннель",
                        trailingText = "Настроить",
                        onClick = { onNavigate("tunnel") }
                    )
                }

                SectionLabel("Провайдеры")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Settings,
                        title = "Настройки провайдеров",
                        trailingText = if (settings.autoUpdateProviders) "Авто" else "Вручную",
                        onClick = { onNavigate("providers_settings") }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Speed,
                        iconTint = p.success,
                        title = "Настройки пинга",
                        trailingText = pingLabel,
                        onClick = { onNavigate("ping_settings") }
                    )
                }

                SectionLabel("Приложение")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Info,
                        title = "О приложении",
                        trailingText = "Quadro",
                        onClick = { onNavigate("about") }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Link,
                        iconTint = Color(0xFF38BDF8),
                        title = "Схемы URL-адресов",
                        trailingText = "quadro://",
                        onClick = { onNavigate("url_schemes") }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroSettingsNavRow(
                        icon = Icons.Default.CloudUpload,
                        title = "Резервное копирование",
                        onClick = { onNavigate("backup") }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Star,
                        iconTint = p.warning,
                        title = "Оценить приложение",
                        onClick = { vm.notify("Спасибо за поддержку Quadro VPN!") }
                    )
                }

                SectionLabel("Производительность")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Code,
                        title = "Расширенные настройки",
                        trailingText = "Xray Core",
                        onClick = { onNavigate("advanced") }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Bedtime,
                        title = "Отключать при блокировке",
                        subtitle = "Разрывать при блокировке экрана",
                        checked = settings.disconnectOnLock,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(disconnectOnLock = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Memory,
                        title = "Мониторинг памяти",
                        subtitle = "Показывать на главном экране",
                        checked = settings.showMemoryMonitor,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(showMemoryMonitor = v) } }
                    )
                }

                SectionLabel("Отладка")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.Terminal,
                        iconTint = p.textSecondary,
                        title = "Логи туннеля",
                        trailingText = logLabel,
                        onClick = { onNavigate("logs") }
                    )
                }

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.danger.copy(alpha = 0.16f),
                        contentColor = p.danger
                    ),
                    border = BorderStroke(1.dp, p.danger.copy(alpha = 0.35f))
                ) {
                    Text("Сбросить настройки", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                containerColor = p.surface,
                title = { Text("Сбросить настройки?", color = p.textPrimary) },
                text = { Text("Все параметры приложения вернутся к значениям по умолчанию. Импортированные провайдеры сохранятся.", color = p.textSecondary) },
                confirmButton = {
                    TextButton(onClick = { showResetDialog = false; vm.resetSettings() }) {
                        Text("Сбросить", color = p.danger, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetDialog = false }) { Text("Отмена", color = p.textSecondary) }
                }
            )
        }
    }
    