    package com.quadro.vpn.vpn

    import android.content.ComponentName
    import android.content.Context
    import android.content.Intent
    import android.os.Build
    import android.service.quicksettings.Tile
    import android.service.quicksettings.TileService
    import com.quadro.vpn.MainActivity
    import com.quadro.vpn.core.model.ConnectionState

    class QuadroTileService : TileService() {

        override fun onStartListening() {
            super.onStartListening()
            refreshTile()
        }

        override fun onClick() {
            super.onClick()
            val state = QuadroVpnService.state.value
            if (state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING) {
                startService(Intent(this, QuadroVpnService::class.java).setAction(QuadroVpnService.ACTION_STOP))
            } else {
                val intent = Intent(this, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = android.net.Uri.parse("quadro://connect")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivityAndCollapse(intent)
            }
            refreshTile()
        }

        private fun refreshTile() {
            val tile = qsTile ?: return
            val state = QuadroVpnService.state.value
            val serverName = QuadroVpnService.activeServerName.value
            tile.state = when (state) {
                ConnectionState.CONNECTED -> Tile.STATE_ACTIVE
                ConnectionState.CONNECTING, ConnectionState.DISCONNECTING -> Tile.STATE_UNAVAILABLE
                ConnectionState.DISCONNECTED -> Tile.STATE_INACTIVE
            }
            tile.label = "Quadro"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = when (state) {
                    ConnectionState.CONNECTED -> serverName ?: "Подключено"
                    ConnectionState.CONNECTING -> "Подключение..."
                    else -> "Отключено"
                }
            }
            tile.updateTile()
        }

        companion object {
            fun requestTileUpdate(context: Context) {
                runCatching {
                    requestListeningState(context, ComponentName(context, QuadroTileService::class.java))
                }
            }
        }
    }
    