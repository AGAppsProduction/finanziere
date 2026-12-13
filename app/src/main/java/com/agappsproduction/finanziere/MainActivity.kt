/*******************************************************************************
 * Copyright (c) 2010 Denis Solonenko.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the GNU Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.gnu.org/licenses/old-licenses/gpl-2.0.html
 *
 *
 * Contributors:
 * Denis Solonenko - initial API and implementation
 */
package com.agappsproduction.finanziere

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.Window
import androidx.databinding.DataBindingUtil
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager2.widget.ViewPager2
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.agappsproduction.finanziere.activity.PreferencesActivity.Companion.CHOOSE_ACCOUNT
import com.agappsproduction.finanziere.activity.RefreshSupportedActivity
import com.agappsproduction.finanziere.app.FinancierApp
import com.agappsproduction.finanziere.base.AbstractListFragment
import com.agappsproduction.finanziere.bus.RefreshData
import com.agappsproduction.finanziere.databinding.MainBinding
import com.agappsproduction.finanziere.activity.MenuListItem
import com.agappsproduction.finanziere.db.DatabaseAdapter
import com.agappsproduction.finanziere.export.BackupImportTask
import com.agappsproduction.finanziere.db.DatabaseHelper
import com.agappsproduction.finanziere.dialog.WebViewDialog
import com.agappsproduction.finanziere.utils.DriveSignInErrors
import com.agappsproduction.finanziere.utils.NotificationSupport
import com.agappsproduction.finanziere.protocol.IOnBackPressed
import com.agappsproduction.finanziere.utils.CurrencyCache
import com.agappsproduction.finanziere.utils.MyPreferences
import com.agappsproduction.finanziere.service.DailyAutoBackupScheduler
import com.agappsproduction.finanziere.utils.PinProtection
import com.agappsproduction.finanziere.fragments.MenuListFragment
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode


class MainActivity : FragmentActivity() {
    companion object {
        private var notificationPermissionAsked = false
    }

