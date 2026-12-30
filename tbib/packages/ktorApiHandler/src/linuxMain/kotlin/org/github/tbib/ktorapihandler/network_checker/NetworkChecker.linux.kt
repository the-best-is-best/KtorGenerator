@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package org.github.tbib.ktorapihandler.network_checker

import kotlinx.cinterop.toKString
import kotlinx.cinterop.pointed
import platform.linux.freeifaddrs
import platform.linux.getifaddrs

internal actual typealias PosixIfAddrs = platform.linux.ifaddrs

internal actual fun posixAddressFamily(iface: PosixIfAddrs): Int? =
    iface.ifa_addr?.pointed?.sa_family?.toInt()

internal actual fun readLocalNetworkStatus(): NetworkStatus = readPosixNetworkStatus(
    acquire = { getifaddrs(it) },
    release = { freeifaddrs(it) },
    classify = { classifyLinuxInterface(it.ifa_name?.toKString().orEmpty()) },
    highestPossibleType = NetworkType.WIFI
)

internal fun classifyLinuxInterface(name: String): NetworkType = when {
    name.startsWith("wl") -> NetworkType.WIFI
    name.startsWith("en") || name.startsWith("eth") -> NetworkType.ETHERNET
    name.startsWith("ww") || name.startsWith("rmnet") -> NetworkType.CELLULAR
    else -> NetworkType.UNKNOWN
}
