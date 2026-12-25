package com.wamda.app.dns

import kotlinx.coroutines.flow.MutableStateFlow

object VpnState {
    val connected = MutableStateFlow(false)
    val activeResolver = MutableStateFlow<String?>(null)
}
