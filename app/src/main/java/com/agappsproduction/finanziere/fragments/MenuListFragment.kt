package com.agappsproduction.finanziere.fragments

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import android.app.ProgressDialog
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ListView
import android.widget.Toast
import androidx.fragment.app.ListFragment
import com.google.api.services.drive.model.File
import com.agappsproduction.finanziere.R
import com.agappsproduction.finanziere.activity.MenuListItem
import com.agappsproduction.finanziere.adapter.SummaryEntityListAdapter
import com.agappsproduction.finanziere.app.FinancierApp
import com.agappsproduction.finanziere.export.csv.CsvExportOptions
import com.agappsproduction.finanziere.export.csv.CsvImportOptions
import com.agappsproduction.finanziere.export.drive.*
import com.agappsproduction.finanziere.export.qif.QifExportOptions
import com.agappsproduction.finanziere.export.qif.QifImportOptions
import com.agappsproduction.finanziere.service.DailyAutoBackupScheduler
import com.agappsproduction.finanziere.utils.PinProtection
import com.agappsproduction.finanziere.MainActivity
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

class MenuListFragment: ListFragment() {
    companion object {
        private const val RESOLVE_CONNECTION_REQUEST_CODE = 1
    }

    var bus: EventBus? = null

    private fun init() {
        if(activity == null) {
            return
        }
        bus = EventBus.getDefault()
        listAdapter = SummaryEntityListAdapter(requireActivity(), MenuListItem.values())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        init()
    }

    override fun onListItemClick(l: ListView, v: View, position: Int, id: Long) {
        super.onListItemClick(l, v, position, id)
        if(activity == null) {
            return
        }
        MenuListItem.values()[position].call(requireActivity())
    }

    fun redirectedActivityResult(requestCode: Int, resultCode: Int, data:Intent?) {
        when(requestCode) {
            2 -> onCsvExportResult(resultCode, data)
            3 -> onQifExportResult(resultCode, data)
            4 -> onCsvImportResult(resultCode, data)
            5 -> onQifImportResult(resultCode, data)
            6 -> onChangePreferences()
            1 -> onConnectionRequest(resultCode)
        }
    }