    private var eventBus: EventBus? = null
    private lateinit var viewModel: MainViewModel

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(MyPreferences.switchLocale(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        viewModel = ViewModelProvider(this, MainViewModelFactory(this)).get(MainViewModel::class.java)
        val binding: MainBinding =  DataBindingUtil.setContentView(this, R.layout.main)
        binding.viewModel = viewModel
        binding.lifecycleOwner = this
        eventBus = EventBus.getDefault()
        initialLoad()
        val tabPager = findViewById<ViewPager2>(R.id.mainViewPager)
        tabPager.offscreenPageLimit = 4
        tabPager.isUserInputEnabled = false
        // a new adapter for every activity instance: it is bound to this activity's fragments and views
        tabPager.adapter = MainViewModel.MainPagerAdapter(this)
    }

    override fun onBackPressed() {
        val tabPager = findViewById<ViewPager2>(R.id.mainViewPager)
        if(tabPager != null) {
            val fragment = supportFragmentManager.findFragmentByTag("f" + tabPager.currentItem)
            var handled = false
            if(fragment is IOnBackPressed) {
                handled = fragment.onBackPressed()
            }
            if(!handled) {
                super.onBackPressed()
            }
        } else {
            super.onBackPressed()
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (event?.action == KeyEvent.ACTION_UP) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    viewModel.navigateDirectional(true)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    viewModel.navigateDirectional(false)
                    return true
                }
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /**
     * Reminders for scheduled transactions are notifications, which need a permission on Android 13+.
     * Ask once per app start when scheduled transactions exist (a one-time schedule, or ones restored from a backup).
     */
    private fun askNotificationPermissionIfScheduled() {
        if (notificationPermissionAsked || !NotificationSupport.needsPermission(this)) {
            return
        }
        Thread {
            val adapter = DatabaseAdapter(this)
            adapter.open()
            val hasScheduled = try {
                adapter.db().rawQuery(
                    "select count(*) from ${DatabaseHelper.TRANSACTION_TABLE} where is_template=2", null
                ).use { it.moveToFirst() && it.getInt(0) > 0 }
            } catch (e: Exception) {
                false
            } finally {
                adapter.close()
            }
            if (hasScheduled) {
                runOnUiThread {
                    if (!isFinishing && !notificationPermissionAsked) {
                        notificationPermissionAsked = true
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }.start()
    }

    override fun onResume() {
        super.onResume()
        PinProtection.unlock(this)
        if (PinProtection.isUnlocked()) {
            WebViewDialog.checkVersionAndShowWhatsNewIfNeeded(this)
            askNotificationPermissionIfScheduled()
        }
        // the system may have postponed the daily alarm (battery saver, standby): do not miss the backup
        DailyAutoBackupScheduler.backupNowIfMissed(this)
        EventBus.getDefault().register(this)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun doRefresh(data: RefreshData) {
        // ViewPager2.childCount is 1 (its inner RecyclerView), so go through the fragment manager to reach every tab
        for (fragment in supportFragmentManager.fragments) {
            if (fragment is AbstractListFragment && fragment.isAdded && fragment.view != null) {
                fragment.recreateCursor()
                fragment.integrityCheck()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        PinProtection.lock(this)
        EventBus.getDefault().unregister(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        PinProtection.immediateLock(this)
    }

    fun refreshCurrentTab() {
        for(fragment in supportFragmentManager.fragments) {
            if(fragment.isVisible && fragment is RefreshSupportedActivity) {
                fragment.recreateCursor()
                fragment.integrityCheck()
            }
        }
    }

    private fun initialLoad() {
        val t3: Long
        val t2: Long
        val t1: Long
        val t0 = System.currentTimeMillis()
        val db = DatabaseAdapter(this)
        db.open()
        try {
            val x = db.db()
            x.beginTransaction()
            t1 = System.currentTimeMillis()
            try {
                updateFieldInTable(x, DatabaseHelper.CATEGORY_TABLE, 0, "title", getString(R.string.no_category))
                updateFieldInTable(x, DatabaseHelper.CATEGORY_TABLE, -1, "title", getString(R.string.split))
                updateFieldInTable(x, DatabaseHelper.PROJECT_TABLE, 0, "title", getString(R.string.no_project))
                updateFieldInTable(x, DatabaseHelper.LOCATIONS_TABLE, 0, "name", getString(R.string.current_location))
                updateFieldInTable(x, DatabaseHelper.LOCATIONS_TABLE, 0, "title", getString(R.string.current_location))
                x.setTransactionSuccessful()
            } finally {
                x.endTransaction()
            }
            t2 = System.currentTimeMillis()
            if (MyPreferences.shouldUpdateHomeCurrency(this)) {
                db.setDefaultHomeCurrency()
            }
            CurrencyCache.initialize(db)
            t3 = System.currentTimeMillis()
            if (MyPreferences.shouldRebuildRunningBalance(this)) {
                db.rebuildRunningBalances()
            }
            if (MyPreferences.shouldUpdateAccountsLastTransactionDate(this)) {
                db.updateAccountsLastTransactionDate()
            }
        } finally {
            db.close()
        }
        val t4 = System.currentTimeMillis()
        Log.d("Financier", "Load time = " + (t4 - t0) + "ms = " + (t2 - t1) + "ms+" + (t3 - t2) + "ms+" + (t4 - t3) + "ms")
    }

    private fun updateFieldInTable(db: SQLiteDatabase, table: String, id: Long, field: String, value: String) {
        db.execSQL("update $table set $field=? where _id=?", arrayOf<Any>(value, id))
    }

    // Google Drive Region

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == CHOOSE_ACCOUNT) {
            handleSignInResult(data)
        } else if (requestCode == MenuListItem.ACTIVITY_RESTORE_FROM_FILE) {
            val uri = data?.data
            if (resultCode == Activity.RESULT_OK && uri != null) {
                confirmRestoreFromFile(uri)
            }
        } else if (requestCode == MenuListItem.ACTIVITY_RESTORE_SETTINGS_FROM_FILE) {
            val uri = data?.data
            if (resultCode == Activity.RESULT_OK && uri != null) {
                android.app.AlertDialog.Builder(this)
                    .setTitle(R.string.restore_settings)
                    .setMessage(R.string.restore_settings_from_file_confirm)
                    .setPositiveButton(R.string.restore) { _, _ -> MenuListItem.runSettingsRestore(this, uri.toString()) }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        } else {
            for(fragment in supportFragmentManager.fragments) {
                if(fragment.isVisible && fragment is MenuListFragment) {
                    fragment.redirectedActivityResult(requestCode, resultCode, data)
                }
            }
        }
    }

    private fun confirmRestoreFromFile(uri: android.net.Uri) {
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.restore_database)
            .setMessage(R.string.restore_from_file_confirm)
            .setPositiveButton(R.string.restore) { _, _ ->
                val progress = android.app.ProgressDialog.show(this, null, getString(R.string.restore_database_inprogress), true)
                BackupImportTask(this, progress).execute(uri.toString())
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    fun googleDriveLogin() {
        val signInOptions = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(Scope(DriveScopes.DRIVE_FILE))
                .build()
        val client = GoogleSignIn.getClient(this, signInOptions)
        startActivityForResult(client.signInIntent, CHOOSE_ACCOUNT)
    }

    private fun handleSignInResult(intent: Intent?) {
        GoogleSignIn.getSignedInAccountFromIntent(intent).addOnSuccessListener { googleSignInAccount: GoogleSignInAccount ->
            MyPreferences.setGoogleDriveAccount(this, googleSignInAccount.email)
            FinancierApp.driveClient.account = googleSignInAccount.account
            EventBus.getDefault().post(MenuListFragment.ResumeDriveAction())
        }.addOnFailureListener { e: Exception ->
            DriveSignInErrors.messageFor(this, e)?.let {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
            }
        }
    }
}