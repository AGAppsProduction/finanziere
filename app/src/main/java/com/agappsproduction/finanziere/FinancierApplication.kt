package com.agappsproduction.finanziere

import com.agappsproduction.finanziere.utils.NotificationSupport
import androidx.multidex.MultiDexApplication
import com.agappsproduction.finanziere.utils.EdgeToEdge

open class FinancierApplication : MultiDexApplication() {
    override fun onCreate() {
        super.onCreate()
        EdgeToEdge.install(this)
        NotificationSupport.ensureChannel(this)
    }
}
