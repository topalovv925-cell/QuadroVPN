    package com.quadro.vpn.core.util

    import android.content.ComponentName
    import android.content.Context
    import android.content.pm.PackageManager
    import com.quadro.vpn.R

    data class QuadroIconOption(
        val id: String,
        val label: String,
        val aliasClassName: String,
        val previewRes: Int
    )

    object AppIconManager {
        val options = listOf(
            QuadroIconOption("default", "Default", "com.quadro.vpn.MainActivity", R.drawable.preview_ic_launcher),
            QuadroIconOption("obsidian", "Obsidian", "com.quadro.vpn.MainActivityObsidian", R.drawable.preview_ic_launcher_obsidian),
            QuadroIconOption("gold", "Gold Glow", "com.quadro.vpn.MainActivityGold", R.drawable.preview_ic_launcher_gold),
            QuadroIconOption("emerald", "Emerald", "com.quadro.vpn.MainActivityEmerald", R.drawable.preview_ic_launcher_emerald),
            QuadroIconOption("royal", "Royal", "com.quadro.vpn.MainActivityRoyal", R.drawable.preview_ic_launcher_royal),
            QuadroIconOption("crimson", "Holiday", "com.quadro.vpn.MainActivityCrimson", R.drawable.preview_ic_launcher_crimson),
            QuadroIconOption("platinum", "Platinum", "com.quadro.vpn.MainActivityPlatinum", R.drawable.preview_ic_launcher_platinum),
            QuadroIconOption("light", "Ivory", "com.quadro.vpn.MainActivityLight", R.drawable.preview_ic_launcher_light)
        )

        fun applyIcon(context: Context, iconId: String) {
            val pm = context.packageManager
            val pkg = context.packageName
            options.forEach { opt ->
                val state = if (opt.id == iconId) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, opt.aliasClassName),
                        state,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
    