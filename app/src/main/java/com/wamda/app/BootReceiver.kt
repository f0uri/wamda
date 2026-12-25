package com.wamda.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wamda.app.data.Prefs
import com.wamda.app.dns.DnsVpnService

/**
 * Reconnects after a reboot only when he turned that on in settings.
 * Android does not bring a VpnService back on its own, so this is the only way it can happen.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!Prefs(context).bootReconnect) return
        val start = Intent(context, DnsVpnService::class.java).setAction(DnsVpnService.ACTION_CONNECT)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(start)
            } else {
                context.startService(start)
            }
        } catch (_: Exception) {
        }
    }
}
