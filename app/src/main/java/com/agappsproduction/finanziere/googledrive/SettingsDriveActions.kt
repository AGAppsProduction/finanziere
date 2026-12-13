package com.agappsproduction.finanziere.googledrive

import android.app.Activity
import android.app.ProgressDialog
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.agappsproduction.finanziere.MainActivity
import com.agappsproduction.finanziere.R
import com.agappsproduction.finanziere.app.FinancierApp
import com.agappsproduction.finanziere.backup.SettingsBackup
import com.agappsproduction.finanziere.service.DailyAutoBackupScheduler
import com.google.api.services.drive.model.File
import kotlin.concurrent.thread

/**
 * One-time settings backup to and restore from Google Drive, started from the menu. It runs on its own and
 * never uses the data backup events, so it cannot be mistaken for a data backup.
 */
object SettingsDriveActions {

    private fun hasAccount(activity: Activity): Boolean {
        if (FinancierApp.driveClient.account != null) return true
        // the same sign-in as the data backup; the user starts the action again afterwards
        (activity as? MainActivity)?.googleDriveLogin()
        return false
    }

    private fun fail(activity: Activity, progress: ProgressDialog?, e: Exception) {
        activity.runOnUiThread {
            progress?.dismiss()
            AlertDialog.Builder(activity)
                .setTitle(R.string.fail)
                .setMessage(e.localizedMessage ?: e.javaClass.simpleName)
                .setPositiveButton(R.string.ok, null)
                .show()
        }
    }

    @JvmStatic
    fun backup(activity: Activity) {
        if (!hasAccount(activity)) return
        val progress = ProgressDialog.show(activity, null, activity.getString(R.string.backup_settings_inprogress), true)
        thread {
            try {
                val name = SettingsBackup.newFileName()
                FinancierApp.driveClient.uploadSettings(name, SettingsBackup.toBytes(activity))
                activity.runOnUiThread {
                    progress.dismiss()
                    Toast.makeText(activity, activity.getString(R.string.google_drive_backup_success, name), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                fail(activity, progress, e)
            }
        }
    }

    @JvmStatic
    fun restore(activity: Activity) {
        if (!hasAccount(activity)) return
        val progress = ProgressDialog.show(activity, null, activity.getString(R.string.google_drive_loading_files), true)
        thread {
            try {
                val files = FinancierApp.driveClient.listSettingsFiles()
                activity.runOnUiThread {
                    progress.dismiss()
                    chooseAndRestore(activity, files)
                }
            } catch (e: Exception) {
                fail(activity, progress, e)
            }
        }
    }

    private fun chooseAndRestore(activity: Activity, files: List<File>) {
        if (files.isEmpty()) {
            Toast.makeText(activity, R.string.restore_settings_none_on_drive, Toast.LENGTH_LONG).show()
            return
        }
        var selected: File? = null
        AlertDialog.Builder(activity)
            .setTitle(R.string.restore_settings_online_google_drive)
            .setSingleChoiceItems(files.map { it.name }.toTypedArray(), -1) { _, which -> selected = files[which] }
            .setPositiveButton(R.string.restore) { _, _ -> selected?.let { run(activity, it) } }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun run(activity: Activity, file: File) {
        val progress = ProgressDialog.show(activity, null, activity.getString(R.string.restore_settings_inprogress), true)
        thread {
            try {
                val bytes = FinancierApp.driveClient.readSettingsFile(file.id)
                SettingsBackup.restore(activity, bytes)
                DailyAutoBackupScheduler.scheduleNextAutoBackup(activity)
                activity.runOnUiThread {
                    progress.dismiss()
                    Toast.makeText(activity, R.string.restore_settings_success, Toast.LENGTH_LONG).show()
                    activity.recreate()
                }
            } catch (e: Exception) {
                fail(activity, progress, e)
            }
        }
    }
}
