package com.gigawerts.stoplocal.net

import android.content.Context
import android.net.wifi.WifiManager
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.Collections

/** Helpers for finding LAN addresses and sending UDP broadcasts without any internet service. */
object LanUtils {
    private val ignoredPrefixes = listOf("rmnet", "ccmni", "pdp", "tun", "ppp", "ipsec", "dummy")

    private fun isIgnored(name: String): Boolean =
        ignoredPrefixes.any { name.startsWith(it, ignoreCase = true) }

    private fun isLanInterface(name: String): Boolean {
        val lower = name.lowercase()
        return lower.startsWith("wlan") || lower.startsWith("ap") || lower.startsWith("swlan") ||
            lower.startsWith("softap") || lower.startsWith("rndis") || lower.startsWith("usb") ||
            lower.startsWith("ncm") || lower.startsWith("eth")
    }

    /** IPv4 addresses that other phones on the same Wi-Fi/hotspot can reach, Wi-Fi first. */
    fun localIpv4Addresses(): List<String> {
        val scored = mutableListOf<Pair<Int, String>>()
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return emptyList()
        for (networkInterface in Collections.list(interfaces)) {
            val name = networkInterface.name.lowercase()
            val up = runCatching { networkInterface.isUp }.getOrDefault(false)
            if (!up || isIgnored(name) || runCatching { networkInterface.isLoopback }.getOrDefault(true)) continue
            val priority = when {
                name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") ||
                    name.startsWith("softap") -> 0
                name.startsWith("rndis") || name.startsWith("usb") || name.startsWith("ncm") -> 1
                name.startsWith("eth") -> 2
                else -> 3
            }
            val addresses = runCatching { networkInterface.interfaceAddresses }.getOrNull() ?: continue
            for (interfaceAddress in addresses) {
                val address = interfaceAddress.address
                if (address is Inet4Address && !address.isLoopbackAddress && !address.isLinkLocalAddress &&
                    address.isSiteLocalAddress
                ) {
                    address.hostAddress?.let { scored.add(priority to it) }
                }
            }
        }
        return scored.sortedBy { it.first }.map { it.second }.distinct()
    }

    /** Limited broadcast plus each LAN interface's directed broadcast address. */
    fun broadcastAddresses(): List<InetAddress> {
        val result = LinkedHashMap<String, InetAddress>()
        runCatching { InetAddress.getByName("255.255.255.255") }.getOrNull()?.let {
            result[it.hostAddress ?: "limited"] = it
        }
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return result.values.toList()
        for (networkInterface in Collections.list(interfaces)) {
            val name = networkInterface.name.lowercase()
            if (isIgnored(name) || !runCatching { networkInterface.isUp }.getOrDefault(false)) continue
            if (!isLanInterface(name)) continue
            val addresses = runCatching { networkInterface.interfaceAddresses }.getOrNull() ?: continue
            for (interfaceAddress in addresses) {
                val broadcast = interfaceAddress.broadcast
                if (interfaceAddress.address is Inet4Address && broadcast != null) {
                    result[broadcast.hostAddress ?: broadcast.toString()] = broadcast
                }
            }
        }
        return result.values.toList()
    }

    /** Accepts "192.168.0.10", "192.168.0.10:8989" or a hostname with an optional port. */
    fun parseHostPort(input: String, defaultPort: Int): Pair<String, Int>? {
        val cleaned = input.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .trimEnd('/')
        if (cleaned.isEmpty() || cleaned.any { it.isWhitespace() }) return null
        val parts = cleaned.split(":")
        if (parts.size > 2) return null
        val host = parts[0].trim()
        if (host.isEmpty()) return null
        val port = if (parts.size == 2) {
            parts[1].trim().toIntOrNull() ?: return null
        } else {
            defaultPort
        }
        if (port !in 1..65535) return null
        return host to port
    }

    /** Some Android devices filter LAN broadcast packets unless a multicast lock is held. */
    fun acquireMulticastLock(context: Context, tag: String): WifiManager.MulticastLock? =
        runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            wifi.createMulticastLock(tag).apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()

    fun releaseMulticastLock(lock: WifiManager.MulticastLock?) {
        runCatching {
            if (lock?.isHeld == true) lock.release()
        }
    }
}
