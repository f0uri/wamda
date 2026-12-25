package com.wamda.app.data

data class Resolver(val id: String, val name: String, val ipv4: String, val ipv6: String)

object Resolvers {

    val all = listOf(
        Resolver("adguard", "AdGuard", "94.140.14.14", "2a10:50c0::ad1:ff"),
        Resolver("cloudflare", "Cloudflare", "1.1.1.1", "2606:4700:4700::1111"),
        Resolver("google", "Google", "8.8.8.8", "2001:4860:4860::8888"),
        Resolver("quad9", "Quad9", "9.9.9.9", "2620:fe::fe")
    )

    fun byId(id: String?): Resolver = all.firstOrNull { it.id == id } ?: all[1]

    /** Names the resolvers the app knows; anything else is a resolver the phone reports and we cannot name. */
    fun nameForIp(ip: String?): String? = when (ip) {
        "1.1.1.1", "1.0.0.1" -> "Cloudflare"
        "94.140.14.14", "94.140.15.15" -> "AdGuard"
        "8.8.8.8", "8.8.4.4" -> "Google"
        "9.9.9.9", "149.112.112.112" -> "Quad9"
        else -> null
    }
}
