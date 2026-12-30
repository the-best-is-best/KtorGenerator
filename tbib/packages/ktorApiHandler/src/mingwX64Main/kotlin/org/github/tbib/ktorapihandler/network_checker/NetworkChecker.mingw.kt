package org.github.tbib.ktorapihandler.network_checker

import kotlinx.cinterop.ExperimentalForeignApi
import org.github.tbib.ktorapihandler.internal.winadapter.*

@OptIn(ExperimentalForeignApi::class)
internal actual fun readLocalNetworkStatus(): NetworkStatus {
    val mask = tbibActiveAdapterTypes().toInt()
    return statusFromActiveTypes(buildSet {
        if (mask and TBIB_ADAPTER_WIFI != 0) add(NetworkType.WIFI)
        if (mask and TBIB_ADAPTER_ETHERNET != 0) add(NetworkType.ETHERNET)
        if (mask and TBIB_ADAPTER_CELLULAR != 0) add(NetworkType.CELLULAR)
        if (mask and TBIB_ADAPTER_UNKNOWN != 0) add(NetworkType.UNKNOWN)
    })
}