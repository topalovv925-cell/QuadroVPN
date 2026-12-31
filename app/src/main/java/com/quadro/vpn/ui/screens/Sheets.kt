    package com.quadro.vpn.ui.screens

    import androidx.compose.foundation.BorderStroke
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
    import androidx.compose.ui.platform.LocalClipboardManager
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.core.model.*
    import com.quadro.vpn.ui.components.QuadroCard
    import com.quadro.vpn.ui.components.QuadroToggleRow
    import com.quadro.vpn.ui.theme.LocalQuadroPalette

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun AddConfigBottomSheet(
        onDismiss: () -> Unit,
        onImportText: (String) -> Unit,
        onPickFile: () -> Unit,
        onAddManualProtocol: (ProtocolType, String, String, Int, String, String) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val clipboard = LocalClipboardManager.current
        var input by remember { mutableStateOf("") }
        var manualProtocol by remember { mutableStateOf<ProtocolType?>(null) }

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = p.surface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = p.border) }
        ) {
            if (manualProtocol == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .padding(bottom = 24.dp)
                ) {
                    Text("Добавить", color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text("Вставьте ссылку или JSON", color = p.textSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = p.accent,
                                unfocusedBorderColor = p.border,
                                focusedTextColor = p.textPrimary,
                                unfocusedTextColor = p.textPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconBoxBtn(Icons.Default.ContentPaste) {
                            input = clipboard.getText()?.text.orEmpty()
                        }
                        IconBoxBtn(Icons.Default.FolderOpen) {
                            onDismiss()
                            onPickFile()
                        }
                        IconBoxBtn(Icons.Default.QrCodeScanner) {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) input = clip
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onImportText(input)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent)
                    ) {
                        Text("Добавить", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = { manualProtocol = ProtocolType.SSTP }) {
                            Text("SSTP", color = p.textPrimary, fontWeight = FontWeight.Medium)
                        }
                        TextButton(onClick = { manualProtocol = ProtocolType.OPENCONNECT }) {
                            Text("OpenConnect", color = p.textPrimary, fontWeight = FontWeight.Medium)
                        }
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Отмена", color = p.textSecondary)
                    }
                }
            } else {
                ManualProtocolForm(
                    protocol = manualProtocol!!,
                    onBack = { manualProtocol = null },
                    onSubmit = { name, host, port, user, pass ->
                        onAddManualProtocol(manualProtocol!!, name, host, port, user, pass)
                        onDismiss()
                    }
                )
            }
        }
    }

    @Composable
    private fun ManualProtocolForm(
        protocol: ProtocolType,
        onBack: () -> Unit,
        onSubmit: (String, String, Int, String, String) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        var name by remember { mutableStateOf("") }
        var host by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("443") }
        var user by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Добавить ${protocol.displayName}", color = p.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Сервер (хост/IP)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("Порт") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Логин") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Пароль") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Назад") }
                Button(
                    onClick = { onSubmit(name, host, port.toIntOrNull() ?: 443, user, pass) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent)
                ) { Text("Сохранить", fontWeight = FontWeight.Bold) }
            }
        }
    }

    @Composable
    private fun IconBoxBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
        val p = LocalQuadroPalette.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = p.surfaceVariant,
            border = BorderStroke(1.dp, p.border),
            modifier = Modifier.size(48.dp).clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = p.accent, modifier = Modifier.size(20.dp))
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ProviderSettingsBottomSheet(
        provider: ProviderProfile,
        onDismiss: () -> Unit,
        onOpenUrl: (String) -> Unit,
        onSave: (ProviderProfile) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        var draft by remember(provider) { mutableStateOf(provider) }

        val intervals = listOf(30 to "30 мин", 60 to "1 час", 120 to "2 часа", 360 to "6 часов", 720 to "12 часов", 1440 to "24 часа")

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = p.bg,
            dragHandle = { BottomSheetDefaults.DragHandle(color = p.border) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Настройки провайдера", color = p.textSecondary, fontSize = 12.sp)
                        Text(draft.name, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null, tint = p.textSecondary)
                    }
                }

                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    label = { Text("Название") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                QuadroCard {
                    QuadroToggleRow(
                        title = "Показывать на главной",
                        subtitle = "Когда выключено, подписка остаётся в списке серверов, но скрывается с главного экрана",
                        checked = draft.showOnHome,
                        onCheckedChange = { draft = draft.copy(showOnHome = it) }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 6.dp))
                    QuadroToggleRow(
                        title = "Не сворачивать",
                        subtitle = "Список серверов остаётся раскрытым на главной и во вкладке «Серверы»",
                        checked = draft.keepExpanded,
                        onCheckedChange = { draft = draft.copy(keepExpanded = it) }
                    )
                }

                if (!draft.supportUrl.isNullOrBlank() || !draft.websiteUrl.isNullOrBlank()) {
                    QuadroCard {
                        draft.supportUrl?.let { url ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(url) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.HelpOutline, null, tint = p.accent)
                                Spacer(Modifier.width(12.dp))
                                Text("Поддержка", color = p.textPrimary, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.OpenInNew, null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        draft.websiteUrl?.let { url ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(url) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Language, null, tint = p.accent)
                                Spacer(Modifier.width(12.dp))
                                Text("Сайт", color = p.textPrimary, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.OpenInNew, null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                QuadroCard {
                    QuadroToggleRow(
                        title = "Свой интервал обновления",
                        subtitle = "Иначе используется общий",
                        checked = draft.customIntervalEnabled,
                        onCheckedChange = { draft = draft.copy(customIntervalEnabled = it) }
                    )
                    if (draft.customIntervalEnabled) {
                        Spacer(Modifier.height(8.dp))
                        intervals.chunked(3).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { (mins, label) ->
                                    val selected = draft.updateIntervalMinutes == mins
                                    Surface(
                                        modifier = Modifier.weight(1f).clickable { draft = draft.copy(updateIntervalMinutes = mins) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) p.accent else p.surfaceVariant,
                                        border = BorderStroke(1.dp, if (selected) p.accent else p.border)
                                    ) {
                                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                label,
                                                color = if (selected) p.onAccent else p.textPrimary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DropdownSelectorCard(
                    title = "Способ отображения",
                    currentLabel = runCatching { PingDisplayMode.valueOf(draft.pingDisplayMode).label }.getOrDefault("Время (мс)"),
                    options = PingDisplayMode.entries.map { it.name to it.label },
                    onSelect = { draft = draft.copy(pingDisplayMode = it) }
                )

                DropdownSelectorCard(
                    title = "Протокол пинга",
                    currentLabel = runCatching { PingProtocol.valueOf(draft.pingProtocol).label }.getOrDefault("Quadro Ping"),
                    options = PingProtocol.entries.map { it.name to it.label },
                    onSelect = { draft = draft.copy(pingProtocol = it) }
                )

                OutlinedTextField(
                    value = draft.pingUrl,
                    onValueChange = { draft = draft.copy(pingUrl = it) },
                    label = { Text("Протокол пинга URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                DropdownSelectorCard(
                    title = "Список серверов",
                    currentLabel = runCatching { ServerSortOrder.valueOf(draft.sortOrder).label }.getOrDefault("По умолчанию"),
                    options = ServerSortOrder.entries.map { it.name to it.label },
                    onSelect = { draft = draft.copy(sortOrder = it) }
                )

                DropdownSelectorCard(
                    title = "Стиль подключения",
                    currentLabel = runCatching { ConnectionStyle.valueOf(draft.connectionStyle).label }.getOrDefault("Классический"),
                    options = ConnectionStyle.entries.map { it.name to it.label },
                    onSelect = { draft = draft.copy(connectionStyle = it) }
                )

                OutlinedTextField(
                    value = draft.tunnelDnsOverride,
                    onValueChange = { draft = draft.copy(tunnelDnsOverride = it) },
                    label = { Text("DNS туннеля") },
                    placeholder = { Text("Оставьте пустым для глобальной настройки. IP или DoH-URL") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSave(draft); onDismiss() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent)
                ) {
                    Icon(Icons.Default.Check, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Сохранить", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    @Composable
    fun DropdownSelectorCard(
        title: String,
        currentLabel: String,
        options: List<Pair<String, String>>,
        onSelect: (String) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        var expanded by remember { mutableStateOf(false) }
        Box {
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { expanded = true },
                shape = RoundedCornerShape(16.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.border)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        Text(currentLabel, color = p.accent, fontSize = 13.sp)
                    }
                    Icon(Icons.Default.UnfoldMore, null, tint = p.textSecondary)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = p.surfaceVariant) {
                options.forEach { (key, label) ->
                    DropdownMenuItem(
                        text = { Text(label, color = p.textPrimary) },
                        trailingIcon = {
                            if (label == currentLabel) Icon(Icons.Default.Check, null, tint = p.accent)
                        },
                        onClick = {
                            expanded = false
                            onSelect(key)
                        }
                    )
                }
            }
        }
    }
    