package org.github.tbib.ktorapihandler.network_checker

import java.net.NetworkInterface
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

actual class NetworkChecker {
    actual val networkStatusFlow: Flow<NetworkStatus> = flow {
        while (true) {
            emit(jvmGetNetworkStatus())
            delay(5000)
        }
    }.distinctUntilChanged()

    actual suspend fun getNetworkStatus(): NetworkStatus = jvmGetNetworkStatus()

    private fun jvmGetNetworkStatus(): NetworkStatus {
        val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            .filter { it.isUp && !it.isLoopback }

        val networkType = when {
            interfaces.hasInterface("en0", "Wi-Fi", "wlan") -> NetworkType.WIFI
            interfaces.hasInterface(
                "en",
                "Ethernet",
                "Local Area Connection"
            ) -> NetworkType.ETHERNET

            interfaces.hasInterface("rmnet", "pdp") -> NetworkType.CELLULAR
            else -> NetworkType.NONE
        }

        return NetworkStatus(networkType != NetworkType.NONE, networkType)
    }

    private fun List<NetworkInterface>.hasInterface(vararg keywords: String): Boolean {
        return any { iface ->
            keywords.any { keyword ->
                iface.name.contains(keyword, ignoreCase = true) || iface.displayName.contains(
                    keyword,
                    ignoreCase = true
                )
            }
        }
    }
}
