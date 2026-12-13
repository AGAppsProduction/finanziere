package com.agappsproduction.finanziere.googledrive

import android.accounts.Account
import android.content.Context
import android.util.Log
import com.google.api.client.extensions.android.http.AndroidHttp
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.HttpResponseException
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.agappsproduction.finanziere.R
import com.agappsproduction.finanziere.backup.BackupRetention
import com.agappsproduction.finanziere.backup.DatabaseExport
import com.agappsproduction.finanziere.backup.DatabaseImport
import com.agappsproduction.finanziere.backup.SettingsBackup
import com.agappsproduction.finanziere.db.DatabaseAdapter
import com.agappsproduction.finanziere.db.DatabaseAdapter_
import com.agappsproduction.finanziere.export.Export
import com.agappsproduction.finanziere.export.ImportExportException
import com.agappsproduction.finanziere.export.drive.*
import com.agappsproduction.finanziere.utils.MyPreferences
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import java.io.ByteArrayInputStream
import java.io.File

class GoogleDriveClient(var context: Context) {
    companion object {
        private const val TAG = "GoogleDriveClient"
        private const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }

    private var driveService: Drive? = null
    private var appFolderId: String? = null
    private var appFolderName: String? = null

    var account: Account? = null
        set(value) {
            if (field != value) {
                driveService = null
                appFolderId = null
                appFolderName = null
            }
            field = value
        }

    var db: DatabaseAdapter = DatabaseAdapter_.getInstance_(context)

    init {
        account = savedAccount()
        EventBus.getDefault().register(this)
    }

    /**
     * The account chosen in the preferences, so Drive keeps working after the app has been restarted.
     */
    private fun savedAccount(): Account? {
        val email = MyPreferences.getGoogleDriveAccount(context)
        return if (email.isNullOrEmpty()) null else Account(email, GOOGLE_ACCOUNT_TYPE)
    }

    @Synchronized
    private fun connect(): Drive {
        val selectedAccount = account ?: savedAccount()?.also { account = it }
                ?: throw ImportExportException(R.string.gdocs_connection_failed)
        val service = driveService ?: createDriveService(selectedAccount).also { driveService = it }
        val folderName = getDriveFolderName()
        if (appFolderId == null || appFolderName != folderName) {
            appFolderId = service.fetchOrCreateFolder(folderName)
            appFolderName = folderName
        }
        return service
    }

    private fun createDriveService(selectedAccount: Account): Drive {
        val credential = GoogleAccountCredential.usingOAuth2(context, listOf(DriveScopes.DRIVE_FILE))
        credential.selectedAccount = selectedAccount
        return Drive.Builder(
                AndroidHttp.newCompatibleTransport(),
                GsonFactory(),
                credential
        ).setApplicationName("Finanziere").build()
    }

    private fun getDriveFolderName(): String {
        val folder = MyPreferences.getBackupFolder(context)
        if (folder.isNullOrEmpty()) {
            throw ImportExportException(R.string.gdocs_folder_not_configured)
        }
        return folder
    }

    @Subscribe(threadMode = ThreadMode.BACKGROUND)
    fun doBackup(event: DoDriveBackup) {
        try {
            val export = DatabaseExport(context, db.db(), true)
            val fileName = export.generateFilename()
            createFile(fileName, export.generateBackupBytes())
            EventBus.getDefault().post(DriveBackupSuccess(fileName))
        } catch (e: Exception) {
            handleError(e, false)
        }
    }

    @Subscribe(threadMode = ThreadMode.BACKGROUND)
    fun listFiles(event: DoDriveListFiles) {
        try {
            val files = connect().listBackupFiles(appFolderId!!)
            EventBus.getDefault().post(DriveFileList(files))
        } catch (e: Exception) {
            handleError(e, true)
        }
    }

    @Subscribe(threadMode = ThreadMode.BACKGROUND)
    fun doRestore(event: DoDriveRestore) {
        try {
            val fileContents = connect().readFile(event.file.id)
            DatabaseImport(context, db, ByteArrayInputStream(fileContents)).importDatabase()
            EventBus.getDefault().post(DriveRestoreSuccess())
        } catch (e: Exception) {
            handleError(e, true)
        }
    }

    private fun createFile(name: String, contents: ByteArray) {
        val service = connect()
        service.uploadFile(appFolderId!!, name, Export.BACKUP_MIME_TYPE, contents)
        pruneOldBackups(service, appFolderId!!)
    }

    /**
     * Removes the oldest backups from the Drive folder when the clean-up is enabled. Only files that look
     * like the app's own backups are touched, and a failure here never fails the backup that was just uploaded.
     */
    private fun pruneOldBackups(service: Drive, folderId: String) {
        if (!MyPreferences.isBackupCleanupEnabled(context)) {
            return
        }
        try {
            val files = service.listAllFileNames(folderId)
            val byName = files.groupBy { it.name }
            for (name in BackupRetention.namesToDelete(files.map { it.name }, MyPreferences.getBackupKeepCount(context))) {
                byName[name]?.forEach { service.deleteFile(it.id) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to remove old backups from Google Drive", e)
        }
    }

    /**
     * Uploads an already exported backup file, errors are passed on to the caller.
     */
    fun uploadFile(file: File) {
        createFile(file.name, file.readBytes())
    }

    /**
     * The settings backups live in their own Drive folder (the data backup folder name plus " Settings"),
     * so they never appear in the data restore list and the data backup clean-up never sees them.
     */
    @Synchronized
    private fun settingsFolderId(): String {
        val service = connect()
        return service.fetchOrCreateFolder(getDriveFolderName() + SettingsBackup.DRIVE_FOLDER_SUFFIX)
    }

    /** One-time upload of a settings file; errors are passed on to the caller. */
    fun uploadSettings(name: String, contents: ByteArray) {
        val service = connect()
        service.uploadFile(settingsFolderId(), name, SettingsBackup.MIME_TYPE, contents)
    }

    /** The settings files in Drive, newest first. */
    fun listSettingsFiles(): List<com.google.api.services.drive.model.File> {
        val service = connect()
        return service.listAllFileNames(settingsFolderId())
                .filter { SettingsBackup.isSettingsFileName(it.name) }
                .sortedByDescending { it.name }
    }

    fun readSettingsFile(fileId: String): ByteArray = connect().readFile(fileId)

    private fun handleError(e: Exception, resumeRestore: Boolean) {
        Log.e(TAG, "Google Drive operation failed", e)
        val bus = EventBus.getDefault()
        when {
            e is UserRecoverableAuthIOException ->
                bus.post(DriveAuthRequired(e.intent, resumeRestore))
            e is GoogleJsonResponseException && (e.statusCode == 401 || e.statusCode == 403) ->
                bus.post(DriveBackupError("HTTP ${e.statusCode}: ${e.details?.message ?: e.statusMessage}"))
            e is HttpResponseException && (e.statusCode == 401 || e.statusCode == 403) ->
                bus.post(DriveBackupError("HTTP ${e.statusCode}: ${e.statusMessage}"))
            e is ImportExportException ->
                bus.post(DriveBackupError(context.getString(e.errorResId)))
            else ->
                bus.post(DriveBackupError(e.message ?: e.javaClass.simpleName))
        }
    }
}
