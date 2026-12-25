package com.wamda.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wamda.app.BuildConfig
import com.wamda.app.data.Prefs
import com.wamda.app.data.Resolver
import com.wamda.app.data.Resolvers
import com.wamda.app.data.Updater
import com.wamda.app.dns.Probe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Everything the one screen shows, measured on this phone. */
class HomeState(
    private val context: Context,
    private val prefs: Prefs,
    private val scope: CoroutineScope
) {

    var selectedId by mutableStateOf(prefs.resolverId)
        private set

    var systemLabel by mutableStateOf<String?>(null)
        private set

    var systemDnsMs by mutableStateOf<Long?>(null)
        private set

    var dnsAfter by mutableStateOf<Long?>(null)
        private set

    var siteBefore by mutableStateOf<Long?>(null)
        private set

    var siteAfter by mutableStateOf<Long?>(null)
        private set

    var latencies by mutableStateOf<Map<String, Long>>(emptyMap())
        private set

    var measuring by mutableStateOf(false)
        private set

    var update by mutableStateOf<Updater.Info?>(null)
        private set

    var updateProgress by mutableStateOf(0)
        private set

    var updateBusy by mutableStateOf(false)
        private set

    var connected by mutableStateOf(false)
        private set

    val selected: Resolver get() = Resolvers.byId(selectedId)

    val fastestId: String? get() = latencies.minByOrNull { it.value }?.key

    fun start() {
        scope.launch {
            measure()
            update = Updater.check(BuildConfig.REPO, BuildConfig.VERSION_CODE)
        }
    }

    fun remeasure() {
        scope.launch { measure() }
    }

    fun pick(id: String) {
        selectedId = id
        prefs.resolverId = id
    }

    fun onConnectedChanged(value: Boolean) {
        connected = value
        if (value) {
            scope.launch {
                val dns = withContext(Dispatchers.IO) { Probe.dnsMs(Resolvers.byId(selectedId).ipv4) }
                val site = withContext(Dispatchers.IO) { Probe.siteStartMs() }
                dnsAfter = dns
                siteAfter = site
            }
        } else {
            dnsAfter = null
            siteAfter = null
        }
    }

    private suspend fun measure() {
        measuring = true
        val result = withContext(Dispatchers.IO) {
            val servers = Probe.systemDns(context)
            val first = servers.firstOrNull { it.count { c -> c == '.' } == 3 }
            val systemMs = first?.let { Probe.dnsMs(it) }
            val found = Resolvers.all.mapNotNull { resolver ->
                Probe.dnsMs(resolver.ipv4)?.let { resolver.id to it }
            }.toMap()
            val before = if (connected) null else Probe.siteStartMs()
            Measured(systemLabel = Resolvers.nameForIp(first), systemMs = systemMs, latencies = found, before = before)
        }
        systemLabel = result.systemLabel
        systemDnsMs = result.systemMs
        latencies = result.latencies
        if (result.before != null) siteBefore = result.before
        measuring = false
    }

    fun downloadUpdate() {
        val info = update ?: return
        if (updateBusy) return
        updateBusy = true
        updateProgress = 0
        scope.launch {
            val file = Updater.download(context, info) { updateProgress = it }
            updateBusy = false
            if (file != null) onInstall(file)
        }
    }

    var onInstall: (java.io.File) -> Unit = {}

    private data class Measured(
        val systemLabel: String?,
        val systemMs: Long?,
        val latencies: Map<String, Long>,
        val before: Long?
    )
}
