package com.agappsproduction.finanziere.utils

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.agappsproduction.finanziere.R

/**
 * Android 15 (targetSdk 35) draws every app edge to edge. The screens of this app were designed
 * for a window below the status bar and above the navigation bar, so keep the content inside the
 * system bars (and the keyboard) instead of letting it slide underneath them.
 */
object EdgeToEdge : Application.ActivityLifecycleCallbacks {

    fun install(application: Application) {
        if (Build.VERSION.SDK_INT >= 35) {
            application.registerActivityLifecycleCallbacks(this)
        }
    }

    private fun applyInsets(activity: Activity) {
        val content = activity.findViewById<View>(android.R.id.content) ?: return
        if (content.getTag(R.id.edge_to_edge_applied) != null) return
        content.setTag(R.id.edge_to_edge_applied, true)
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(content)
    }

    override fun onActivityStarted(activity: Activity) = applyInsets(activity)
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
