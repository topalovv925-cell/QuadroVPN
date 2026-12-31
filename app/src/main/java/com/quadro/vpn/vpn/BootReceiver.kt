    package com.quadro.vpn.vpn

    import android.content.BroadcastReceiver
    import android.content.Context
    import android.content.Intent
    import com.quadro.vpn.core.storage.QuadroRepository
    import kotlinx.coroutines.CoroutineScope
    import kotlinx.coroutines.Dispatchers
    import kotlinx.coroutines.flow.first
    import kotlinx.coroutines.launch

    class BootReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = QuadroRepository(context)
                    val settings = repo.settingsFlow.first()
                    if (settings.autoConnectOnBoot) {
                        val launch = Intent(context, com.quadro.vpn.MainActivity::class.java).apply {
                            action = Intent.ACTION_VIEW
                            data = android.net.Uri.parse("quadro://connect")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(launch)
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }
    