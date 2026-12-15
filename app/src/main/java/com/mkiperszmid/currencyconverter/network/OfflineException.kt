package com.mkiperszmid.currencyconverter.network

import java.io.IOException

/** Returned instead of attempting a request when [NetworkMonitor] reports no connection. */
class OfflineException : IOException("Device is offline")
