package com.agappsproduction.finanziere.service;

import org.junit.Test;

import static com.agappsproduction.finanziere.test.DateTime.date;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AutoBackupDueTest {

    private static final int SIX = 600;

    @Test
    public void should_be_due_when_todays_time_has_passed_without_a_backup_after_it() {
        long now = date(2026, 12, 9).at(7, 30, 0, 0).asLong();
        long yesterday = date(2026, 12, 8).at(6, 2, 0, 0).asLong();
        assertTrue(DailyAutoBackupScheduler.isBackupDue(SIX, now, yesterday));
    }

    @Test
    public void should_not_be_due_when_todays_backup_is_made() {
        long now = date(2026, 12, 9).at(10, 30, 0, 0).asLong();
        long today = date(2026, 12, 9).at(10, 2, 0, 0).asLong();
        assertFalse(DailyAutoBackupScheduler.isBackupDue(SIX, now, today));
    }

    @Test
    public void should_use_yesterdays_time_before_todays_time_is_reached() {
        long now = date(2026, 12, 9).at(5, 0, 0, 0).asLong();
        assertFalse(DailyAutoBackupScheduler.isBackupDue(SIX, now, date(2026, 12, 8).at(6, 5, 0, 0).asLong()));
        assertTrue(DailyAutoBackupScheduler.isBackupDue(SIX, now, date(2026, 12, 7).at(6, 5, 0, 0).asLong()));
    }

    @Test
    public void should_not_try_again_within_an_hour_of_an_attempt() {
        long now = date(2026, 12, 9).at(10, 0, 0, 0).asLong();
        assertTrue(DailyAutoBackupScheduler.mayTryAgain(now, 0));
        assertFalse(DailyAutoBackupScheduler.mayTryAgain(now, now - 30 * 60 * 1000L));
        assertTrue(DailyAutoBackupScheduler.mayTryAgain(now, now - 61 * 60 * 1000L));
        assertTrue(DailyAutoBackupScheduler.mayTryAgain(now, now + 5 * 60 * 1000L));
    }

    @Test
    public void should_not_be_due_when_no_backup_was_ever_recorded() {
        assertFalse(DailyAutoBackupScheduler.isBackupDue(SIX, date(2026, 12, 9).at(12, 0, 0, 0).asLong(), 0));
    }

    @Test
    public void should_retry_a_failed_drive_upload_a_limited_number_of_times() {
        assertTrue(DailyAutoBackupScheduler.mayRetryDriveUpload(1));
        assertTrue(DailyAutoBackupScheduler.mayRetryDriveUpload(DailyAutoBackupScheduler.MAX_DRIVE_ATTEMPTS - 1));
        assertFalse(DailyAutoBackupScheduler.mayRetryDriveUpload(DailyAutoBackupScheduler.MAX_DRIVE_ATTEMPTS));
    }
}
