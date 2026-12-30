#ifndef TBIB_NETWORK_ADAPTER_H
#define TBIB_NETWORK_ADAPTER_H

#include <winsock2.h>
#include <iphlpapi.h>
#include <ipifcons.h>
#include <stdlib.h>

#define TBIB_ADAPTER_WIFI 1
#define TBIB_ADAPTER_ETHERNET 2
#define TBIB_ADAPTER_CELLULAR 4
#define TBIB_ADAPTER_UNKNOWN 8

/* Inspect local IP adapters only. No DNS, sockets or external probes. */
static inline unsigned int tbibActiveAdapterTypes(void) {
    ULONG size = 15000;
    for (unsigned int attempt = 0; attempt < 3 && size <= 16 * 1024 * 1024; ++attempt) {
        IP_ADAPTER_ADDRESSES *adapters = (IP_ADAPTER_ADDRESSES *) malloc(size);
        if (adapters == NULL) return 0;
        ULONG result = GetAdaptersAddresses(AF_UNSPEC,
            GAA_FLAG_SKIP_ANYCAST | GAA_FLAG_SKIP_MULTICAST | GAA_FLAG_SKIP_DNS_SERVER,
            NULL, adapters, &size);
        if (result == ERROR_BUFFER_OVERFLOW) {
            free(adapters);
            continue;
        }
        unsigned int types = 0;
        if (result == NO_ERROR) {
            for (IP_ADAPTER_ADDRESSES *adapter = adapters; adapter != NULL; adapter = adapter->Next) {
                if (adapter->OperStatus != IfOperStatusUp ||
                    adapter->IfType == IF_TYPE_SOFTWARE_LOOPBACK ||
                    adapter->FirstUnicastAddress == NULL) continue;
                switch (adapter->IfType) {
                    case IF_TYPE_IEEE80211: types |= TBIB_ADAPTER_WIFI; break;
                    case IF_TYPE_ETHERNET_CSMACD: types |= TBIB_ADAPTER_ETHERNET; break;
                    case 243: /* IANA WWANPP */
                    case 244: /* IANA WWANPP2 */
                        types |= TBIB_ADAPTER_CELLULAR; break;
                    default: types |= TBIB_ADAPTER_UNKNOWN; break;
                }
            }
        }
        free(adapters);
        return types;
    }
    return 0;
}
#endif