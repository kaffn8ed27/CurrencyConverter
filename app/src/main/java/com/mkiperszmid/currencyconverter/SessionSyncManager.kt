package com.mkiperszmid.currencyconverter

import android.util.Log
import com.mkiperszmid.currencyconverter.di.ApplicationScope
import com.mkiperszmid.currencyconverter.network.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Refreshes all cached data once per app session: at launch if online, otherwise the first time
 * the device comes online. If a refresh fails completely, it's retried on the next reconnect.
 */
@Singleton
class SessionSyncManager @Inject constructor(
    private val repo: MainRepository,
    private val networkMonitor: NetworkMonitor,
    @ApplicationScope private val scope: CoroutineScope
) {
    private val started = AtomicBoolean(false)

    fun start() {
        if (!started.compareAndSet(false, true)) return
        Log.d(TAG, "Starting; online=${networkMonitor.isOnline.value}")
        scope.launch {
            // first() suspends until the predicate passes. It's evaluated once per connectivity
            // change, one at a time, so a reconnect mid-refresh can't start a second refresh.
            networkMonitor.isOnline.first { isOnline ->
                Log.d(TAG, "Connectivity: online=$isOnline")
                isOnline && repo.refreshAll()
                    .onFailure { Log.w(TAG, "Sync failed; will retry on reconnect", it) }
                    .isSuccess
            }
            Log.d(TAG, "Session sync complete")
        }
    }

    private companion object {
        const val TAG = "SessionSyncManager"
    }
}
