package com.izone.vpn

import android.content.Context
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.ByteArrayInputStream

/**
 * Official WireGuard userspace backend. The profile is loaded from the
 * encrypted on-device vault and is never embedded in source control.
 */
class WireGuardController(context: Context) {
    private val backend = GoBackend(context.applicationContext)
    private val tunnel = object : Tunnel {
        override fun getName(): String = "izone"
        override fun onStateChange(newState: Tunnel.State) = Unit
    }

    @Synchronized
    fun start(configText: String) {
        require(configText.contains("[Interface]", ignoreCase = true) &&
            configText.contains("[Peer]", ignoreCase = true)) {
            "ملف WireGuard غير مكتمل: يجب أن يحتوي على Interface و Peer."
        }
        val config = Config.parse(ByteArrayInputStream(configText.toByteArray(Charsets.UTF_8)))
        require(config.peers.isNotEmpty()) { "لا يوجد Peer في ملف الاتصال." }
        backend.setState(tunnel, Tunnel.State.UP, config)
    }

    @Synchronized
    fun stop() {
        backend.setState(tunnel, Tunnel.State.DOWN, null)
    }
}
