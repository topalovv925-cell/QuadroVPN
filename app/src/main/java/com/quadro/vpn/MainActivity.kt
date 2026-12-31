    package com.quadro.vpn

    import android.app.Activity
    import android.content.Intent
    import android.net.Uri
    import android.os.Bundle
    import androidx.activity.ComponentActivity
    import androidx.activity.compose.rememberLauncherForActivityResult
    import androidx.activity.compose.setContent
    import androidx.activity.result.contract.ActivityResultContracts
    import androidx.activity.viewModels
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.Dns
    import androidx.compose.material.icons.filled.Home
    import androidx.compose.material.icons.filled.Settings
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.navigation.compose.NavHost
    import androidx.navigation.compose.composable
    import androidx.navigation.compose.currentBackStackEntryAsState
    import androidx.navigation.compose.rememberNavController
    import com.quadro.vpn.core.model.ProviderProfile
    import com.quadro.vpn.ui.QuadroViewModel
    import com.quadro.vpn.ui.screens.*
    import com.quadro.vpn.ui.theme.LocalQuadroPalette
    import com.quadro.vpn.ui.theme.QuadroTheme

    class MainActivity : ComponentActivity() {

        private val vm: QuadroViewModel by viewModels()

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            intent?.data?.let { vm.handleDeepLink(it) }

            setContent {
                val settings by vm.settings.collectAsState()
                QuadroTheme(
                    themeModeName = settings.themeMode,
                    amoledBlack = settings.amoledBlack,
                    materialYou = settings.materialYou,
                    textScale = settings.textScale
                ) {
                    QuadroMainApp(vm = vm)
                }
            }
        }

        override fun onNewIntent(intent: Intent) {
            super.onNewIntent(intent)
            intent.data?.let { vm.handleDeepLink(it) }
        }
    }

    @Composable
    private fun QuadroMainApp(vm: QuadroViewModel) {
        val p = LocalQuadroPalette.current
        val ctx = LocalContext.current
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        var showAddSheet by remember { mutableStateOf(false) }
        var editingProvider by remember { mutableStateOf<ProviderProfile?>(null) }

        // VPN permission launcher
        val vpnPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == Activity.RESULT_OK) vm.onVpnPermissionGranted()
            else vm.notify("Разрешение VPN не предоставлено")
        }

        // Config file picker
        val configFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val text = runCatching { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
                if (!text.isNullOrBlank()) vm.importInput(text) else vm.notify("Не удалось прочитать файл")
            }
        }

        // Backup export launcher
        val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                runCatching {
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.buildBackupJson().toByteArray()) }
                }.onSuccess { vm.notify("Резервная копия сохранена") }
                    .onFailure { vm.notify("Ошибка сохранения файла") }
            }
        }

        // Backup restore launcher
        val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val text = runCatching { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
                if (!text.isNullOrBlank()) vm.restoreBackup(text) else vm.notify("Не удалось прочитать резервную копию")
            }
        }

        LaunchedEffect(Unit) {
            vm.vpnPermissionRequest.collect { intent -> vpnPermLauncher.launch(intent) }
        }
        LaunchedEffect(Unit) {
            vm.snackbarMessage.collect { msg -> snackbarHostState.showSnackbar(msg) }
        }

        val openUrl: (String) -> Unit = { url ->
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }

        val shareProvider: (ProviderProfile) -> Unit = { provider ->
            val payload = provider.subscriptionUrl ?: provider.name
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, payload)
            }
            ctx.startActivity(Intent.createChooser(sendIntent, "Поделиться провайдером"))
        }

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: "home"
        val showBottomBar = currentRoute in setOf("home", "servers", "settings")

        Box(modifier = Modifier.fillMaxSize().background(p.bg)) {
            Scaffold(
                containerColor = p.bg,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                vm = vm,
                                onOpenAddConfig = { showAddSheet = true },
                                onOpenProviderSettings = { editingProvider = it },
                                onOpenRouting = { navController.navigate("routing") },
                                onShareProvider = shareProvider,
                                onOpenUrl = openUrl
                            )
                        }
                        composable("servers") {
                            ServersScreen(
                                vm = vm,
                                onOpenAddConfig = { showAddSheet = true },
                                onOpenProviderSettings = { editingProvider = it },
                                onShareProvider = shareProvider,
                                onOpenUrl = openUrl
                            )
                        }
                        composable("settings") {
                            SettingsScreen(vm = vm, onNavigate = { navController.navigate(it) })
                        }
                        composable("per_app_proxy") {
                            PerAppProxyScreen(vm = vm, onBack = { navController.popBackStack() })
                        }
                        composable("appearance") {
                            AppearanceScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onOpenLanguage = { navController.navigate("language") },
                                onOpenAppIcon = { navController.navigate("app_icon") }
                            )
                        }
                        composable("language") { LanguageScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("app_icon") { AppIconScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("connection") { ConnectionSettingsScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("tunnel") {
                            TunnelSettingsScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onOpenRouting = { navController.navigate("routing") }
                            )
                        }
                        composable("routing") { RoutingSettingsScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("providers_settings") { ProviderGlobalSettingsScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("ping_settings") { PingSettingsScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("about") { AboutScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("url_schemes") { UrlSchemesScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("backup") {
                            BackupScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onExportFile = { exportBackupLauncher.launch("quadro_backup.json") },
                                onImportFile = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                            )
                        }
                        composable("advanced") { AdvancedSettingsScreen(vm = vm, onBack = { navController.popBackStack() }) }
                        composable("logs") { LogsScreen(vm = vm, onBack = { navController.popBackStack() }) }
                    }
                }
            }

            if (showBottomBar) {
                QuadroFloatingBottomBar(
                    currentRoute = currentRoute,
                    onSelect = { route ->
                        if (route != currentRoute) {
                            navController.navigate(route) {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        if (showAddSheet) {
            AddConfigBottomSheet(
                onDismiss = { showAddSheet = false },
                onImportText = { vm.importInput(it) },
                onPickFile = { configFileLauncher.launch(arrayOf("*/*")) },
                onAddManualProtocol = { proto, name, host, port, user, pass ->
                    vm.addManualProtocolServer(proto, name, host, port, user, pass)
                }
            )
        }

        editingProvider?.let { provider ->
            ProviderSettingsBottomSheet(
                provider = provider,
                onDismiss = { editingProvider = null },
                onOpenUrl = openUrl,
                onSave = { vm.updateProvider(it) }
            )
        }
    }

    @Composable
    private fun QuadroFloatingBottomBar(
        currentRoute: String,
        onSelect: (String) -> Unit,
        modifier: Modifier = Modifier
    ) {
        val p = LocalQuadroPalette.current
        val tabs = listOf(
            Triple("home", "Главная", Icons.Default.Home),
            Triple("servers", "Серверы", Icons.Default.Dns),
            Triple("settings", "Настройки", Icons.Default.Settings)
        )
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = p.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, p.border),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEach { (route, label, icon) ->
                    val selected = currentRoute == route
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) p.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { onSelect(route) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                icon,
                                contentDescription = label,
                                tint = if (selected) p.accent else p.textSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                label,
                                color = if (selected) p.accent else p.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
    