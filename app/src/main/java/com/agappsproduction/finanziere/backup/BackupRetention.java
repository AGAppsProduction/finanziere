package com.agappsproduction.finanziere.backup;

import android.util.Log;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Keeps the number of backups bounded: only the latest N backups made by the app are kept, older ones are removed.
 * Only files that are named like the backups the app creates (yyyyMMdd_HHmmss_SSS.backup) are ever considered.
 */
public final class BackupRetention {

    public static final int DEFAULT_KEEP_COUNT = 7;
    public static final int MIN_KEEP_COUNT = 1;
    /** Upper bound that also keeps the parsed number from overflowing. */
    public static final int MAX_KEEP_COUNT = 9999;

    private static final String TAG = "BackupRetention";
    private static final Pattern BACKUP_NAME = Pattern.compile("^[0-9]{8}_[0-9]{6}_[0-9]{3}[.]backup$");

    private BackupRetention() {
    }

    public static boolean isBackupFileName(String name) {
        return name != null && BACKUP_NAME.matcher(name).matches();
    }

    /**
     * @return a valid count (MIN_KEEP_COUNT..MAX_KEEP_COUNT) for the text typed by the user, or -1 when it is
     * empty, not a whole number, zero or negative.
     */
    public static int parseKeepCount(String input) {
        if (input == null) {
            return -1;
        }
        String text = input.trim();
        if (!text.matches("[0-9]{1,5}")) {
            return -1;
        }
        int value = Integer.parseInt(text);
        return value >= MIN_KEEP_COUNT && value <= MAX_KEEP_COUNT ? value : -1;
    }

    /**
     * A stored value that cannot be used (broken, zero, negative) falls back to the default.
     */
    public static int sanitizeKeepCount(int stored) {
        return stored >= MIN_KEEP_COUNT && stored <= MAX_KEEP_COUNT ? stored : DEFAULT_KEEP_COUNT;
    }

    /**
     * @return the names to delete: backups (by name) older than the newest {@code keep}; other names are ignored.
     */
    public static List<String> namesToDelete(List<String> names, int keep) {
        if (keep < MIN_KEEP_COUNT) {
            return Collections.emptyList(); // never delete anything because of a bad value
        }
        List<String> backups = new ArrayList<>();
        for (String name : names) {
            if (isBackupFileName(name)) {
                backups.add(name);
            }
        }
        // the names start with the date and time, so the order by name is the order by age
        Collections.sort(backups, Collections.reverseOrder());
        if (backups.size() <= keep) {
            return Collections.emptyList();
        }
        return new ArrayList<>(backups.subList(keep, backups.size()));
    }

    /**
     * Deletes the oldest backup files in the folder beyond {@code keep}.
     *
     * @return the number of deleted files
     */
    public static int pruneFolder(File folder, int keep) {
        String[] files = folder == null ? null : folder.list();
        if (files == null) {
            return 0;
        }
        List<String> names = new ArrayList<>();
        Collections.addAll(names, files);
        int deleted = 0;
        for (String name : namesToDelete(names, keep)) {
            File file = new File(folder, name);
            if (file.isFile() && file.delete()) {
                deleted++;
            } else {
                Log.w(TAG, "Unable to delete old backup " + name);
            }
        }
        return deleted;
    }
}
