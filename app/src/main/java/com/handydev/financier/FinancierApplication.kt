package com.handydev.financier

import com.handydev.financier.utils.NotificationSupport
import androidx.multidex.MultiDexApplication
import com.handydev.financier.utils.EdgeToEdge

open class FinancierApplication : MultiDexApplication() {
    override fun onCreate() {
        super.onCreate()
        EdgeToEdge.install(this)
        NotificationSupport.ensureChannel(this)
    }
}
