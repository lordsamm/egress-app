package com.he.egress.core

import java.net.URLEncoder

/**
 * tun2socks wants a proxy URL, not a JSON config.
 * socks5://user:pass@host:port  or  http://user:pass@host:port
 */
object SingBoxConfig {

    fun buildProxyUrl(profile: IdentityProfile): String {
        val proxy = profile.proxy ?: error("no proxy configured")
        val scheme = if (proxy.type == ProxyType.HTTP) "http" else "socks5"
        val auth = if (proxy.hasAuth) {
            val u = URLEncoder.encode(proxy.username, "UTF-8")
            val p = URLEncoder.encode(proxy.password, "UTF-8")
            "$u:$p@"
        } else ""
        return "$scheme://$auth${proxy.host}:${proxy.port}"
    }
}
