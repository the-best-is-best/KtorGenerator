package org.github.tbib.ktorapihandler.network_checker

import kotlinx.cinterop.*
import platform.posix.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class PosixNetworkStatusTest {
    @Test
    fun activeAddressesExcludeDownLoopbackAndNonIpInterfaces() {
        val up = 1
        val running = 2
        val loopback = 4
        val ipv4 = 2
        for (ipv6 in listOf(10, 30)) { // Linux and Darwin family values differ.
            fun usable(flags: Int, family: Int?) =
                isUsablePosixInterface(flags, family, up, running, loopback, ipv4, ipv6)
            assertTrue(usable(up or running, ipv4))
            assertTrue(usable(up or running, ipv6))
            assertFalse(usable(up, ipv4))
            assertFalse(usable(running, ipv4))
            assertFalse(usable(up or running or loopback, ipv4))
            assertFalse(usable(up or running, null))
            assertFalse(usable(up or running, 99))
        }
    }

    @Test
    fun sharedTraversalRetainsHeadAndReleasesOnceOnEarlyExit() = memScoped {
        val head = alloc<PosixIfAddrs>()
        val terminal = alloc<PosixIfAddrs>()
        val unused = alloc<PosixIfAddrs>()
        val addr = alloc<sockaddr>()
        addr.sa_family = AF_INET.convert()
        head.ifa_next = terminal.ptr
        terminal.ifa_next = unused.ptr
        unused.ifa_next = null
        head.ifa_flags = (IFF_UP or IFF_RUNNING).toUInt()
        terminal.ifa_flags = head.ifa_flags
        unused.ifa_flags = head.ifa_flags
        head.ifa_addr = addr.ptr
        terminal.ifa_addr = addr.ptr
        unused.ifa_addr = addr.ptr
        var releases = 0
        var traversals = 0
        val result = readPosixNetworkStatus(
            acquire = { it.pointed.value = head.ptr; 0 },
            release = { assertEquals(head.ptr, it); releases++ },
            classify = { if (++traversals == 1) NetworkType.UNKNOWN else NetworkType.WIFI },
            highestPossibleType = NetworkType.WIFI
        )
        assertEquals(NetworkStatus(true, NetworkType.WIFI), result)
        assertEquals(2, traversals)
        assertEquals(1, releases)
    }

    @Test
    fun failedInventoryDoesNotTraverseOrReleaseAnUnavailableList() {
        val result = readPosixNetworkStatus(
            acquire = { -1 },
            release = { error("No list was acquired") },
            classify = { error("No list was acquired") },
            highestPossibleType = NetworkType.UNKNOWN
        )
        assertEquals(NetworkStatus(false, NetworkType.NONE), result)
    }
}
