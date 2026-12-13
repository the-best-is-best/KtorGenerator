@file:OptIn(ExperimentalJsExport::class)

package org.github.tbib.ktorapihandler.network_checker

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import kotlinx.coroutines.flow.Flow

/** Not exported: it has suspend / Flow members and the web does not use it from React. */
expect class NetworkChecker() {
    suspend fun getNetworkStatus(): NetworkStatus
    val networkStatusFlow: Flow<NetworkStatus>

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
