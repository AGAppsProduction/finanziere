package com.agappsproduction.finanziere.backup;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BackupRetentionTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private static final String B1 = "20261201_060000_001.backup";
    private static final String B2 = "20261202_060000_001.backup";
    private static final String B3 = "20261203_183915_457.backup";
    private static final String B4 = "20261204_060000_000.backup";

    @Test
    public void should_recognize_only_the_apps_own_backup_names() {
        assertTrue(BackupRetention.isBackupFileName(B1));
        assertFalse(BackupRetention.isBackupFileName("holiday.backup"));
        assertFalse(BackupRetention.isBackupFileName("20261201_060000_001.backup.txt"));
        assertFalse(BackupRetention.isBackupFileName("20261201_060000_001.csv"));
        assertFalse(BackupRetention.isBackupFileName("my20261201_060000_001.backup"));
        assertFalse(BackupRetention.isBackupFileName(null));
    }

    @Test
    public void should_select_the_oldest_beyond_the_count() {
        List<String> names = Arrays.asList(B3, B1, B4, B2);
        assertEquals(Arrays.asList(B2, B1), BackupRetention.namesToDelete(names, 2));
        assertEquals(Collections.emptyList(), BackupRetention.namesToDelete(names, 4));
        assertEquals(Collections.emptyList(), BackupRetention.namesToDelete(names, 7));
        assertEquals(Arrays.asList(B3, B2, B1), BackupRetention.namesToDelete(names, 1));
    }

    @Test
    public void should_never_select_files_that_are_not_backups_or_anything_for_bad_counts() {
        List<String> names = Arrays.asList(B1, B2, "notes.txt", "photo.jpg", "x.backup");
        assertEquals(Collections.singletonList(B1), BackupRetention.namesToDelete(names, 1));
        assertEquals(Collections.emptyList(), BackupRetention.namesToDelete(names, 0));
        assertEquals(Collections.emptyList(), BackupRetention.namesToDelete(names, -3));
    }

    @Test
    public void should_prune_a_folder_and_leave_other_files() throws Exception {
        for (String name : new String[]{B1, B2, B3, B4, "notes.txt", "20261205_060000_000.csv"}) {
            assertTrue(new File(folder.getRoot(), name).createNewFile());
        }
        assertEquals(2, BackupRetention.pruneFolder(folder.getRoot(), 2));
        List<String> left = Arrays.asList(folder.getRoot().list());
        assertFalse(left.contains(B1));
        assertFalse(left.contains(B2));
        assertTrue(left.contains(B3));
        assertTrue(left.contains(B4));
        assertTrue(left.contains("notes.txt"));
        assertTrue(left.contains("20261205_060000_000.csv"));
    }

    @Test
    public void should_not_fail_for_a_missing_folder() {
        assertEquals(0, BackupRetention.pruneFolder(new File(folder.getRoot(), "none"), 3));
        assertEquals(0, BackupRetention.pruneFolder(null, 3));
    }

    @Test
    public void should_accept_only_positive_whole_numbers() {
        assertEquals(7, BackupRetention.parseKeepCount("7"));
        assertEquals(1, BackupRetention.parseKeepCount(" 1 "));
        assertEquals(30, BackupRetention.parseKeepCount("030"));
        assertEquals(-1, BackupRetention.parseKeepCount(""));
        assertEquals(-1, BackupRetention.parseKeepCount("   "));
        assertEquals(-1, BackupRetention.parseKeepCount(null));
        assertEquals(-1, BackupRetention.parseKeepCount("0"));
        assertEquals(-1, BackupRetention.parseKeepCount("-5"));
        assertEquals(-1, BackupRetention.parseKeepCount("+5"));
        assertEquals(-1, BackupRetention.parseKeepCount("2.5"));
        assertEquals(-1, BackupRetention.parseKeepCount("abc"));
        assertEquals(-1, BackupRetention.parseKeepCount("99999999999999999999"));
        assertEquals(9999, BackupRetention.parseKeepCount("9999"));
        assertEquals(-1, BackupRetention.parseKeepCount("10000"));
    }

    @Test
    public void should_fall_back_to_the_default_for_a_broken_stored_value() {
        assertEquals(7, BackupRetention.sanitizeKeepCount(-1));
        assertEquals(7, BackupRetention.sanitizeKeepCount(0));
        assertEquals(7, BackupRetention.sanitizeKeepCount(Integer.MAX_VALUE));
        assertEquals(3, BackupRetention.sanitizeKeepCount(3));
    }
}
