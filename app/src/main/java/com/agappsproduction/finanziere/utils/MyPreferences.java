package com.agappsproduction.finanziere.utils;

import android.content.Context;
import com.agappsproduction.finanziere.backup.BackupRetention;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.preference.PreferenceManager;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Locale;

import com.agappsproduction.finanziere.export.Export;
import com.agappsproduction.finanziere.export.ImportExportException;
import com.agappsproduction.finanziere.model.Currency;
import com.agappsproduction.finanziere.model.TransactionStatus;
import com.agappsproduction.finanziere.rates.ExchangeRateProvider;
import com.agappsproduction.finanziere.rates.ExchangeRateProviderFactory;

public class MyPreferences {

    /** Google Drive folder used when the user has not chosen one. */
    public static final String DEFAULT_DRIVE_BACKUP_FOLDER = "Finanziere Backups";

    private static final String ENTITY_SELECTOR_LIST = "list";
    private static final String ENTITY_SELECTOR_FILTER = "filter";
    private static final String ENTITY_SELECTOR_FILTER_RECENT = "filter_recent";

    public enum AccountSortOrder {
        SORT_ORDER_ASC("sortOrder", true),
        SORT_ORDER_DESC("sortOrder", false),
        NAME("title", true),
        LAST_TRANSACTION_ASC("lastTransactionDate", true),
        LAST_TRANSACTION_DESC("lastTransactionDate", false);

        public final String property;
        public final boolean asc;

        AccountSortOrder(String property, boolean asc) {
            this.property = property;
            this.asc = asc;
        }
    }

    public enum LocationsSortOrder {
        FREQUENCY("count", false),
        TITLE("title", true);

        public final String property;
        public final boolean asc;

        LocationsSortOrder(String property, boolean asc) {
            this.property = property;
            this.asc = asc;
        }
    }

    public enum TemplatesSortOrder {
        DATE("datetime", false),
        NAME("template_name", true),
        ACCOUNT("from_account", true);

        public final String property;
        public final boolean asc;

        TemplatesSortOrder(String property, boolean asc) {
            this.property = property;
            this.asc = asc;
        }
    }

    public enum BudgetsSortOrder {
        DATE("startDate", false),
        NAME("title", true),
        AMOUNT("amount", false);

        public final String property;
        public final boolean asc;

        BudgetsSortOrder(String property, boolean asc) {
            this.property = property;
            this.asc = asc;
        }
    }

    public enum StartupScreen {
        ACCOUNTS("accounts"),
        BLOTTER("blotter"),
        BUDGETS("budgets"),
        REPORTS("reports");

        public final String tag;

        StartupScreen(String tag) {
            this.tag = tag;
        }
    }

    private static Method hasSystemFeatureMethod;

    static {
        // hack for 1.5/1.6 devices
        try {
            hasSystemFeatureMethod = PackageManager.class.getMethod("hasSystemFeature", String.class);
        } catch (NoSuchMethodException ex) {
            hasSystemFeatureMethod = null;
        }

    }

    public static boolean isPinProtected(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("pin_protection", false);
    }

    public static boolean isPinProtectedNewTransaction(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("pin_protection_lock_transaction", true);
    }

    public static boolean isPinLockEnabled(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return isPinProtected(context) && sharedPreferences.getBoolean("pin_protection_lock", true);
    }

    public static boolean isPinLockUseFingerprint(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return isPinProtected(context) && sharedPreferences.getBoolean("pin_protection_use_fingerprint", false);
    }

    public static boolean isUseFingerprintFallbackToPinEnabled(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return isPinProtected(context) && sharedPreferences.getBoolean("pin_protection_use_fingerprint_fallback_to_pin", true);
    }

    public static int getLockTimeSeconds(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return isPinLockEnabled(context) ? 60 * Integer.parseInt(sharedPreferences.getString("pin_protection_lock_time", "5")) : 0;
    }

    public static String getPin(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getString("pin", null);
    }

