package com.vannchhai.chhaivpn.service

import android.net.VpnService
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.vannchhai.chhaivpn.model.ConnectionState

class VpnTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val state = VpnStateManager.connectionState.value
        qsTile?.apply {
            this.state = when (state) {
                ConnectionState.CONNECTED, ConnectionState.CONNECTING -> Tile.STATE_ACTIVE
                else -> Tile.STATE_INACTIVE
            }
            label = "ChhaiVPN"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val current = VpnStateManager.connectionState.value
        if (current == ConnectionState.CONNECTED || current == ConnectionState.CONNECTING) {
            ChhaiVpnService.stop(this)
        } else {
            val prepare = VpnService.prepare(this)
            if (prepare == null) {
                ChhaiVpnService.start(this)
            }
        }
        onStartListening()
    }
}