    //@OnActivityResult(MenuListItem.ACTIVITY_CSV_EXPORT)
    private fun onCsvExportResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && activity != null) {
            val options = CsvExportOptions.fromIntent(data)
            MenuListItem.doCsvExport(requireActivity(), options)
        }
    }

   // @OnActivityResult(MenuListItem.ACTIVITY_QIF_EXPORT)
   private fun onQifExportResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && activity != null) {
            val options = QifExportOptions.fromIntent(data)
            MenuListItem.doQifExport(requireActivity(), options)
        }
    }

    //@OnActivityResult(MenuListItem.ACTIVITY_CSV_IMPORT)
    private fun onCsvImportResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && activity != null) {
            val options = CsvImportOptions.fromIntent(data)
            MenuListItem.doCsvImport(requireActivity(), options)
        }
    }

    //@OnActivityResult(MenuListItem.ACTIVITY_QIF_IMPORT)
    private fun onQifImportResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && activity != null) {
            val options = QifImportOptions.fromIntent(data)
            MenuListItem.doQifImport(requireActivity(), options)
        }
    }

    //@OnActivityResult(MenuListItem.ACTIVITY_CHANGE_PREFERENCES)
    private fun onChangePreferences() {
        if(activity != null) {
            DailyAutoBackupScheduler.scheduleNextAutoBackup(requireActivity())
        }
    }

    override fun onPause() {
        super.onPause()
        if(activity != null) {
            PinProtection.lock(requireActivity())
        }
        bus!!.unregister(this)
    }

    override fun onResume() {
        super.onResume()
        if(activity != null) {
            PinProtection.unlock(requireActivity())
        }
        bus!!.register(this)
    }

    var progressDialog: ProgressDialog? = null

    private fun dismissProgressDialog() {
        if (progressDialog != null) {
            progressDialog!!.dismiss()
            progressDialog = null
        }
    }

    // google drive

    // google drive
    @Subscribe(threadMode = ThreadMode.MAIN)
    fun doGoogleDriveBackup(e: StartDriveBackup?) {
        if(activity == null) {
            return
        }
        if(FinancierApp.driveClient.account == null) {
            resumeGoogleDriveBackupAction = true
            resumeGoogleDriveRestoreAction = false
            (activity as? MainActivity)?.googleDriveLogin()
            return
        }

        progressDialog = ProgressDialog.show(requireActivity(), null, getString(R.string.backup_database_gdocs_inprogress), true)
        bus!!.post(DoDriveBackup())
    }

    private var resumeGoogleDriveBackupAction = false
    private var resumeGoogleDriveRestoreAction = false

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun resumeDriveAction(e: ResumeDriveAction?) {
        if(activity == null) {
            return
        }
        if(FinancierApp.driveClient.account == null) {
            resumeGoogleDriveBackupAction = false
            resumeGoogleDriveRestoreAction = false
            return
        }
        if(resumeGoogleDriveBackupAction) {
            bus!!.post(StartDriveBackup())
        } else if(resumeGoogleDriveRestoreAction) {
            bus!!.post(StartDriveRestore())
        }
        resumeGoogleDriveBackupAction = false
        resumeGoogleDriveRestoreAction = false
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun doGoogleDriveRestore(e: StartDriveRestore?) {
        if(activity == null) {
            return
        }
        if(FinancierApp.driveClient.account == null) {
            resumeGoogleDriveBackupAction = false
            resumeGoogleDriveRestoreAction = true
            (activity as? MainActivity)?.googleDriveLogin()
            return
        }
        progressDialog = ProgressDialog.show(requireActivity(), null, getString(R.string.google_drive_loading_files), true)
        bus!!.post(DoDriveListFiles())
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onDriveList(event: DriveFileList) {
        if(activity == null) {
            return
        }
        dismissProgressDialog()
        val driveFiles = ArrayList<File>(event.files.files ?: emptyList())
        val fileNames = getFileNames(driveFiles)
        var selectedDriveFile : File? = null
        AlertDialog.Builder(requireActivity())
                .setTitle(R.string.restore_database_online_google_drive)
                .setPositiveButton(R.string.restore) { _, _ ->
                    selectedDriveFile?.let {
                        progressDialog = ProgressDialog.show(context, null, getString(R.string.google_drive_restore_in_progress), true)
                        bus!!.post(DoDriveRestore(it))
                    }
                }
                .setSingleChoiceItems(fileNames, -1, DialogInterface.OnClickListener { _: DialogInterface?, which: Int ->
                    if (which >= 0 && which < driveFiles.size) {
                        selectedDriveFile = driveFiles[which]
                    }
                })
                .show()
    }

    private fun getFileNames(files: ArrayList<File>): Array<String?> {
        return Array(files.size) { files[it].name }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onDriveAuthRequired(event: DriveAuthRequired) {
        dismissProgressDialog()
        if(activity == null) {
            return
        }
        resumeGoogleDriveBackupAction = !event.resumeRestore
        resumeGoogleDriveRestoreAction = event.resumeRestore
        // started through the activity so the result is routed via MainActivity.onActivityResult
        requireActivity().startActivityForResult(event.intent, RESOLVE_CONNECTION_REQUEST_CODE)
    }
    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onDriveBackupSuccess(event: DriveBackupSuccess) {
        dismissProgressDialog()
        if(activity == null) {
            return
        }
        Toast.makeText(requireActivity(), getString(R.string.google_drive_backup_success, event.fileName), Toast.LENGTH_LONG).show()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onDriveRestoreSuccess(event: DriveRestoreSuccess?) {
        dismissProgressDialog()
        if(activity == null) {
            return
        }
        Toast.makeText(requireActivity(), R.string.restore_database_success, Toast.LENGTH_LONG).show()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onDriveBackupError(event: DriveBackupError) {
        dismissProgressDialog()
        if(activity == null) {
            return
        }
        Toast.makeText(requireActivity(), getString(R.string.google_drive_connection_failed, event.message), Toast.LENGTH_LONG).show()
    }

    //@OnActivityResult(RESOLVE_CONNECTION_REQUEST_CODE)
    private fun onConnectionRequest(resultCode: Int) {
        if (activity == null) {
            return
        }
        if (resultCode == Activity.RESULT_OK) {
            bus!!.post(ResumeDriveAction())
        } else {
            resumeGoogleDriveBackupAction = false
            resumeGoogleDriveRestoreAction = false
            onDriveBackupError(DriveBackupError(getString(R.string.gdocs_connection_failed)))
        }
    }

    class StartDriveBackup

    class ResumeDriveAction

    class StartDriveRestore


}