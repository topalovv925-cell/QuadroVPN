    package com.quadro.vpn.ui.theme

    import android.os.Build
    import androidx.compose.foundation.isSystemInDarkTheme
    import androidx.compose.material3.*
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.CompositionLocalProvider
    import androidx.compose.runtime.staticCompositionLocalOf
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.unit.Density
    import com.quadro.vpn.core.model.AppThemeMode

    data class QuadroPalette(
        val bg: Color,
        val surface: Color,
        val surfaceVariant: Color,
        val border: Color,
        val accent: Color,
        val accentSoft: Color,
        val onAccent: Color,
        val textPrimary: Color,
        val textSecondary: Color,
        val success: Color,
        val warning: Color,
        val danger: Color
    )

    val LocalQuadroPalette = staticCompositionLocalOf { GoldDarkPalette }

    val GoldDarkPalette = QuadroPalette(
        bg = Color(0xFF0A0B0E),
        surface = Color(0xFF13151B),
        surfaceVariant = Color(0xFF1B1E27),
        border = Color(0xFF2B2518),
        accent = Color(0xFFF5C451),
        accentSoft = Color(0xFF2E2613),
        onAccent = Color(0xFF110D04),
        textPrimary = Color(0xFFF5F3EC),
        textSecondary = Color(0xFF9C988C),
        success = Color(0xFF3FD689),
        warning = Color(0xFFF5B841),
        danger = Color(0xFFEF5350)
    )

    val EmeraldDarkPalette = QuadroPalette(
        bg = Color(0xFF0B140E),
        surface = Color(0xFF121F16),
        surfaceVariant = Color(0xFF192B1F),
        border = Color(0xFF263F2D),
        accent = Color(0xFFB5E853),
        accentSoft = Color(0xFF243819),
        onAccent = Color(0xFF0E1709),
        textPrimary = Color(0xFFF0F5F0),
        textSecondary = Color(0xFF8EA393),
        success = Color(0xFF4ADE80),
        warning = Color(0xFFFACC15),
        danger = Color(0xFFEF5350)
    )

    val SapphireDarkPalette = QuadroPalette(
        bg = Color(0xFF0B0E14),
        surface = Color(0xFF121722),
        surfaceVariant = Color(0xFF1A2233),
        border = Color(0xFF253047),
        accent = Color(0xFF60A5FA),
        accentSoft = Color(0xFF172542),
        onAccent = Color(0xFF071324),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        success = Color(0xFF34D399),
        warning = Color(0xFFFBBF24),
        danger = Color(0xFFF87171)
    )

    val LightSoftPalette = QuadroPalette(
        bg = Color(0xFFF6F4EE),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEEE9DC),
        border = Color(0xFFE0D7C3),
        accent = Color(0xFFC78E1E),
        accentSoft = Color(0xFFF7EBD0),
        onAccent = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF1A1814),
        textSecondary = Color(0xFF6B6558),
        success = Color(0xFF16A34A),
        warning = Color(0xFFD97706),
        danger = Color(0xFFDC2626)
    )

    @Composable
    fun QuadroTheme(
        themeModeName: String,
        amoledBlack: Boolean,
        materialYou: Boolean,
        textScale: Float,
        content: @Composable () -> Unit
    ) {
        val mode = runCatching { AppThemeMode.valueOf(themeModeName) }.getOrDefault(AppThemeMode.GOLD)
        val systemDark = isSystemInDarkTheme()
        val isLight = mode == AppThemeMode.LIGHT || (mode == AppThemeMode.AUTO && !systemDark)

        var palette = when (mode) {
            AppThemeMode.GOLD -> GoldDarkPalette
            AppThemeMode.EMERALD -> EmeraldDarkPalette
            AppThemeMode.DARK -> SapphireDarkPalette
            AppThemeMode.LIGHT -> LightSoftPalette
            AppThemeMode.AUTO -> if (systemDark) GoldDarkPalette else LightSoftPalette
        }

        if (amoledBlack && !isLight) {
            palette = palette.copy(bg = Color(0xFF000000), surface = Color(0xFF0B0C0F))
        }

        val context = LocalContext.current
        val colorScheme = if (materialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
        } else if (isLight) {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                background = palette.bg,
                surface = palette.surface,
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary,
                error = palette.danger
            )
        } else {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                background = palette.bg,
                surface = palette.surface,
                onBackground = palette.textPrimary,
                onSurface = palette.textPrimary,
                error = palette.danger
            )
        }

        val currentDensity = LocalDensity.current
        val scaledDensity = Density(
            density = currentDensity.density,
            fontScale = (currentDensity.fontScale * textScale).coerceIn(0.8f, 1.35f)
        )

        CompositionLocalProvider(
            LocalQuadroPalette provides palette,
            LocalDensity provides scaledDensity
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                content = content
            )
        }
    }
    