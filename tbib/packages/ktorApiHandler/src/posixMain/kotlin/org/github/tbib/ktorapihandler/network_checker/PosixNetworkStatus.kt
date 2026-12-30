@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package org.github.tbib.ktorapihandler.network_checker

import kotlinx.cinterop.*
import platform.posix.*

// Same C struct contract, independently bound to each OS by actual typealias.
internal expect class PosixIfAddrs : CStructVar {
    var ifa_next: CPointer<PosixIfAddrs>?
    var ifa_flags: UInt
    var ifa_addr: CPointer<sockaddr>?
    var ifa_name: CPointer<ByteVar>?
}

internal expect fun posixAddressFamily(iface: PosixIfAddrs): Int?

internal inline fun readPosixNetworkStatus(
    acquire: (CPointer<CPointerVar<PosixIfAddrs>>) -> Int,
    release: (CPointer<PosixIfAddrs>) -> Unit,
    classify: (PosixIfAddrs) -> NetworkType,
    highestPossibleType: NetworkType
): NetworkStatus = memScoped {
    val first = alloc<CPointerVar<PosixIfAddrs>>()
    first.value = null
    if (acquire(first.ptr) != 0) return@memScoped statusFromActiveTypes(emptySet())
    val types = mutableSetOf<NetworkType>()
    try {
        var current = first.value
        while (current != null) {
            val iface = current.pointed
            if (isUsablePosixInterface(iface.ifa_flags.toInt(), posixAddressFamily(iface),
                    IFF_UP, IFF_RUNNING, IFF_LOOPBACK, AF_INET, AF_INET6)) {
                val type = classify(iface)
                types += type
                if (type == highestPossibleType) break
            }
            current = iface.ifa_next
        }
        statusFromActiveTypes(types)
    } finally {
        first.value?.let { release(it) }
    }
}

internal fun isUsablePosixInterface(
    flags: Int, family: Int?, up: Int, running: Int, loopback: Int, ipv4: Int, ipv6: Int
): Boolean = flags and up != 0 && flags and running != 0 &&
    flags and loopback == 0 && (family == ipv4 || family == ipv6)
