package org.github.tbib.ktorapihandler.network_checker

import java.net.NetworkInterface

internal actual fun readLocalNetworkStatus(): NetworkStatus {
    val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        .filter { it.isUp && !it.isLoopback }
    val networkType = when {
        interfaces.hasInterface("en0", "Wi-Fi", "wlan") -> NetworkType.WIFI
        interfaces.hasInterface("en", "Ethernet", "Local Area Connection") -> NetworkType.ETHERNET
        interfaces.hasInterface("rmnet", "pdp") -> NetworkType.CELLULAR
        else -> NetworkType.NONE
    }
    return NetworkStatus(networkType != NetworkType.NONE, networkType)
}

private fun List<NetworkInterface>.hasInterface(vararg keywords: String): Boolean =
    any { iface ->
        keywords.any { keyword ->
            iface.name.contains(keyword, ignoreCase = true) || iface.displayName.contains(
                keyword,
                ignoreCase = true
            )
        }
    }