    public static AccountSortOrder getAccountSortOrder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String sortOrder = sharedPreferences.getString("sort_accounts", AccountSortOrder.SORT_ORDER_DESC.name());
        return AccountSortOrder.valueOf(sortOrder);
    }

    public static LocationsSortOrder getLocationsSortOrder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String sortOrder = sharedPreferences.getString("sort_locations", LocationsSortOrder.TITLE.name());
        if ("NAME".equals(sortOrder)) {
            sortOrder = "TITLE";
        }
        return LocationsSortOrder.valueOf(sortOrder);
    }

    public static TemplatesSortOrder getTemplatesSortOrder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String sortOrder = sharedPreferences.getString("sort_templates", TemplatesSortOrder.DATE.name());
        return TemplatesSortOrder.valueOf(sortOrder);
    }

    public static BudgetsSortOrder getBudgetsSortOrder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String sortOrder = sharedPreferences.getString("sort_budgets", BudgetsSortOrder.DATE.name());
        return BudgetsSortOrder.valueOf(sortOrder);
    }

    public static long getLastAccount(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getLong("last_account_id", -1);
    }

    public static void setLastAccount(Context context, long accountId) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        sharedPreferences.edit().putLong("last_account_id", accountId).apply();
    }

    public static boolean isRememberAccount(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("remember_last_account", true);
    }

    public static boolean isRememberCategory(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("remember_last_category", false);
    }

    public static boolean isRememberLocation(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("remember_last_location", false);
    }

    public static boolean isRememberProject(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("remember_last_project", false);
    }

    public static boolean isShowTakePicture(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return isCameraSupported(context) && sharedPreferences.getBoolean("ntsl_show_picture", true);
    }

    public static boolean isShowCategoryInTransferScreen(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_show_category_in_transfer", true);
    }

    public static boolean isShowPayee(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_show_payee", true);
    }

    public static boolean isShowPayeeInTransfers(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_show_payee_in_transfers", false);
    }

    public static boolean isShowCurrency(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_show_currency", true);
    }

    public static boolean isEnterCurrencyDecimalPlaces(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_enter_currency_decimal_places", true);
    }

    public static int getPayeeOrder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return Integer.parseInt(sharedPreferences.getString("ntsl_show_payee_order", "1"));
    }

    public static boolean isShowLocation(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return isLocationSupported(context) && sharedPreferences.getBoolean("ntsl_show_location", true);
    }

    public static int getLocationOrder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return Integer.parseInt(sharedPreferences.getString("ntsl_show_location_order", "1"));
    }

    public static boolean isShowIsCCardPayment(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_show_is_ccard_payment", true);
    }

    public static boolean isOpenCalculatorForTemplates(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_open_calculator_for_template_transactions", true);
    }

    public static boolean isPayeeSelectorList(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return ENTITY_SELECTOR_LIST.equals(sharedPreferences.getString("payee_selector", ENTITY_SELECTOR_FILTER));
    }

    public static boolean isProjectSelectorList(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return ENTITY_SELECTOR_LIST.equals(sharedPreferences.getString("project_selector", ENTITY_SELECTOR_FILTER));
    }

    /** Filter on tap, with a list button that offers the entities used last. */
    private static boolean isEntitySelectorRecent(Context context, String key) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return ENTITY_SELECTOR_FILTER_RECENT.equals(sharedPreferences.getString(key, ENTITY_SELECTOR_FILTER));
    }

    public static boolean isPayeeSelectorRecent(Context context) {
        return isEntitySelectorRecent(context, "payee_selector");
    }

    public static boolean isProjectSelectorRecent(Context context) {
        return isEntitySelectorRecent(context, "project_selector");
    }

    public static boolean isLocationSelectorRecent(Context context) {
        return isEntitySelectorRecent(context, "location_selector");
    }

    public static boolean isCategorySelectorRecent(Context context) {
        return isEntitySelectorRecent(context, "category_selector");
    }

    public static boolean isCategorySelectorList(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return ENTITY_SELECTOR_LIST.equals(sharedPreferences.getString("category_selector", ENTITY_SELECTOR_FILTER));
    }

    public static boolean isLocationSelectorList(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return ENTITY_SELECTOR_LIST.equals(sharedPreferences.getString("location_selector", ENTITY_SELECTOR_FILTER));
    }

    /**
     * Get google docs user login registered on preferences
     */
    public static String getUserLogin(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getString("user_login", null);
    }

    /**
     * Get google docs user password registered on preferences
     */
    public static String getUserPassword(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getString("user_password", null);
    }

    /**
     * Get google docs backup folder registered on preferences
     */
    public static String getBackupFolder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String folder = sharedPreferences.getString("backup_folder", null);
        return folder == null || folder.trim().isEmpty() ? DEFAULT_DRIVE_BACKUP_FOLDER : folder.trim();
    }

    /**
     * Gets the string representing reference currency registered on preferences to display chart reports.
     *
     * @param context The activity context
     * @return The string representing the currency registered as a reference to display chart reports or null if not configured yet.
     */
    public static String getReferenceCurrencyTitle(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getString("report_reference_currency", "");
    }

    /**
     * Gets the reference currency registered on preferences to display chart reports.
     *
     * @param context The activity context
     * @return The currency registered as a reference to display chart reports or null if not configured yet.
     */
    public static Currency getReferenceCurrency(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);

        Collection<Currency> currencies = CurrencyCache.getAllCurrencies();
        Currency cur = null;
        try {
            String refCurrency = sharedPreferences.getString("report_reference_currency", null);
            if (currencies != null && currencies.size() > 0) {
                for (Currency currency : currencies) {
                    if (currency.title.equals(refCurrency)) cur = currency;
                }
            }
        } catch (Exception e) {
            return null;
        }
        return cur;
    }

    /**
     * Gets the period of reference (number of Months to display the 2D report) registered on preferences.
     *
     * @param context The activity context
     * @return The number of months registered as a period of reference to display chart reports or 0 if not configured yet.
     */
    public static int getPeriodOfReference(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String p = sharedPreferences.getString("report_reference_period", "0");
        return Integer.parseInt(p);
    }

    /**
     * Gets the reference month.
     *
     * @param context The activity context.
     * @return The reference month that represents the end of the report period.
     */
    public static int getReferenceMonth(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String month = sharedPreferences.getString("report_reference_month", "0");
        return Integer.parseInt(month);
    }

    /**
     * Gets the flag that indicates if the sub categories will be available individually in 2D report or not.
     *
     * @param context The activity context.
     * @return True if the sub categories shall be displayed in the Report 2D list of categories, false otherwise.
     */
    public static boolean includeSubCategoriesInReport(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("report_include_sub_categories", true);
    }

    /**
     * Gets the flag that indicates if the list of filter ids will include No Filter (no category, no project or current location) or not.
     *
     * @param context The activity context.
     * @return True if no category, no project and current location shall be displayed in 2D Reports, false otherwise.
     */
    public static boolean includeNoFilterInReport(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("report_include_no_filter", true);
    }

    /**
     * Get the flag that indicates if the category monthly result will consider the result of its sub categories or not.
     *
     * @param context The activity context.
     * @return True if the category result shall include the result of its categories, false otherwise.
     */
    public static boolean addSubCategoriesToSum(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("report_add_sub_categories_result", false);
    }

    /**
     * Gets the flag that indicates if the statistics calculation will consider null values or not.
     *
     * @param context The activity context.
     * @return True if the null values shall impact the statistics, false otherwise.
     */
    public static boolean considerNullResultsInReport(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("report_consider_null_results", true);
    }

    public static boolean isShowNote(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_show_note", true);
    }

    public static int getNoteOrder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return Integer.parseInt(sharedPreferences.getString("ntsl_show_note_order", "3"));
    }

    public static boolean isShowProject(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_show_project", true);
    }

    public static int getProjectOrder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return Integer.parseInt(sharedPreferences.getString("ntsl_show_project_order", "4"));
    }

    public static boolean isUseFixedLayout(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("ntsl_use_fixed_layout", true);
    }

    public static boolean isWidgetEnabled(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("enable_widget", true);
    }

    public static boolean isIncludeTransfersIntoReports(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("include_transfers_into_reports", false);
    }

    public static boolean isRestoreMissedScheduledTransactions(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("restore_missed_scheduled_transactions", true);
    }

    public static boolean isShowRunningBalance(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("show_running_balance", true);
    }

    public static boolean isBlotterAlternateColors(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("alternate_blotter_rows", true);
    }

    public static boolean isAccountAlternateColors(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("alternate_account_rows", true);
    }

    private static final String DEFAULT = "default";

    public static Context switchLocale(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String locale = sharedPreferences.getString("ui_language", DEFAULT);
        return switchLocale(context, locale);
    }

    public static Context switchLocale(Context context, String locale) {
        Locale newLocale = parseLocale(locale);
        return newLocale == null ? context : switchLocale(context, newLocale);
    }

    /**
     * @return the locale for a "ui_language" preference value, null for the system default
     */
    public static Locale parseLocale(String locale) {
        if (locale == null || DEFAULT.equals(locale)) {
            return null;
        }
        String[] a = locale.split("-");
        String language = a[0];
        String country = a.length > 1 ? a[1] : null;
        return country != null ? new Locale(language, country) : new Locale(language);
    }

    /**
     * Android resets the JVM default locale to the system one on configuration changes, after the activities have
     * set the language chosen in the app. Date formatting by the framework follows the JVM default, so every
     * formatting call first puts the app language back.
     */
    public static void applyUiLanguage(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        Locale locale = parseLocale(sharedPreferences.getString("ui_language", DEFAULT));
        if (locale != null && !locale.equals(Locale.getDefault())) {
            Locale.setDefault(locale);
        }
    }

    public static String formatDateTime(Context context, long millis, int flags) {
        applyUiLanguage(context);
        return android.text.format.DateUtils.formatDateTime(context, millis, flags);
    }

    public static String formatDateRange(Context context, long start, long end, int flags) {
        applyUiLanguage(context);
        return android.text.format.DateUtils.formatDateRange(context, start, end, flags);
    }

    private static Context switchLocale(Context context, Locale locale) {
        Locale.setDefault(locale);
        Resources res = context.getResources();
        Configuration config = new Configuration(res.getConfiguration());
        config.setLocale(locale);
        context = context.createConfigurationContext(config);
        Log.i("MyPreferences", "Switching locale to " + config.locale.getDisplayName());
        return context;
    }

    public static boolean isCameraSupported(Context context) {
        return isFeatureSupported(context, PackageManager.FEATURE_CAMERA);
    }

    public static boolean isLocationSupported(Context context) {
        return isFeatureSupported(context, PackageManager.FEATURE_LOCATION);
    }

    public static boolean isAutoBackupEnabled(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("auto_backup_enabled", false);
    }

    public static int getAutoBackupTime(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getInt("auto_backup_time", 600);
    }

    public static long getLastAutoBackupSuccess(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getLong("auto_backup_last_success", 0);
    }

    public static void setLastAutoBackupSuccess(Context context, long time) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putLong("auto_backup_last_success", time).apply();
    }

    public static long getLastAutoBackupAttempt(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getLong("auto_backup_last_attempt", 0);
    }

    public static void setLastAutoBackupAttempt(Context context, long time) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putLong("auto_backup_last_attempt", time).apply();
    }

    /**
     * @return the name of the local backup whose Google Drive upload has failed and is still to be repeated, or null
     */
    public static String getPendingDriveUpload(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getString("auto_backup_drive_pending", null);
    }

    public static int getPendingDriveUploadAttempts(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getInt("auto_backup_drive_attempts", 0);
    }

    public static void setPendingDriveUpload(Context context, String fileName, int attempts) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putString("auto_backup_drive_pending", fileName)
                .putInt("auto_backup_drive_attempts", attempts)
                .apply();
    }

    public static void clearPendingDriveUpload(Context context) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .remove("auto_backup_drive_pending")
                .remove("auto_backup_drive_attempts")
                .apply();
    }

    /**
     * Remembers how the latest automatic backup went, to show it in the settings.
     *
     * @param driveError null when the upload to Google Drive worked, otherwise the reason it failed
     * @param driveUsed  false when the backup is not uploaded to Google Drive at all
     */
    public static void setLastAutoBackupResult(Context context, long time, boolean driveUsed, String driveError) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putLong("auto_backup_result_time", time)
                .putBoolean("auto_backup_result_drive_used", driveUsed)
                .putString("auto_backup_result_drive_error", driveError)
                .apply();
    }

    public static void setLastAutoBackupDriveResult(Context context, String driveError) {
        setLastAutoBackupResult(context, System.currentTimeMillis(), true, driveError);
    }

    public static long getLastAutoBackupResultTime(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getLong("auto_backup_result_time", 0);
    }

    public static boolean isLastAutoBackupDriveUsed(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getBoolean("auto_backup_result_drive_used", false);
    }

    public static String getLastAutoBackupDriveError(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getString("auto_backup_result_drive_error", null);
    }

    public static boolean isBackupCleanupEnabled(Context context) {
        return getBoolean(context, "backup_cleanup_enabled", false);
    }

    public static int getBackupKeepCount(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        int count;
        try {
            count = Integer.parseInt(sharedPreferences.getString("backup_keep_count", String.valueOf(BackupRetention.DEFAULT_KEEP_COUNT)).trim());
        } catch (Exception e) {
            count = -1;
        }
        return BackupRetention.sanitizeKeepCount(count);
    }

    public static boolean isCollapseBlotterButtons(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("collapse_blotter_buttons", false);
    }

    private static boolean isFeatureSupported(Context context, String feature) {
        if (hasSystemFeatureMethod != null) {
            PackageManager pm = context.getPackageManager();
            try {
                return (Boolean) hasSystemFeatureMethod.invoke(pm, feature);
            } catch (Exception e) {
                Log.w("Financier", "Some problems executing PackageManager.hasSystemFeature(" + feature + ")", e);
                return false;
            }
        }
        Log.i("Financier", "It's an old device - no PackageManager.hasSystemFeature");
        return true;
    }

    public static boolean shouldRebuildRunningBalance(Context context) {
        return getOneTimeFlag(context, "should_rebuild_running_balance");
    }

    public static boolean shouldUpdateHomeCurrency(Context context) {
        return getOneTimeFlag(context, "should_update_home_currency");
    }

    public static boolean shouldUpdateAccountsLastTransactionDate(Context context) {
        return getOneTimeFlag(context, "should_update_accounts_last_transaction_date");
    }

    private static boolean getOneTimeFlag(Context context, String name) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean result = sharedPreferences.getBoolean(name, true);
        if (result) {
            sharedPreferences.edit().putBoolean(name, false).apply();
        }
        return result;
    }

    public static String getDatabaseBackupFolder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getString("database_backup_folder", Export.defaultExportPath(context).getAbsolutePath());
    }

    public static void setDatabaseBackupFolder(Context context, String databaseBackupFolder) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        sharedPreferences.edit().putString("database_backup_folder", databaseBackupFolder).apply();
    }

    public static String[] getReportPreferences(Context context) {
        String[] preferences = new String[7];
        preferences[0] = getReferenceCurrencyTitle(context);
        preferences[1] = Integer.toString(getPeriodOfReference(context));
        preferences[2] = Integer.toString(getReferenceMonth(context));
        preferences[3] = Boolean.toString(considerNullResultsInReport(context));
        preferences[4] = Boolean.toString(includeNoFilterInReport(context));
        preferences[5] = Boolean.toString(includeSubCategoriesInReport(context));
        preferences[6] = Boolean.toString(addSubCategoriesToSum(context));
        return preferences;
    }

    public static boolean isQuickMenuEnabledForAccount(Context context) {
        return getBoolean(context, "quick_menu_account_enabled", true);
    }

    public static boolean isQuickMenuEnabledForTransaction(Context context) {
        return getBoolean(context, "quick_menu_transaction_enabled", true);
    }

    public static boolean isUseHierarchicalCategorySelector(Context context) {
        return getBoolean(context, "use_hierarchical_category_selector", true);
    }

    public static boolean isAutoSelectChildCategory(Context context) {
        return getBoolean(context, "hierarchical_category_selector_select_child_immediately", true);
    }

    public static boolean isSeparateIncomeExpense(Context context) {
        return getBoolean(context, "hierarchical_category_selector_income_expense", false);
    }

    public static boolean isShowAccountLastTransactionDate(Context context) {
        return getBoolean(context, "show_account_last_transaction_date", true);
    }

    public static boolean isHideClosedAccounts(Context context) {
        return getBoolean(context, "hide_closed_accounts", false);
    }

    public static boolean isPinHapticFeedbackEnabled(Context context) {
        return getBoolean(context, "pin_protection_haptic_feedback", true);
    }

    public static boolean isShowMenuButtonOnAccountsScreen(Context context) {
        return getBoolean(context, "show_menu_button_on_accounts_screen", true);
    }

    public static StartupScreen getStartupScreen(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String screen = sharedPreferences.getString("startup_screen", StartupScreen.ACCOUNTS.name());
        return StartupScreen.valueOf(screen);
    }

    public static ExchangeRateProvider createExchangeRatesProvider(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        ExchangeRateProviderFactory factory = getExchangeRateProviderFactory(sharedPreferences);
        return factory.createProvider(sharedPreferences);
    }

    private static ExchangeRateProviderFactory getExchangeRateProviderFactory(SharedPreferences sharedPreferences) {
        String provider = sharedPreferences.getString("exchange_rate_provider", ExchangeRateProviderFactory.freeCurrency.name());
        // "flowzr" and "webservicex" providers no longer exist; fall back to the default one
        try {
            return ExchangeRateProviderFactory.valueOf(provider);
        } catch (IllegalArgumentException e) {
            return ExchangeRateProviderFactory.freeCurrency;
        }
    }

    public static boolean isOpenExchangeRatesProviderSelected(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return getExchangeRateProviderFactory(sharedPreferences) == ExchangeRateProviderFactory.openexchangerates;
    }

    private static boolean getBoolean(Context context, String name, boolean defaultValue) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean(name, defaultValue);
    }

    public static String getGoogleDriveFolder(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getString("googledrive_folder", "financial_docs");
    }

    public static boolean doGoogleDriveUpload(Context context) {
        return getBoolean(context, "googledrive_upload", false);
    }


    public static String getGoogleDriveAccount(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getString("google_drive_backup_account", null);
    }

    public static void setGoogleDriveAccount(Context context, String accountName) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        sharedPreferences.edit().putString("google_drive_backup_account", accountName).apply();
    }

    public static boolean isGoogleDriveFullReadonly(Context context) {
        return getBoolean(context, "google_drive_backup_full_readonly", false);
    }

    public static boolean isGoogleDriveUploadBackups(Context context) {
        return getBoolean(context, "google_drive_upload_backup", false);
    }

    public static boolean isGoogleDriveUploadAutoBackups(Context context) {
        // the automatic backup follows the visible "Upload Backups" setting
        return isGoogleDriveUploadBackups(context);
    }

    public static long getLastAutobackupCheck(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getLong("last_autobackup_check", 0);
    }

    public static void updateLastAutobackupCheck(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        sharedPreferences.edit().putLong("last_autobackup_check", System.currentTimeMillis()).apply();
    }

    public static boolean isAutoBackupReminderEnabled(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("auto_backup_reminder_enabled", true);
    }

    public static boolean isAutoBackupWarningEnabled(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean("auto_backup_warning_enabled", true);
    }

    public static void notifyAutobackupFailed(Context context, Exception e) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        sharedPreferences.edit()
                .putBoolean("auto_backup_failed_notify", isAutoBackupWarningEnabled(context))
                .putString("auto_backup_failed_error", messageForException(context, e))
                .putLong("auto_backup_failed_timestamp", System.currentTimeMillis())
                .apply();
    }

    private static String messageForException(Context context, Exception e) {
        if (e instanceof ImportExportException) {
            ImportExportException importExportException = (ImportExportException) e;
            String message = context.getString(importExportException.errorResId);
            if (e.getCause() != null) {
                message += " - " + e.getCause().getMessage();
            }
            return message;
        } else {
            return e.getMessage();
        }
    }

    public static void notifyAutobackupSucceeded(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        sharedPreferences.edit().putBoolean("auto_backup_failed_notify", false).apply();
    }

    public static AutobackupStatus getAutobackupStatus(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return new AutobackupStatus(
                sharedPreferences.getBoolean("auto_backup_failed_notify", false),
                sharedPreferences.getString("auto_backup_failed_error", null),
                sharedPreferences.getLong("auto_backup_failed_timestamp", 0)
        );
    }

    public static class AutobackupStatus {
        public final boolean notify;
        public final String errorMessage;
        public final long timestamp;

        private AutobackupStatus(boolean notify, String errorMessage, long timestamp) {
            this.notify = notify;
            this.errorMessage = errorMessage;
            this.timestamp = timestamp;
        }
    }

}
