package com.he.egress.core

import com.google.gson.JsonArray
import com.google.gson.JsonObject

object SingBoxConfig {

    fun build(profile: IdentityProfile, tunFd: Int): String {
        val proxy = profile.proxy ?: error("no proxy configured")

        val root = JsonObject()

        // log
        val log = JsonObject()
        log.addProperty("level", "warn")
        log.addProperty("timestamp", true)
        root.add("log", log)

        // DNS through proxy
        val dns = JsonObject()
        val servers = JsonArray()
        val dnsServer = JsonObject()
        dnsServer.addProperty("tag", "proxy-dns")
        dnsServer.addProperty("address", "https://1.1.1.1/dns-query")
        dnsServer.addProperty("detour", "proxy")
        servers.add(dnsServer)
        dns.add("servers", servers)
        dns.addProperty("final", "proxy-dns")
        root.add("dns", dns)

        // inbounds — TUN with fd from VpnService
        val inbounds = JsonArray()
        val tun = JsonObject()
        tun.addProperty("type", "tun")
        tun.addProperty("tag", "tun-in")
        tun.addProperty("interface_name", "egress-tun")
        tun.addProperty("inet4_address", "10.0.0.2/32")
        tun.addProperty("mtu", 1500)
        tun.addProperty("auto_route", false)
        tun.addProperty("strict_route", false)
        tun.addProperty("stack", "gvisor")
        tun.addProperty("file_descriptor", tunFd)
        inbounds.add(tun)
        root.add("inbounds", inbounds)

        // outbounds — SOCKS5 to user's residential proxy
        val outbounds = JsonArray()
        val socks = JsonObject()
        socks.addProperty("type", "socks")
        socks.addProperty("tag", "proxy")
        socks.addProperty("server", proxy.host)
        socks.addProperty("server_port", proxy.port)
        if (proxy.hasAuth) {
            socks.addProperty("username", proxy.username)
            socks.addProperty("password", proxy.password)
        }
        outbounds.add(socks)

        val direct = JsonObject()
        direct.addProperty("type", "direct")
        direct.addProperty("tag", "direct")
        outbounds.add(direct)
        root.add("outbounds", outbounds)

        // route — everything through proxy
        val route = JsonObject()
        route.addProperty("final", "proxy")
        route.addProperty("auto_detect_interface", true)
        root.add("route", route)

        return root.toString()
    }
}
