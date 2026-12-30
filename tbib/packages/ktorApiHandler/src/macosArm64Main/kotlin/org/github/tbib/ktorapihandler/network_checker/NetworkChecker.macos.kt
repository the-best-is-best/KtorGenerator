@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package org.github.tbib.ktorapihandler.network_checker

import kotlinx.cinterop.pointed
import platform.darwin.freeifaddrs
import platform.darwin.getifaddrs

internal actual typealias PosixIfAddrs = platform.darwin.ifaddrs

internal actual fun posixAddressFamily(iface: PosixIfAddrs): Int? =
    iface.ifa_addr?.pointed?.sa_family?.toInt()

internal actual fun readLocalNetworkStatus(): NetworkStatus = readPosixNetworkStatus(
    acquire = { getifaddrs(it) },
    release = { freeifaddrs(it) },
    // An enN interface can be wired or Wi-Fi; do not guess.
    classify = { NetworkType.UNKNOWN },
    highestPossibleType = NetworkType.UNKNOWN
)
