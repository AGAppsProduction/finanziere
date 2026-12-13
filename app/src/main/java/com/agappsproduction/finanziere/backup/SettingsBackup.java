package com.agappsproduction.finanziere.backup;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A manual, one-time backup of the app's settings (the preferences), kept apart from the data backups:
 * the files have their own name and extension, so the backup logic of the data (retention, last backup,
 * catch-up, Google Drive retry, restore lists) never sees them.
 * <p>
 * Only the settings the user can change in the Settings screen are saved. Secrets and anything tied to this
 * phone are left out on purpose: the PIN and fingerprint settings, the exchange-rate API key, the chosen Google
 * account and the backup folder path.
 */
public final class SettingsBackup {

    public static final String EXTENSION = ".settings";
    public static final String FORMAT = "finanziere-settings";
    public static final int FORMAT_VERSION = 1;
    public static final String MIME_TYPE = "application/json";
    /** Suffix of the Google Drive folder name, so the settings files never mix with the data backups. */
    public static final String DRIVE_FOLDER_SUFFIX = " Settings";

    private static final Pattern FILE_NAME = Pattern.compile("^settings_[0-9]{8}_[0-9]{6}_[0-9]{3}[.]settings$");

    /** The settings that are saved; everything else in the preferences is ignored on backup and on restore. */
    public static final Set<String> KEYS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "ui_language", "startup_screen", "quick_menu_account_enabled", "show_account_last_transaction_date",
            "sort_accounts", "hide_closed_accounts", "show_menu_button_on_accounts_screen", "alternate_account_rows",
            "quick_menu_transaction_enabled", "collapse_blotter_buttons", "show_running_balance",
            "alternate_blotter_rows", "category_selector", "use_hierarchical_category_selector",
            "hierarchical_category_selector_select_child_immediately", "hierarchical_category_selector_income_expense",
            "remember_last_account", "remember_last_category", "remember_last_location", "remember_last_project",
            "ntsl_use_fixed_layout", "ntsl_show_currency", "ntsl_enter_currency_decimal_places", "ntsl_show_payee",
            "ntsl_show_location", "ntsl_show_location_order", "ntsl_show_note", "ntsl_show_note_order",
            "ntsl_show_project", "ntsl_show_project_order", "ntsl_show_picture", "ntsl_show_is_ccard_payment",
            "ntsl_show_category_in_transfer", "ntsl_show_payee_in_transfers",
            "ntsl_open_calculator_for_template_transactions", "enable_widget",
            "auto_backup_reminder_enabled", "auto_backup_enabled", "auto_backup_warning_enabled",
            "backup_cleanup_enabled", "backup_keep_count", "backup_folder", "google_drive_upload_backup",
            "exchange_rate_provider", "payee_selector", "location_selector", "project_selector",
            "sort_locations", "sort_templates", "sort_budgets", "include_transfers_into_reports",
            "restore_missed_scheduled_transactions", "pin_protection_haptic_feedback")));

    private SettingsBackup() {
    }

    public static boolean isSettingsFileName(String name) {
        return name != null && FILE_NAME.matcher(name).matches();
    }

    public static String newFileName() {
        return "settings_" + new SimpleDateFormat("yyyyMMdd'_'HHmmss'_'SSS").format(new Date()) + EXTENSION;
    }

    /** Settings files in the local backup folder, newest first. */
    public static String[] listFiles(File folder) {
        String[] files = folder == null ? null : folder.list((dir, name) -> isSettingsFileName(name));
        if (files == null) {
            return new String[0];
        }
        Arrays.sort(files, Collections.reverseOrder());
        return files;
    }

    public static byte[] toBytes(Context context) throws JSONException {
        return toJson(PreferenceManager.getDefaultSharedPreferences(context).getAll(), versionCode(context))
                .toString(2).getBytes(StandardCharsets.UTF_8);
    }

    /** Writes a new settings file to the folder and returns it. */
    public static File writeFile(Context context, File folder) throws JSONException, IOException {
        File file = new File(folder, newFileName());
        java.nio.file.Files.write(file.toPath(), toBytes(context));
        return file;
    }

    static JSONObject toJson(Map<String, ?> all, int versionCode) throws JSONException {
        JSONObject prefs = new JSONObject();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            if (!KEYS.contains(e.getKey()) || e.getValue() == null) {
                continue;
            }
            Object v = e.getValue();
            JSONObject item = new JSONObject();
            if (v instanceof Boolean) {
                item.put("t", "boolean");
            } else if (v instanceof String) {
                item.put("t", "string");
            } else if (v instanceof Integer) {
                item.put("t", "int");
            } else if (v instanceof Long) {
                item.put("t", "long");
            } else if (v instanceof Float) {
                item.put("t", "float");
            } else {
                continue;
            }
            item.put("v", v);
            prefs.put(e.getKey(), item);
        }
        JSONObject root = new JSONObject();
        root.put("format", FORMAT);
        root.put("version", FORMAT_VERSION);
        root.put("appVersionCode", versionCode);
        root.put("preferences", prefs);
        return root;
    }

    /**
     * Applies the settings from a settings file.
     *
     * @return the number of settings restored
     * @throws IOException when the content is not a Finanziere settings file
     */
    public static int restore(Context context, byte[] content) throws IOException {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return apply(prefs, content);
    }

    static int apply(SharedPreferences prefs, byte[] content) throws IOException {
        JSONObject root;
        try {
            root = new JSONObject(new String(content, StandardCharsets.UTF_8));
            if (!FORMAT.equals(root.optString("format")) || root.optInt("version", 0) < 1
                    || root.optInt("version") > FORMAT_VERSION) {
                throw new IOException("Not a Finanziere settings file");
            }
            JSONObject items = root.getJSONObject("preferences");
            SharedPreferences.Editor editor = prefs.edit();
            int count = 0;
            java.util.Iterator<String> keys = items.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                if (!KEYS.contains(key)) {
                    continue;
                }
                JSONObject item = items.getJSONObject(key);
                String type = item.getString("t");
                switch (type) {
                    case "boolean":
                        editor.putBoolean(key, item.getBoolean("v"));
                        break;
                    case "string":
                        editor.putString(key, item.getString("v"));
                        break;
                    case "int":
                        editor.putInt(key, item.getInt("v"));
                        break;
                    case "long":
                        editor.putLong(key, item.getLong("v"));
                        break;
                    case "float":
                        editor.putFloat(key, (float) item.getDouble("v"));
                        break;
                    default:
                        continue;
                }
                count++;
            }
            editor.commit();
            return count;
        } catch (JSONException e) {
            throw new IOException("Not a Finanziere settings file", e);
        }
    }

    private static int versionCode(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }
}
