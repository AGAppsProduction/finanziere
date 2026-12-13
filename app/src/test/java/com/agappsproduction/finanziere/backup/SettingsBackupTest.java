package com.agappsproduction.finanziere.backup;

import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.agappsproduction.finanziere.db.AbstractDbTest;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class SettingsBackupTest extends AbstractDbTest {

    private SharedPreferences prefs() {
        return PreferenceManager.getDefaultSharedPreferences(getContext());
    }

    @Test
    public void settings_files_are_never_data_backups() {
        String name = SettingsBackup.newFileName();
        assertTrue(SettingsBackup.isSettingsFileName(name));
        assertFalse(BackupRetention.isBackupFileName(name));
        assertFalse(name.endsWith(".backup"));
        assertFalse(SettingsBackup.isSettingsFileName("20261201_060000_001.backup"));
        assertFalse(SettingsBackup.isSettingsFileName("../settings_20261201_060000_001.settings"));
    }

    @Test
    public void listing_data_backups_ignores_settings_files() throws Exception {
        File dir = com.agappsproduction.finanziere.export.Export.getBackupFolder(getContext());
        File f = SettingsBackup.writeFile(getContext(), dir);
        try {
            for (String n : Backup.listBackups(getContext())) {
                assertFalse(n.equals(f.getName()));
            }
            assertTrue(java.util.Arrays.asList(SettingsBackup.listFiles(dir)).contains(f.getName()));
        } finally {
            f.delete();
        }
    }

    @Test
    public void secrets_and_device_specific_settings_are_not_saved() throws Exception {
        prefs().edit().putString("pin", "salted-hash").putBoolean("pin_protection", true)
                .putBoolean("pin_protection_use_fingerprint", true).putString("openexchangerates_app_id", "KEY")
                .putString("google_drive_backup_account", "me@example.com")
                .putString("database_backup_folder", "/sdcard/x")
                .putLong("auto_backup_last_run", 5L).putBoolean("auto_backup_enabled", true).commit();
        String json = new String(SettingsBackup.toBytes(getContext()), StandardCharsets.UTF_8);
        assertFalse(json.contains("salted-hash"));
        assertFalse(json.contains("KEY"));
        assertFalse(json.contains("me@example.com"));
        assertFalse(json.contains("/sdcard/x"));
        assertFalse(json.contains("auto_backup_last_run"));
        assertTrue(json.contains("auto_backup_enabled"));
    }

    @Test
    public void backup_then_restore_brings_settings_back_and_keeps_the_rest() throws Exception {
        prefs().edit().putBoolean("hide_closed_accounts", true).putString("ui_language", "de")
                .putString("pin", "H1").commit();
        byte[] saved = SettingsBackup.toBytes(getContext());
        prefs().edit().putBoolean("hide_closed_accounts", false).putString("ui_language", "ru")
                .putString("pin", "H2").commit();

        int n = SettingsBackup.restore(getContext(), saved);

        assertTrue(n >= 2);
        assertTrue(prefs().getBoolean("hide_closed_accounts", false));
        assertEquals("de", prefs().getString("ui_language", ""));
        assertEquals("H2", prefs().getString("pin", ""));
    }

    @Test
    public void a_crafted_file_cannot_set_settings_outside_the_list() throws Exception {
        String json = "{\"format\":\"finanziere-settings\",\"version\":1,\"preferences\":{"
                + "\"pin\":{\"t\":\"string\",\"v\":\"evil\"},\"pin_protection\":{\"t\":\"boolean\",\"v\":true},"
                + "\"alternate_blotter_rows\":{\"t\":\"boolean\",\"v\":true}}}";
        prefs().edit().putString("pin", "H").commit();
        assertEquals(1, SettingsBackup.restore(getContext(), json.getBytes(StandardCharsets.UTF_8)));
        assertEquals("H", prefs().getString("pin", ""));
        assertFalse(prefs().getBoolean("pin_protection", false));
    }

    @Test
    public void other_files_are_rejected_and_change_nothing() throws Exception {
        prefs().edit().putBoolean("hide_closed_accounts", true).commit();
        for (String bad : new String[]{"", "not json", "{}", "PACKAGE:x\n#START", "{\"format\":\"finanziere-settings\",\"version\":99,\"preferences\":{}}"}) {
            try {
                SettingsBackup.restore(getContext(), bad.getBytes(StandardCharsets.UTF_8));
                fail("accepted: " + bad);
            } catch (IOException expected) {
                // fine
            }
        }
        assertTrue(prefs().getBoolean("hide_closed_accounts", false));
    }

    @Test
    public void every_saved_key_is_a_real_setting() throws Exception {
        File xml = new File("src/main/res/xml/preferences.xml");
        String text = new String(Files.readAllBytes(xml.toPath()), StandardCharsets.UTF_8);
        for (String key : SettingsBackup.KEYS) {
            assertTrue(key, text.contains("android:key=\"" + key + "\""));
        }
        for (String never : new String[]{"pin", "pin_protection", "openexchangerates_app_id", "google_drive_backup_account"}) {
            assertFalse(SettingsBackup.KEYS.contains(never));
        }
    }
}
