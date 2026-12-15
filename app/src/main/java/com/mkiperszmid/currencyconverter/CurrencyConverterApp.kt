package com.mkiperszmid.currencyconverter

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CurrencyConverterApp : Application() {
    @Inject
    lateinit var sessionSyncManager: SessionSyncManager

    override fun onCreate() {
        super.onCreate()
        sessionSyncManager.start()
    }
}
