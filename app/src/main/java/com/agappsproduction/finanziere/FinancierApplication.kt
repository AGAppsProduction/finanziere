package com.agappsproduction.finanziere

import com.agappsproduction.finanziere.service.DailyAutoBackupScheduler
import com.agappsproduction.finanziere.utils.NotificationSupport
import androidx.multidex.MultiDexApplication
import com.agappsproduction.finanziere.utils.EdgeToEdge

open class FinancierApplication : MultiDexApplication() {
    override fun onCreate() {
        super.onCreate()
        EdgeToEdge.install(this)
        NotificationSupport.ensureChannel(this)
        // alarms are lost on force stop and may be missed after an update: arm the daily backup at every process start
        DailyAutoBackupScheduler.scheduleNextAutoBackup(this)
    }
}
