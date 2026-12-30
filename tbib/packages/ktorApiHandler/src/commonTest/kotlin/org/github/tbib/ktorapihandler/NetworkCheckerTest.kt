package org.github.tbib.ktorapihandler

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.github.tbib.ktorapihandler.network_checker.*
import kotlin.test.Test
import kotlin.test.assertEquals

class NetworkCheckerTest {
    @Test
    fun localInterfacePrioritiesAreDeterministic() {
        assertEquals(NetworkStatus(false, NetworkType.NONE), statusFromActiveTypes(emptySet()))
        assertEquals(NetworkStatus(true, NetworkType.UNKNOWN), statusFromActiveTypes(setOf(NetworkType.UNKNOWN)))
        assertEquals(NetworkStatus(true, NetworkType.CELLULAR), statusFromActiveTypes(setOf(NetworkType.CELLULAR)))
        assertEquals(NetworkStatus(true, NetworkType.ETHERNET), statusFromActiveTypes(setOf(NetworkType.CELLULAR, NetworkType.ETHERNET)))
        assertEquals(NetworkStatus(true, NetworkType.WIFI), statusFromActiveTypes(setOf(NetworkType.WIFI, NetworkType.ETHERNET)))
    }

    @Test
    fun localProbeAndFlowReturnConsistentStatus() = runTest {
        val checker = NetworkChecker()
        val snapshot = checker.getNetworkStatus()
        assertEquals(snapshot.networkType != NetworkType.NONE, snapshot.isConnected)
        val first = checker.networkStatusFlow.first()
        assertEquals(first.networkType != NetworkType.NONE, first.isConnected)
    }
}