package org.github.tbib.ktorapihandler.network_checker

import kotlin.test.Test
import kotlin.test.assertEquals

class LinuxNetworkStatusTest {
    @Test
    fun classificationPreservesKnownNamesAndUnknownFallback() {
        assertEquals(NetworkType.WIFI, classifyLinuxInterface("wlp2s0"))
        assertEquals(NetworkType.WIFI, classifyLinuxInterface("wlan0"))
        assertEquals(NetworkType.ETHERNET, classifyLinuxInterface("enp0s3"))
        assertEquals(NetworkType.ETHERNET, classifyLinuxInterface("eth0"))
        assertEquals(NetworkType.CELLULAR, classifyLinuxInterface("wwan0"))
        assertEquals(NetworkType.CELLULAR, classifyLinuxInterface("rmnet0"))
        assertEquals(NetworkType.UNKNOWN, classifyLinuxInterface("tun0"))
        assertEquals(NetworkType.UNKNOWN, classifyLinuxInterface(""))
    }
}