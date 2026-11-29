package com.handydev.financier

import androidx.multidex.MultiDexApplication
import com.handydev.financier.utils.EdgeToEdge

open class FinancierApplication : MultiDexApplication() {
    override fun onCreate() {
        super.onCreate()
        EdgeToEdge.install(this)
    }
}
