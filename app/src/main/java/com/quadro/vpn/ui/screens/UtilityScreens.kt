    package com.quadro.vpn.ui.screens

    import android.graphics.Bitmap
    import android.os.Build
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.Image
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.horizontalScroll
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.itemsIndexed
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.asImageBitmap
    import androidx.compose.ui.platform.LocalClipboardManager
    import androidx.compose.ui.text.AnnotatedString
    import androidx.compose.ui.text.font.FontFamily
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.google.zxing.BarcodeFormat
    import com.google.zxing.qrcode.QRCodeWriter
    import com.quadro.vpn.core.model.LogLevel
    import com.quadro.vpn.core.storage.TunnelLogStore
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.components.*
    import com.quadro.vpn.ui.theme.LocalQuadroPalette

    @Composable
    fun AboutScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val clipboard = LocalClipboardManager.current
        val settings by vm.settings.collectAsState()

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "О приложении", onBack = onBack)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)
            ) {
                SectionLabel("Информация")
                QuadroCard {
                    InfoKeyValueRow("Версия Xray", "Xray-core 25.10 (libxray)")
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    InfoKeyValueRow("Версия QuadroCore", "1.0.0-gold")
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    InfoKeyValueRow("Версия приложения", "1.0.0")
                }

                SectionLabel("Ссылки")
                QuadroCard {
                    InfoKeyValueRow("Условия использования", "→")
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    InfoKeyValueRow("Политика конфиденциальности", "→")
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    InfoKeyValueRow("Лицензии третьих сторон", "→")
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    InfoKeyValueRow("Эл. почта", "support@quadro.vpn")
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    InfoKeyValueRow("Telegram", "@quadro_vpn")
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    "Это приложение представляет собой только инструмент для прокси. Мы не собираем личные данные и не предоставляем услуги прокси.",
                    color = p.textSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                )

                SectionLabel("Устройство")
                QuadroCard {
                    InfoKeyValueRow("Версия ОС", "Android ${Build.VERSION.RELEASE}")
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    InfoKeyValueRow("Название модели", "${Build.MANUFACTURER} ${Build.MODEL}")
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            clipboard.setText(AnnotatedString(vm.deviceHwid))
                            vm.notify("HWID скопирован")
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("HWID", color = p.textPrimary, fontSize = 14.sp)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.ContentCopy, null, tint = p.accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            vm.deviceHwid,
                            color = p.textSecondary,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun InfoKeyValueRow(label: String, value: String) {
        val p = LocalQuadroPalette.current
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = p.textPrimary, fontSize = 14.5.sp)
            Text(value, color = p.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }

    @Composable
    fun UrlSchemesScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val clipboard = LocalClipboardManager.current
        val settings by vm.settings.collectAsState()

        val groups = listOf(
            "Запустить туннель" to listOf("quadro://connect" to null, "quadro://open" to null),
            "Остановить соединение" to listOf("quadro://disconnect" to null, "quadro://close" to null),
            "Переключить соединение" to listOf("quadro://toggle" to null),
            "Добавить конфигурацию" to listOf(
                "quadro://import/{base64}" to "Импорт (автоопределение типа)",
                "quadro://add/{url}" to "Добавить по URL"
            ),
            "Маршрутизация" to listOf(
                "quadro://routing/add/{base64}" to "Добавить маршруты",
                "quadro://routing/onadd/{base64}" to "Добавить и применить"
            )
        )

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Схемы URL-адресов", onBack = onBack)

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = p.accentSoft,
                    border = BorderStroke(1.dp, p.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Примечание", color = p.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Используйте эти схемы для автоматизации через Tasker, Shortcuts или другие приложения. Нажмите на схему, чтобы скопировать.",
                            color = p.textSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                }

                groups.forEach { (section, items) ->
                    SectionLabel(section)
                    QuadroCard {
                        items.forEachIndexed { idx, (scheme, subtitle) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        clipboard.setText(AnnotatedString(scheme))
                                        vm.notify("Скопировано: $scheme")
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(scheme, color = p.textPrimary, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                                    if (subtitle != null) {
                                        Text(subtitle, color = p.textSecondary, fontSize = 12.sp)
                                    }
                                }
                                Icon(Icons.Default.ContentCopy, null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            if (idx < items.lastIndex) HorizontalDivider(color = p.border)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun BackupScreen(
        vm: QuadroViewModel,
        onBack: () -> Unit,
        onExportFile: () -> Unit,
        onImportFile: () -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val clipboard = LocalClipboardManager.current
        val settings by vm.settings.collectAsState()
        var showQrDialog by remember { mutableStateOf(false) }

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Резервное копирование", onBack = onBack, actionText = "Готово", onAction = onBack)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                QuadroCard {
                    Text("Создать резервную копию", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Сохранит всех провайдеров, серверы, профили маршрутизации, избранное и настройки в один файл.",
                        color = p.textSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onExportFile,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.onAccent)
                    ) {
                        Icon(Icons.Default.Upload, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Экспортировать", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showQrDialog = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Default.QrCode, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Показать QR", fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(vm.buildBackupJson()))
                                vm.notify("Резервная копия скопирована в буфер")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Копировать", fontSize = 13.sp)
                        }
                    }
                }

                QuadroCard {
                    Text("Восстановить", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Выберите файл резервной копии Quadro (.json) для восстановления провайдеров и настроек.",
                        color = p.textSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onImportFile,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Выбрать файл", color = p.textPrimary)
                    }
                }

                Surface(shape = RoundedCornerShape(14.dp), color = p.surface, border = BorderStroke(1.dp, p.border)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, null, tint = p.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Файл не содержит пароли SOCKS5 и разрешения — они регенерируются автоматически на новом устройстве.",
                            color = p.textSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        if (showQrDialog) {
            val qrBitmap = remember { generateQrBitmap(vm.buildBackupJson().take(1800)) }
            AlertDialog(
                onDismissRequest = { showQrDialog = false },
                containerColor = p.surface,
                title = { Text("QR резервной копии", color = p.textPrimary) },
                text = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (qrBitmap != null) {
                            Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = "QR", modifier = Modifier.size(220.dp))
                        } else {
                            Text("Слишком большой объём данных для QR. Используйте экспорт в файл.", color = p.textSecondary)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showQrDialog = false }) { Text("Закрыть", color = p.accent) } }
            )
        }
    }

    private fun generateQrBitmap(content: String, size: Int = 512): Bitmap? = runCatching {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        bmp
    }.getOrNull()

    @Composable
    fun AdvancedSettingsScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()
        var showExcludedDialog by remember { mutableStateOf(false) }
        val retentions = listOf(1 to "1 час", 6 to "6 часов", 24 to "24 часа", 168 to "7 дней", 0 to "Всегда")

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Расширенные настройки", onBack = onBack, actionText = "Готово", onAction = onBack)

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
                SectionLabel("Соединения")
                QuadroCard {
                    StepperRow("Таймаут простоя", "Время ожидания для неактивных соединений", settings.idleTimeoutSec, 30, 60..3600) { v ->
                        vm.updateSettings { it.copy(idleTimeoutSec = v) }
                    }
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    StepperRow("TCP соединений", "Максимум одновременных TCP", settings.maxTcpConnections, 32, 32..2048) { v ->
                        vm.updateSettings { it.copy(maxTcpConnections = v) }
                    }
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 8.dp))
                    StepperRow("UDP соединений", "Максимум одновременных UDP", settings.maxUdpConnections, 16, 16..1024) { v ->
                        vm.updateSettings { it.copy(maxUdpConnections = v) }
                    }
                }

                SectionLabel("Сеть")
                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.Visibility,
                        title = "Анализ трафика",
                        subtitle = "Sniffing для определения протоколов",
                        checked = settings.trafficSniffing,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(trafficSniffing = v) } }
                    )
                }

                SectionLabel("Исключённые маршруты")
                QuadroCard {
                    QuadroSettingsNavRow(
                        icon = Icons.Default.DoNotDisturbOn,
                        iconTint = p.danger,
                        title = "Исключённые маршруты",
                        subtitle = "IP диапазоны, исключённые из туннеля (${settings.excludedCidrs.size})",
                        onClick = { showExcludedDialog = true }
                    )
                }

                SectionLabel("Отладка")
                QuadroCard {
                    Text("Хранение логов", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.5.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        retentions.forEach { (hrs, label) ->
                            val active = settings.logRetentionHours == hrs
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) p.accentSoft else p.surfaceVariant,
                                border = BorderStroke(1.dp, if (active) p.accent else p.border),
                                modifier = Modifier.clickable { vm.updateSettings { it.copy(logRetentionHours = hrs) } }
                            ) {
                                Text(
                                    label,
                                    color = if (active) p.accent else p.textSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showExcludedDialog) {
            var text by remember { mutableStateOf(settings.excludedCidrs.joinToString("\n")) }
            AlertDialog(
                onDismissRequest = { showExcludedDialog = false },
                containerColor = p.surface,
                title = { Text("Исключённые CIDR", color = p.textPrimary) },
                text = {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("По одному диапазону на строку") },
                        minLines = 4
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val list = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
                        vm.updateSettings { it.copy(excludedCidrs = list) }
                        showExcludedDialog = false
                    }) { Text("Сохранить", color = p.accent, fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = { showExcludedDialog = false }) { Text("Отмена") } }
            )
        }
    }

    @Composable
    private fun StepperRow(
        title: String,
        subtitle: String,
        value: Int,
        step: Int,
        range: IntRange,
        onChange: (Int) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(8.dp))
                    Text(value.toString(), color = p.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Text(subtitle, color = p.textSecondary, fontSize = 12.sp)
            }
            IconButton(onClick = { onChange((value - step).coerceIn(range)) }) {
                Icon(Icons.Default.Remove, null, tint = p.textPrimary)
            }
            IconButton(onClick = { onChange((value + step).coerceIn(range)) }) {
                Icon(Icons.Default.Add, null, tint = p.textPrimary)
            }
        }
    }

    @Composable
    fun LogsScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val clipboard = LocalClipboardManager.current
        val settings by vm.settings.collectAsState()
        val logs by vm.logs.collectAsState()
        var query by remember { mutableStateOf("") }
        var levelMenu by remember { mutableStateOf(false) }

        val filtered = remember(logs, query) {
            if (query.isBlank()) logs
            else logs.filter { it.message.contains(query, true) || it.tag.contains(query, true) }
        }

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Default.Close, null, tint = p.textPrimary) }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Логи туннеля", color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(runCatching { LogLevel.valueOf(settings.logLevel).label }.getOrDefault("Info"), color = p.textSecondary, fontSize = 12.sp)
                }
                Box {
                    TextButton(onClick = { levelMenu = true }) {
                        Text(runCatching { LogLevel.valueOf(settings.logLevel).label }.getOrDefault("Info"), color = p.accent)
                        Icon(Icons.Default.ArrowDropDown, null, tint = p.accent)
                    }
                    DropdownMenu(expanded = levelMenu, onDismissRequest = { levelMenu = false }, containerColor = p.surfaceVariant) {
                        LogLevel.entries.forEach { lvl ->
                            DropdownMenuItem(
                                text = { Text(lvl.label, color = p.textPrimary) },
                                onClick = {
                                    levelMenu = false
                                    vm.updateSettings { it.copy(logLevel = lvl.name) }
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Текст, IP или домен") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = p.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Все", color = p.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("${filtered.size}/${logs.size}", color = p.textSecondary, fontSize = 13.sp)
            }

            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filtered, key = { _, e -> e.id }) { idx, entry ->
                    val lineColor = when (entry.level) {
                        LogLevel.ERROR.name -> p.danger
                        LogLevel.WARNING.name -> p.warning
                        else -> p.textPrimary
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${idx + 1}",
                            color = p.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(26.dp)
                        )
                        Text(
                            "${entry.timestamp} [${entry.level}/${entry.tag}] ${entry.message}",
                            color = lineColor,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            HorizontalDivider(color = p.border)
            Row(
                modifier = Modifier.fillMaxWidth().background(p.surface).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LogActionBtn(Icons.Default.Refresh, "Обновить", p.accent) { vm.notify("Логи обновлены") }
                LogActionBtn(Icons.Default.ContentCopy, "Копировать", p.accent) {
                    clipboard.setText(AnnotatedString(TunnelLogStore.exportAsText()))
                    vm.notify("Логи скопированы")
                }
                LogActionBtn(Icons.Default.Share, "Экспорт", p.textPrimary) {
                    clipboard.setText(AnnotatedString(TunnelLogStore.exportAsText()))
                    vm.notify("Все логи скопированы для экспорта")
                }
                LogActionBtn(Icons.Default.Delete, "Удалить", p.danger) {
                    TunnelLogStore.clear()
                    vm.notify("Логи очищены")
                }
            }
        }
    }

    @Composable
    private fun LogActionBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit) {
        Column(
            modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(3.dp))
            Text(label, color = tint, fontSize = 11.sp)
        }
    }
    