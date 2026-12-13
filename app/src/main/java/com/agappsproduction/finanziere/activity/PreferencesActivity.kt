package com.agappsproduction.finanziere.activity

import android.Manifest
import android.accounts.Account
import android.app.Activity.RESULT_CANCELED
import android.app.Activity.RESULT_OK
import android.app.Dialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.text.InputType
import androidx.preference.EditTextPreference
import java.util.Calendar
import com.agappsproduction.finanziere.backup.BackupRetention
import com.agappsproduction.finanziere.datetime.DateUtils
import com.agappsproduction.finanziere.service.DailyAutoBackupScheduler
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.agappsproduction.finanziere.R
import com.agappsproduction.finanziere.activity.PreferencesActivity.Companion.CHOOSE_ACCOUNT
import com.agappsproduction.finanziere.activity.PreferencesActivity.Companion.SELECT_DATABASE_FOLDER
import com.agappsproduction.finanziere.activity.RequestPermission.isRequestingPermission
import com.agappsproduction.finanziere.app.FinancierApp
import com.agappsproduction.finanziere.dialog.FolderBrowser
import com.agappsproduction.finanziere.dialog.PinDialogPreference
import com.agappsproduction.finanziere.export.Export
import com.agappsproduction.finanziere.utils.DriveSignInErrors
import com.agappsproduction.finanziere.rates.ExchangeRateProviderFactory
import com.agappsproduction.finanziere.utils.FingerprintUtils.fingerprintUnavailable
import com.agappsproduction.finanziere.utils.FingerprintUtils.reasonWhyFingerprintUnavailable
import com.agappsproduction.finanziere.utils.MyPreferences
import com.agappsproduction.finanziere.utils.PinProtection
import com.agappsproduction.finanziere.view.PinView
import org.greenrobot.eventbus.EventBus

