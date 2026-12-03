package com.agappsproduction.finanziere.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.agappsproduction.finanziere.R

/**
 * Notification channel for scheduled-transaction reminders and the Android 13+ notification permission.
 */
object NotificationSupport {
    const val CHANNEL_ID = "transactions"
    const val RESTORED_CHANNEL_ID = "restored"

    @JvmStatic
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            createChannel(manager, CHANNEL_ID, context.getString(R.string.notification_channel_transactions))
            createChannel(manager, RESTORED_CHANNEL_ID, context.getString(R.string.notification_channel_restored))
        }
    }

    private fun createChannel(manager: NotificationManager, id: String, name: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(id) == null) {
            manager.createNotificationChannel(NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    /** True on Android 13+ while the user has not yet granted the notification permission. */
    @JvmStatic
    fun needsPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    }
}
