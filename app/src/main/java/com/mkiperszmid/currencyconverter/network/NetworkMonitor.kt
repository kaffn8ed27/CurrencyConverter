package com.mkiperszmid.currencyconverter.network

import kotlinx.coroutines.flow.StateFlow

/** Whether the device currently has a validated internet connection. */
interface NetworkMonitor {
    val isOnline: StateFlow<Boolean>
}
