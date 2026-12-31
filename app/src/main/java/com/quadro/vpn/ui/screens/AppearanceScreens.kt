    package com.quadro.vpn.ui.screens

    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.Image
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.res.painterResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.core.model.AppThemeMode
    import com.quadro.vpn.core.model.ConnectionStyle
    import com.quadro.vpn.core.util.AppIconManager
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.components.*
    import com.quadro.vpn.ui.theme.LocalQuadroPalette

    @Composable
    fun AppearanceScreen(
        vm: QuadroViewModel,
        onBack: () -> Unit,
        onOpenLanguage: () -> Unit,
        onOpenAppIcon: () -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Оформление", onBack = onBack, actionText = "Готово", onAction = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Quadro preview card
                QuadroCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("QUADRO", color = p.accent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = 1.4.sp)
                        Surface(shape = CircleShape, color = p.accentSoft) {
                            Text("● Protected", color = p.accent, fontSize = 11.5.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(14.dp), color = p.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, null, tint = p.accent)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Connected", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Netherlands #1", color = p.textSecondary, fontSize = 12.sp)
                            }
                            Text("🇳🇱", fontSize = 22.sp)
                        }
                    }
                }

                // Theme selector cards
                AppThemeMode.entries.forEach { mode ->
                    val selected = settings.themeMode == mode.name
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) p.accentSoft else p.surface,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) p.accent else p.border),
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.updateSettings { it.copy(themeMode = mode.name) }
                        }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(mode.subtitle, color = p.textSecondary, fontSize = 12.sp)
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, null, tint = p.accent)
                            }
                        }
                    }
                }

                SectionLabel("Дополнительно")
                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.AutoAwesome,
                        title = "Material You",
                        subtitle = "Использовать цвета обоев системы",
                        checked = settings.materialYou,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(materialYou = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Contrast,
                        title = "AMOLED чёрный",
                        subtitle = "Чистый чёрный фон — экономит заряд на OLED",
                        checked = settings.amoledBlack,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(amoledBlack = v) } }
                    )
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Celebration,
                        title = "Праздничное оформление",
                        subtitle = "Новогодняя гирлянда в шапке",
                        checked = settings.festiveDecor,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(festiveDecor = v) } }
                    )
                }

                SectionLabel("Размер текста")
                QuadroCard {
                    Text("Съешь ещё этих мягких французских булок", color = p.textPrimary, fontSize = (14f * settings.textScale).sp)
                    Spacer(Modifier.height(8.dp))
                    Slider(
                        value = settings.textScale,
                        onValueChange = { v -> vm.updateSettings { it.copy(textScale = v) } },
                        valueRange = 0.85f..1.25f,
                        steps = 7,
                        colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Меньше", color = p.textSecondary, fontSize = 11.5.sp)
                        Text("Обычный", color = p.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        Text("Больше", color = p.textSecondary, fontSize = 11.5.sp)
                    }
                }

                SectionLabel("Стиль подключения")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ConnectionStyle.entries.forEach { st ->
                        val active = settings.connectionStyle == st.name
                        Surface(
                            modifier = Modifier.weight(1f).clickable { vm.updateSettings { it.copy(connectionStyle = st.name) } },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) p.accentSoft else p.surface,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) p.accent else p.border)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    if (st == ConnectionStyle.CLASSIC) Icons.Default.RadioButtonChecked else Icons.Default.ToggleOn,
                                    null,
                                    tint = if (active) p.accent else p.textSecondary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(st.label, color = if (active) p.accent else p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                QuadroCard {
                    QuadroToggleRow(
                        icon = Icons.Default.VerticalAlignTop,
                        title = "Закрепить кнопку подключения",
                        subtitle = "В классическом режиме прокручивается только список серверов",
                        checked = settings.pinConnectButton,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(pinConnectButton = v) } }
                    )
                }

                QuadroCard {
                    QuadroSettingsNavRow(icon = Icons.Default.Language, title = "Язык", onClick = onOpenLanguage)
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroSettingsNavRow(icon = Icons.Default.AppShortcut, title = "Иконка приложения", onClick = onOpenAppIcon)
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 4.dp))
                    QuadroToggleRow(
                        icon = Icons.Default.Vibration,
                        title = "Вибрация",
                        subtitle = "Виброотклик при нажатиях и действиях",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { v -> vm.updateSettings { it.copy(hapticFeedback = v) } }
                    )
                }
            }
        }
    }

    @Composable
    fun LanguageScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()
        val languages = listOf(
            Triple("auto", "Auto", "System · 🌐"),
            Triple("ru", "Русский", "Russian · 🇷🇺"),
            Triple("en", "English", "English · 🇬🇧"),
            Triple("zh", "简体中文", "Chinese · 🇨🇳"),
            Triple("fa", "فارسی", "Persian · 🇮🇷"),
            Triple("ko", "한국어", "Korean · 🇰🇷"),
            Triple("tk", "Türkmen", "Turkmen · 🇹🇲"),
            Triple("uz", "O‘zbek", "Uzbek · 🇺🇿"),
            Triple("az", "Azərbaycan", "Azerbaijani · 🇦🇿"),
            Triple("kk", "Қазақ", "Kazakh · 🇰🇿")
        )

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Язык", onBack = onBack, actionText = "Готово", onAction = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                QuadroCard {
                    languages.forEachIndexed { idx, (code, nativeName, desc) ->
                        val selected = settings.languageCode == code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.updateSettings { it.copy(languageCode = code) } }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(nativeName, color = p.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                                Text(desc, color = p.textSecondary, fontSize = 12.sp)
                            }
                            if (selected) Icon(Icons.Default.CheckCircle, null, tint = p.accent)
                        }
                        if (idx < languages.lastIndex) HorizontalDivider(color = p.border)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Для полного применения языка требуется перезапуск приложения",
                    color = p.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    @Composable
    fun AppIconScreen(vm: QuadroViewModel, onBack: () -> Unit) {
        val p = LocalQuadroPalette.current
        val settings by vm.settings.collectAsState()
        val current = AppIconManager.options.find { it.id == settings.appIconId } ?: AppIconManager.options.first()

        Column(modifier = Modifier.fillMaxSize().background(p.bg)) {
            FestiveGarlandBar(visible = settings.festiveDecor)
            QuadroSubScreenHeader(title = "Иконка приложения", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = current.previewRes),
                    contentDescription = current.label,
                    modifier = Modifier.size(92.dp).clip(RoundedCornerShape(22.dp))
                )
                Spacer(Modifier.height(8.dp))
                Text(current.label, color = p.textSecondary, fontSize = 14.sp)
                Spacer(Modifier.height(20.dp))

                QuadroCard {
                    AppIconManager.options.chunked(4).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { opt ->
                                val selected = opt.id == settings.appIconId
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { vm.selectAppIcon(opt.id) }
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) p.accent else p.border),
                                        color = Color.Transparent
                                    ) {
                                        Image(
                                            painter = painterResource(id = opt.previewRes),
                                            contentDescription = opt.label,
                                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(opt.label, color = if (selected) p.accent else p.textSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    