package com.wamda.app

import android.Manifest
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.wamda.app.data.Prefs
import com.wamda.app.dns.DnsVpnService
import com.wamda.app.ui.WamdaApp
import java.io.File

class MainActivity : ComponentActivity() {

    private lateinit var prefs: Prefs
    private var pendingResolver: String? = null

    private val consent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            launchService(pendingResolver)
        }
        pendingResolver = null
    }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = Prefs(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            WamdaApp(
                prefs = prefs,
                onConnect = ::connect,
                onDisconnect = ::disconnect,
                onInstall = ::install
            )
        }
    }

    private fun connect(resolverId: String) {
        val request = VpnService.prepare(this)
        if (request != null) {
            pendingResolver = resolverId
            consent.launch(request)
        } else {
            launchService(resolverId)
        }
    }

    private fun launchService(resolverId: String?) {
        val intent = Intent(this, DnsVpnService::class.java).apply {
            action = DnsVpnService.ACTION_CONNECT
            putExtra(DnsVpnService.EXTRA_RESOLVER, resolverId)
        }
        startForegroundService(intent)
    }

    private fun disconnect() {
        val intent = Intent(this, DnsVpnService::class.java).setAction(DnsVpnService.ACTION_DISCONNECT)
        startService(intent)
    }

    private fun install(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }
}
