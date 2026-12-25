package com.wamda.app.data

import android.content.Context

/** Small settings store: the picked resolver, the last connection state and the three toggles. */
class Prefs(context: Context) {

    private val sp = context.applicationContext.getSharedPreferences("wamda", Context.MODE_PRIVATE)

    var resolverId: String
        get() = sp.getString("resolver", "cloudflare") ?: "cloudflare"
        set(value) = sp.edit().putString("resolver", value).apply()

    var connected: Boolean
        get() = sp.getBoolean("connected", false)
        set(value) = sp.edit().putBoolean("connected", value).apply()

    var theme: String
        get() = sp.getString("theme", "system") ?: "system"
        set(value) = sp.edit().putString("theme", value).apply()

    var sound: Boolean
        get() = sp.getBoolean("sound", true)
        set(value) = sp.edit().putBoolean("sound", value).apply()

    var haptics: Boolean
        get() = sp.getBoolean("haptics", true)
        set(value) = sp.edit().putBoolean("haptics", value).apply()

    /** Reconnect by itself after a reboot. Off unless he turns it on. */
    var bootReconnect: Boolean
        get() = sp.getBoolean("boot", false)
        set(value) = sp.edit().putBoolean("boot", value).apply()
}
