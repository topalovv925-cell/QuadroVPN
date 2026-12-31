    package com.quadro.vpn.ui.screens

    import android.content.pm.ApplicationInfo
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.platform.LocalClipboardManager
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.text.AnnotatedString
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.core.model.PerAppProxyMode
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.components.*
    import com.quadro.vpn.ui.theme.LocalQuadroPalette
    import kotlinx.coroutines.Dispatchers
    import kotlinx.coroutines.withContext

    private data class InstalledAppItem(
        val label: String,
        val packageName: String,
        val isSystem: Boolean
    )

    @Composable
    fun PerAppProxyScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val ctx = LocalContext.current
        val clipboard = LocalClipboardManager.current
        val settings by vm.settings.collectAsState()
        var search by remember { mutableStateOf("") }
        var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }

        LaunchedEffect(Unit) {
            installedApps = withContext(Dispatchers.IO) {
                val pm = ctx.packageManager
                pm.getInstalledApplications(0)
                    .map { info ->
                        val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        InstalledAppItem(
                            label = pm.getApplicationLabel(info).toString(),
                            packageName = info.packageName,
                            isSystem = isSys
                        )
                    }
                    .sortedBy { it.label.lowercase() }
            }
        }

        val filteredApps = remember(installedApps, search, settings.hideSystemApps, settings.selectedAppPackages) {
            installedApps
                .filter { !settings.hideSystemApps || !it.isSystem }
                .filter { search.isBlank() || it.label.contains(search, true) || it.packageName.contains(search, true) }
                .sortedByDescending { settings.selectedAppPackages.contains(it.packageName) }
        }

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Прокси по приложениям", onBack = onBack)

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    QuadroCard {
                        QuadroToggleRow(
                            title = "Включить прокси по приложениям",
                            subtitle = "Маршрутизация трафика по приложениям",
                            checked = settings.perAppEnabled,
                            onCheckedChange = { v -> vm.updateSettings { it.copy(perAppEnabled = v) } }
                        )
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ModeSelectCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Block,
                            title = "Обход",
                            subtitle = "Выбранные приложения обходят туннель",
                            selected = settings.perAppMode == PerAppProxyMode.BYPASS.name,
                            onClick = { vm.updateSettings { it.copy(perAppMode = PerAppProxyMode.BYPASS.name) } }
                        )
                        ModeSelectCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Lock,
                            title = "Только через туннель",
                            subtitle = "Только выбранные идут через туннель",
                            selected = settings.perAppMode == PerAppProxyMode.TUNNEL_ONLY.name,
                            onClick = { vm.updateSettings { it.copy(perAppMode = PerAppProxyMode.TUNNEL_ONLY.name) } }
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.accentSoft,
                        border = BorderStroke(1.dp, p.accent.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, null, tint = p.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Переподключите для применения изменений", color = p.accent, fontSize = 13.sp)
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Поиск приложений...") },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = p.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    QuadroToggleRow(
                        title = "Скрыть системные приложения",
                        checked = settings.hideSystemApps,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(hideSystemApps = v) } }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Выбрано приложений: ${settings.selectedAppPackages.size}", color = p.textSecondary, fontSize = 13.sp)
                        TextButton(onClick = { vm.updateSettings { it.copy(selectedAppPackages = emptySet()) } }) {
                            Text("Очистить всё", color = p.accent, fontSize = 13.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val raw = clipboard.getText()?.text.orEmpty()
                                val pkgs = raw.lineSequence().map { it.trim() }.filter { it.contains(".") }.toSet()
                                if (pkgs.isEmpty()) vm.notify("В буфере нет списка пакетов")
                                else {
                                    vm.updateSettings { it.copy(selectedAppPackages = it.selectedAppPackages + pkgs) }
                                    vm.notify("Импортировано пакетов: ${pkgs.size}")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ContentPaste, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Импорт")
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(settings.selectedAppPackages.joinToString("\n")))
                                vm.notify("Список пакетов скопирован")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Экспорт")
                        }
                    }
                }

                items(filteredApps, key = { it.packageName }) { app ->
                    val checked = settings.selectedAppPackages.contains(app.packageName)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (checked) p.accentSoft else p.surface,
                        border = BorderStroke(1.dp, if (checked) p.accent else p.border),
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.updateSettings { st ->
                                val next = if (checked) st.selectedAppPackages - app.packageName else st.selectedAppPackages + app.packageName
                                st.copy(selectedAppPackages = next)
                            }
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                                Text(app.packageName, color = p.textSecondary, fontSize = 11.5.sp)
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(checkedColor = p.accent, checkmarkColor = p.onAccent)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ModeSelectCard(
        modifier: Modifier,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        title: String,
        subtitle: String,
        selected: Boolean,
        onClick: () -> Unit
    ) {
        val p = LocalQuadroPalette.current
        Surface(
            modifier = modifier.clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            color = if (selected) p.accentSoft else p.surface,
            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) p.accent else p.border)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, null, tint = if (selected) p.accent else p.textSecondary)
                Spacer(Modifier.height(8.dp))
                Text(title, color = if (selected) p.accent else p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = p.textSecondary, fontSize = 11.5.sp, textAlign = TextAlign.Center, lineHeight = 15.sp)
            }
        }
    }
    