class PreferencesFragment: PreferenceFragmentCompat(), SharedPreferences.OnSharedPreferenceChangeListener, PinView.PinListener {
    var pOpenExchangeRatesAppId: Preference? = null
    private var rootKey: String? = null
    private var pinDialog: Dialog? = null
    private var pinPreference: Preference? = null

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        setGDriveBackupFolder()
        if (key == "auto_backup_enabled") {
            // schedule (or cancel) right away instead of waiting for the next app start
            context?.let { DailyAutoBackupScheduler.scheduleNextAutoBackup(it) }
        }
    }

    private fun setAutoBackupSummary() {
        val ctx = context ?: return
        val hhmm = MyPreferences.getAutoBackupTime(ctx)
        val time = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hhmm / 100)
            set(Calendar.MINUTE, hhmm % 100)
        }.time
        val summary = StringBuilder(getString(R.string.auto_backup_enabled_summary_at, DateUtils.getTimeFormat(ctx).format(time)))
        val lastRun = MyPreferences.getLastAutoBackupResultTime(ctx)
        if (lastRun > 0) {
            val whenText = android.text.format.DateUtils.formatDateTime(ctx, lastRun,
                android.text.format.DateUtils.FORMAT_SHOW_DATE or android.text.format.DateUtils.FORMAT_SHOW_TIME or android.text.format.DateUtils.FORMAT_ABBREV_MONTH)
            summary.append("\n").append(getString(R.string.auto_backup_last_run, whenText))
            if (MyPreferences.isLastAutoBackupDriveUsed(ctx)) {
                val error = MyPreferences.getLastAutoBackupDriveError(ctx)
                summary.append("\n").append(
                    if (error == null) getString(R.string.auto_backup_drive_ok)
                    else getString(R.string.auto_backup_drive_failed, error)
                )
            }
        }
        preferenceScreen?.findPreference<Preference>("auto_backup_enabled")?.summary = summary.toString()
    }

    private fun setBackupKeepCount() {
        val pKeep: EditTextPreference? = preferenceScreen?.findPreference("backup_keep_count")
        val ctx = context ?: return
        pKeep?.summary = getString(R.string.backup_keep_count_summary, MyPreferences.getBackupKeepCount(ctx))
        pKeep?.setOnBindEditTextListener { editText ->
            editText.inputType = InputType.TYPE_CLASS_NUMBER
            editText.setText(MyPreferences.getBackupKeepCount(ctx).toString())
            editText.setSelection(editText.text.length)
        }
        pKeep?.setOnPreferenceChangeListener { preference, newValue ->
            val count = BackupRetention.parseKeepCount(newValue as? String)
            if (count < 0) {
                // empty, zero, negative or not a number: keep the previous value
                Toast.makeText(ctx, getString(R.string.backup_keep_count_invalid, BackupRetention.MIN_KEEP_COUNT, BackupRetention.MAX_KEEP_COUNT), Toast.LENGTH_LONG).show()
                false
            } else {
                preference.summary = getString(R.string.backup_keep_count_summary, count)
                // store the cleaned number (e.g. without spaces)
                PreferenceManager.getDefaultSharedPreferences(ctx).edit().putString("backup_keep_count", count.toString()).apply()
                false
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val unmaskedRequestCode = requestCode and 0x0000ffff
        if (resultCode == RESULT_OK || resultCode == RESULT_CANCELED) {
            when (unmaskedRequestCode) {
                SELECT_DATABASE_FOLDER -> {
                    val databaseBackupFolder = data?.getStringExtra(FolderBrowser.PATH)
                    MyPreferences.setDatabaseBackupFolder(context, databaseBackupFolder)
                    setCurrentDatabaseBackupFolder()
                }
                CHOOSE_ACCOUNT -> handleSignInResult(data)
            }
        }
    }

    private fun handleSignInResult(intent: Intent?) {
        GoogleSignIn.getSignedInAccountFromIntent(intent)
            .addOnSuccessListener { googleSignInAccount ->
                MyPreferences.setGoogleDriveAccount(context, googleSignInAccount.email)
                FinancierApp.driveClient.account = googleSignInAccount.account
                selectAccount()
            }.addOnFailureListener { e ->
                DriveSignInErrors.messageFor(requireContext(), e)?.let {
                    Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                }
            }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        this.rootKey = rootKey
        setPreferencesFromResource(R.xml.preferences, rootKey)
        if(rootKey != null) {
            return
        }
        setGDriveBackupFolder()
        val pLocale: Preference? = preferenceScreen?.findPreference("ui_language")
        pLocale?.setOnPreferenceChangeListener { _, newValue ->
            val locale = newValue as String
            MyPreferences.switchLocale(this@PreferencesFragment.context, locale)
            true
        }
        val pNewTransactionShortcut: Preference? =
            preferenceScreen?.findPreference("shortcut_new_transaction")
        pNewTransactionShortcut?.setOnPreferenceClickListener {
            addShortcut(
                ".activity.TransactionActivity",
                R.string.transaction,
                R.drawable.icon_transaction
            )
            true
        }
        val pNewTransferShortcut: Preference? =
            preferenceScreen.findPreference("shortcut_new_transfer")
        pNewTransferShortcut?.setOnPreferenceClickListener {
            addShortcut(".activity.TransferActivity", R.string.transfer, R.drawable.icon_transfer)
            true
        }
        val pDatabaseBackupFolder: Preference? =
            preferenceScreen.findPreference("database_backup_folder")
        // Backups are kept in the app's own storage folder, which cannot be changed
        pDatabaseBackupFolder?.isSelectable = false
        val pGDriveBackupFolder: Preference? = preferenceScreen?.findPreference("backup_folder")
        pGDriveBackupFolder?.setOnPreferenceChangeListener { _, _ ->
            setGDriveBackupFolder()
            true
        }
        val pExchangeProvider: Preference? =
            preferenceScreen.findPreference("exchange_rate_provider")
        pOpenExchangeRatesAppId = preferenceScreen.findPreference("openexchangerates_app_id")
        pExchangeProvider?.onPreferenceChangeListener = Preference.OnPreferenceChangeListener() { preference, newValue ->
            pOpenExchangeRatesAppId?.isEnabled = isOpenExchangeRatesProvider(newValue as String?)
            true
        }
        val pDriveAccount: Preference? =
            preferenceScreen.findPreference("google_drive_backup_account")
        pDriveAccount?.setOnPreferenceClickListener { arg0 ->
            chooseAccount()
            true
        }
        val useFingerprint: Preference? =
            preferenceScreen.findPreference("pin_protection_use_fingerprint")
        if (fingerprintUnavailable(context)) {
            useFingerprint?.summary = getString(
                R.string.fingerprint_unavailable,
                reasonWhyFingerprintUnavailable(context)
            )
            useFingerprint?.isEnabled = false
        }
        setAutoBackupSummary()
        setBackupKeepCount()
        setCurrentDatabaseBackupFolder()
        enableOpenExchangeApp()
        selectAccount()
    }


    override fun onConfirm(pinBase64: String?) {
        pinDialog?.setTitle(R.string.confirm_pin)
    }

    override fun onSuccess(pinBase64: String?) {
        if(pinPreference != null) {
            pinPreference!!.preferenceManager?.sharedPreferences?.edit()?.putString(pinPreference!!.key, pinBase64)?.commit()
        }
        pinDialog?.dismiss()
    }

    override fun onDisplayPreferenceDialog(preference: Preference) {
        if (preference is PinDialogPreference) {
            pinPreference = preference
            val pinView = PinView(context, this, R.layout.lock)
            pinDialog = AlertDialog.Builder(requireContext())
                .setTitle(R.string.set_pin)
                .setView(pinView.view)
                .create()
            pinDialog?.show()
        } else {
            super.onDisplayPreferenceDialog(preference)
        }
    }

    private fun setGDriveBackupFolder() {
        val pGDriveBackupFolder: Preference? = preferenceScreen?.findPreference("backup_folder")
        pGDriveBackupFolder?.summary = MyPreferences.getBackupFolder(context)
    }

    private fun chooseAccount() {
        val signInOptions: GoogleSignInOptions = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_FILE))
            .build()
        val client: GoogleSignInClient = GoogleSignIn.getClient(requireContext(), signInOptions)
        client.signOut().addOnSuccessListener {
            MyPreferences.setGoogleDriveAccount(this@PreferencesFragment.context, "")
            FinancierApp.driveClient.account = null
            startActivityForResult(client.signInIntent, PreferencesActivity.CHOOSE_ACCOUNT)
        }
    }

    private fun selectAccount() {
        val pDriveAccount: Preference? =
            preferenceScreen.findPreference("google_drive_backup_account")
        val account: Account? = selectedAccount
        if (account != null) {
            pDriveAccount?.summary = account.name
        }
    }

    private val selectedAccount: Account?
        get() {
            val accountName = MyPreferences.getGoogleDriveAccount(context)
            return if (accountName.isNullOrEmpty()) null else Account(accountName, "com.google")
        }

    private fun selectDatabaseBackupFolder() {
        val intent = Intent(context, FolderBrowser::class.java)
        intent.putExtra(FolderBrowser.PATH, databaseBackupFolder)
        startActivityForResult(intent, PreferencesActivity.SELECT_DATABASE_FOLDER)
    }

    private fun enableOpenExchangeApp() {
        pOpenExchangeRatesAppId?.isEnabled = MyPreferences.isOpenExchangeRatesProviderSelected(context)
    }

    private val databaseBackupFolder: String
        get() = Export.getBackupFolder(context).absolutePath

    private fun setCurrentDatabaseBackupFolder() {
        val pDatabaseBackupFolder: Preference? =
            preferenceScreen.findPreference("database_backup_folder")
        val summary: String =
            getString(R.string.database_backup_folder_summary, databaseBackupFolder)
        pDatabaseBackupFolder?.summary = summary
    }

    private fun isOpenExchangeRatesProvider(provider: String?): Boolean {
        return ExchangeRateProviderFactory.openexchangerates.name == provider
    }

    private fun addShortcut(activity: String, nameId: Int, iconId: Int) {
        val ctx = requireContext()
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(ctx)) {
            Toast.makeText(ctx, R.string.shortcut_not_supported, Toast.LENGTH_LONG).show()
            return
        }
        val target = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(ctx.packageName, ctx.packageName + activity)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val info = ShortcutInfoCompat.Builder(ctx, activity)
            .setShortLabel(getString(nameId))
            .setIcon(IconCompat.createWithResource(ctx, iconId))
            .setIntent(target)
            .build()
        // the system asks the user to confirm and place the shortcut on the home screen
        ShortcutManagerCompat.requestPinShortcut(ctx, info, null)
    }

    override fun onPause() {
        super.onPause()
        if(rootKey == null) {
            PreferenceManager.getDefaultSharedPreferences(requireContext())
                .unregisterOnSharedPreferenceChangeListener(this)
            PinProtection.lock(requireContext())
        }
    }

    override fun onResume() {
        super.onResume()
        if(rootKey == null) {
            PreferenceManager.getDefaultSharedPreferences(requireContext())
                .registerOnSharedPreferenceChangeListener(this)
            PinProtection.unlock(requireContext())
            }
    }
}

class PreferencesActivity : AppCompatActivity(), PreferenceFragmentCompat.OnPreferenceStartScreenCallback { //PreferenceActivity(), SharedPreferences.OnSharedPreferenceChangeListener {
    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(MyPreferences.switchLocale(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        val key = intent.getStringExtra(STARTING_KEY)
        val args = Bundle()
        val fragment = PreferencesFragment()
        if(key != null) {
            args.putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, key)
            fragment.arguments = args
        }
        supportFragmentManager.beginTransaction().replace(android.R.id.content, fragment).commit()
    }

    companion object {
        const val SELECT_DATABASE_FOLDER = 100
        const val CHOOSE_ACCOUNT = 101
        const val STARTING_KEY = "Key"
    }

    override fun onPreferenceStartScreen(
        caller: PreferenceFragmentCompat,
        pref: PreferenceScreen
    ): Boolean {
        val intent = Intent(this@PreferencesActivity, PreferencesActivity::class.java)
        intent.putExtra(STARTING_KEY, pref.key)
        startActivity(intent)
        return true
    }
}