@file:OptIn(ExperimentalJsExport::class)

package org.github.tbib.ktorapihandler.network_checker

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

/**
 * Observes local active network interfaces, not Internet/server reachability.
 * Native platforms report UNKNOWN when an active interface cannot be classified.
 */
class NetworkChecker {
    suspend fun getNetworkStatus(): NetworkStatus = readLocalNetworkStatus()

    val networkStatusFlow: Flow<NetworkStatus> = flow {
        while (true) {
            emit(getNetworkStatus())
            delay(5000)
        }
    }.distinctUntilChanged()
}

internal expect fun readLocalNetworkStatus(): NetworkStatus

internal fun statusFromActiveTypes(types: Set<NetworkType>): NetworkStatus {
    val type = listOf(NetworkType.WIFI, NetworkType.ETHERNET, NetworkType.CELLULAR, NetworkType.UNKNOWN)
        .firstOrNull { it in types } ?: NetworkType.NONE
    return NetworkStatus(type != NetworkType.NONE, type)
}

@JsExport
data class NetworkStatus(
    val isConnected: Boolean,
    val networkType: NetworkType
)

@JsExport
enum class NetworkType {
    WIFI, CELLULAR, ETHERNET, UNKNOWN, NONE
}