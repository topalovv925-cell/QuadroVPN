    package com.quadro.vpn.ui.components

    import androidx.compose.animation.core.*
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.Canvas
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ArrowBack
    import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.graphics.Brush
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.quadro.vpn.core.model.PingDisplayMode
    import com.quadro.vpn.core.model.ProviderProfile
    import com.quadro.vpn.core.model.ServerConfig
    import com.quadro.vpn.core.parser.ConfigParser
    import com.quadro.vpn.ui.theme.LocalQuadroPalette
    import java.text.SimpleDateFormat
    import java.util.Date
    import java.util.Locale
    import kotlin.math.sin

    @Composable
    fun FestiveGarlandBar(visible: Boolean) {
        if (!visible) return
        val infinite = rememberInfiniteTransition(label = "garland")
        val phase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 6.283f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
            label = "phase"
        )
        val bulbColors = listOf(
            Color(0xFFFF5252), Color(0xFFFFD740), Color(0xFF40C4FF),
            Color(0xFF69F0AE), Color(0xFFE040FB), Color(0xFFFFAB40)
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val count = 14
            val step = size.width / count
            for (i in 0 until count) {
                val x = step * i + step / 2f
                val y = 8f + sin(i * 0.9f) * 3f
                val glow = 0.55f + 0.45f * sin(phase + i * 0.7f)
                val color = bulbColors[i % bulbColors.size]
                drawCircle(color = color.copy(alpha = glow * 0.35f), radius = 12f, center = Offset(x, y))
                drawCircle(color = color.copy(alpha = glow), radius = 5.5f, center = Offset(x, y))
            }
        }
    }

    @Composable
    fun QuadroSubScreenHeader(
        title: String,
        onBack: () -> Unit,
        actionText: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        val p = LocalQuadroPalette.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = p.textPrimary)
            }
            Text(
                text = title,
                color = p.textPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (actionText != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(actionText, color = p.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    @Composable
    fun SectionLabel(text: String) {
        val p = LocalQuadroPalette.current
        Text(
            text = text.uppercase(),
            color = p.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp)
        )
    }

    @Composable
    fun QuadroCard(
        modifier: Modifier = Modifier,
        content: @Composable ColumnScope.() -> Unit
    ) {
        val p = LocalQuadroPalette.current
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.border)
        ) {
            Column(modifier = Modifier.padding(14.dp), content = content)
        }
    }

    @Composable
    fun QuadroSettingsNavRow(
        icon: ImageVector,
        iconTint: Color? = null,
        title: String,
        subtitle: String? = null,
        trailingText: String? = null,
        onClick: () -> Unit
    ) {
        val p = LocalQuadroPalette.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background((iconTint ?: p.accent).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint ?: p.accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, color = p.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
            if (!trailingText.isNullOrBlank()) {
                Text(trailingText, color = p.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(end = 4.dp))
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = p.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }

    @Composable
    fun QuadroToggleRow(
        icon: ImageVector? = null,
        iconTint: Color? = null,
        title: String,
        subtitle: String? = null,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit
    ) {
        val p = LocalQuadroPalette.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background((iconTint ?: p.accent).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint ?: p.accent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title, color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, color = p.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = p.onAccent,
                    checkedTrackColor = p.accent,
                    uncheckedThumbColor = p.textSecondary,
                    uncheckedTrackColor = p.surfaceVariant,
                    uncheckedBorderColor = p.border
                )
            )
        }
    }

    @Composable
    fun ProviderCard(
        provider: ProviderProfile,
        servers: List<ServerConfig>,
        selectedServerId: String?,
        expanded: Boolean,
        pingDisplayMode: PingDisplayMode,
        onToggleExpand: () -> Unit,
        onRefresh: () -> Unit,
        onPing: () -> Unit,
        onOpenSettings: () -> Unit,
        onShare: () -> Unit,
        onSendToTv: () -> Unit,
        onDelete: () -> Unit,
        onOpenUrl: (String) -> Unit,
        onSelectServer: (String) -> Unit,
        pingingServerIds: Set<String> = emptySet()
    ) {
        val p = LocalQuadroPalette.current
        var menuExpanded by remember { mutableStateOf(false) }

        val nowSec = System.currentTimeMillis() / 1000L
        val daysLeft = provider.expireTimestampSec?.let { ((it - nowSec) / 86400L).toInt() }
        val isExpired = daysLeft != null && daysLeft < 0
        val progress = if (provider.totalBytes > 0L) {
            (provider.usedBytes.toFloat() / provider.totalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val sdf = remember { SimpleDateFormat("dd.MM.yy, HH:mm", Locale.getDefault()) }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.border)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleExpand)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (expanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = p.textSecondary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = provider.name,
                            color = p.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Обновить", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onPing, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Speed, contentDescription = "Пинг", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.MoreHoriz, contentDescription = "Меню", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = p.surfaceVariant
                        ) {
                            DropdownMenuItem(
                                text = { Text("Настройки", color = p.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Settings, null, tint = p.textSecondary) },
                                onClick = { menuExpanded = false; onOpenSettings() }
                            )
                            DropdownMenuItem(
                                text = { Text("Отправить на TV", color = p.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Tv, null, tint = p.textSecondary) },
                                onClick = { menuExpanded = false; onSendToTv() }
                            )
                            DropdownMenuItem(
                                text = { Text("Поделиться", color = p.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Share, null, tint = p.textSecondary) },
                                onClick = { menuExpanded = false; onShare() }
                            )
                            HorizontalDivider(color = p.border)
                            DropdownMenuItem(
                                text = { Text("Удалить", color = p.danger) },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = p.danger) },
                                onClick = { menuExpanded = false; onDelete() }
                            )
                        }
                    }
                }

                if (provider.totalBytes > 0L || provider.expireTimestampSec != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isExpired -> "Истёк"
                                daysLeft != null -> "Осталось $daysLeft дн."
                                else -> "Активна"
                            },
                            color = if (isExpired) p.danger else p.textSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.width(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape),
                            color = if (isExpired) p.danger else p.accent,
                            trackColor = p.surfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${formatBytes(provider.usedBytes)} / ${if (provider.totalBytes > 0) formatBytes(provider.totalBytes) else "∞"}",
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (!provider.announcement.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = provider.announcement,
                        color = p.textSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }

                if (!provider.supportUrl.isNullOrBlank() || !provider.websiteUrl.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        provider.supportUrl?.takeIf { it.isNotBlank() }?.let { url ->
                            AssistChip(
                                onClick = { onOpenUrl(url) },
                                label = { Text("Поддержка", fontSize = 12.sp, color = p.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.HelpOutline, null, tint = p.accent, modifier = Modifier.size(16.dp)) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = p.surfaceVariant),
                                border = BorderStroke(1.dp, p.border)
                            )
                        }
                        provider.websiteUrl?.takeIf { it.isNotBlank() }?.let { url ->
                            AssistChip(
                                onClick = { onOpenUrl(url) },
                                label = { Text("Сайт", fontSize = 12.sp, color = p.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Language, null, tint = p.accent, modifier = Modifier.size(16.dp)) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = p.surfaceVariant),
                                border = BorderStroke(1.dp, p.border)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "${sdf.format(Date(provider.lastUpdatedMillis))} · ${servers.size}",
                        color = p.textSecondary,
                        fontSize = 11.sp
                    )
                }

                if (expanded && servers.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        servers.forEach { server ->
                            ServerItemRow(
                                server = server,
                                selected = server.id == selectedServerId,
                                pingDisplayMode = pingDisplayMode,
                                isPinging = server.id in pingingServerIds,
                                onClick = { onSelectServer(server.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ServerItemRow(
        server: ServerConfig,
        selected: Boolean,
        pingDisplayMode: PingDisplayMode,
        isPinging: Boolean = false,
        onClick: () -> Unit
    ) {
        val p = LocalQuadroPalette.current
        val borderBrush = if (selected) {
            Brush.horizontalGradient(listOf(p.accent, p.accent.copy(alpha = 0.55f)))
        } else {
            Brush.horizontalGradient(listOf(p.border, p.border))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) p.accentSoft else p.surfaceVariant.copy(alpha = 0.65f))
                .border(if (selected) 1.5.dp else 1.dp, borderBrush, RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ConfigParser.countryFlagEmoji(server.countryCode),
                fontSize = 22.sp,
                modifier = Modifier.padding(end = 10.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = server.name,
                    color = p.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(server.protocol, color = Color(0xFF60A5FA), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("·", color = p.textSecondary, fontSize = 11.sp)
                    Text(server.transport, color = p.textSecondary, fontSize = 11.sp)
                    Text("·", color = p.textSecondary, fontSize = 11.sp)
                    Text(server.security, color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Text("·", color = p.textSecondary, fontSize = 11.sp)
                    Text(server.formatBadge, color = p.warning, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.width(8.dp))
            PingBadge(pingMs = server.pingMs, mode = pingDisplayMode, isPinging = isPinging)
        }
    }

    @Composable
    fun PingBadge(pingMs: Int?, mode: PingDisplayMode, isPinging: Boolean = false) {
        val p = LocalQuadroPalette.current
        if (isPinging) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = p.accent
            )
            return
        }
        val (color, label) = when {
            pingMs == null -> p.textSecondary to "—"
            pingMs < 0 -> p.danger to "n/a"
            pingMs < 120 -> p.success to "${pingMs}ms"
            pingMs < 260 -> p.warning to "${pingMs}ms"
            else -> p.danger to "${pingMs}ms"
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (mode == PingDisplayMode.INDICATOR || mode == PingDisplayMode.BOTH || mode == PingDisplayMode.DOTS) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            }
            if (mode != PingDisplayMode.DOTS && mode != PingDisplayMode.INDICATOR) {
                Text(label, color = if (pingMs != null && pingMs < 0) p.danger else p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
    