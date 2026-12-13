/*
 * Copyright (c) 2011 Denis Solonenko.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the GNU Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.gnu.org/licenses/old-licenses/gpl-2.0.html
 */

package com.agappsproduction.finanziere.service;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import androidx.core.app.AlarmManagerCompat;

import java.util.Calendar;
import java.util.Date;

import com.agappsproduction.finanziere.activity.ScheduledAlarmReceiver;
import com.agappsproduction.finanziere.utils.MyPreferences;

/**
 * Created by IntelliJ IDEA.
 * User: Denis Solonenko
 * Date: 12/16/11 12:54 AM
 */
public class DailyAutoBackupScheduler {

    private static final long ATTEMPT_PAUSE_MS = 60 * 60 * 1000L;
    static final long DRIVE_RETRY_DELAY_MS = 20 * 60 * 1000L;
    static final int MAX_DRIVE_ATTEMPTS = 6;

    private final int hh;
    private final int mm;
    private final long now;

    public static void scheduleNextAutoBackup(Context context) {
        if (MyPreferences.isAutoBackupEnabled(context)) {
            int hhmm = MyPreferences.getAutoBackupTime(context);
            int hh = hhmm/100;
            int mm = hhmm - 100*hh;
            new DailyAutoBackupScheduler(hh, mm, System.currentTimeMillis()).scheduleBackup(context);
        } else {
            cancelAutoBackup(context);
        }
    }

    /**
     * Runs the backup right away when the daily alarm was postponed so far that today's backup is still missing
     * (for example by the battery saver or app standby).
     */
    public static void backupNowIfMissed(Context context) {
        if (!MyPreferences.isAutoBackupEnabled(context)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (isBackupDue(MyPreferences.getAutoBackupTime(context), now, MyPreferences.getLastAutoBackupSuccess(context))
                && mayTryAgain(now, MyPreferences.getLastAutoBackupAttempt(context))) {
            MyPreferences.setLastAutoBackupAttempt(context, now);
            Intent serviceIntent = new Intent(FinancierService.ACTION_AUTO_BACKUP, null, context, FinancierService.class);
            FinancierService.enqueueWork(context, serviceIntent);
        }
        retryDriveUploadIfPending(context);
    }

    /**
     * Repeats a failed Google Drive upload of the latest automatic backup, for example when the phone had no
     * network while it was idle, from the app start too.
     */
    public static void retryDriveUploadIfPending(Context context) {
        if (MyPreferences.getPendingDriveUpload(context) == null) {
            return;
        }
        Intent serviceIntent = new Intent(FinancierService.ACTION_DRIVE_RETRY, null, context, FinancierService.class);
        FinancierService.enqueueWork(context, serviceIntent);
    }

    /**
     * @return true when a failed upload that has been tried {@code attempts} times may be tried once more
     */
    static boolean mayRetryDriveUpload(int attempts) {
        return attempts < MAX_DRIVE_ATTEMPTS;
    }

    public static void scheduleDriveRetry(Context context) {
        AlarmManager service = (AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        AlarmManagerCompat.setAndAllowWhileIdle(service, AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + DRIVE_RETRY_DELAY_MS, createDriveRetryIntent(context));
    }

    private static PendingIntent createDriveRetryIntent(Context context) {
        Intent intent = new Intent("com.agappsproduction.finanziere.DRIVE_RETRY");
        intent.setClass(context, ScheduledAlarmReceiver.class);
        return PendingIntent.getBroadcast(context, -101, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /**
     * A failing catch-up backup is not retried more than once an hour, however often the app is opened.
     */
    static boolean mayTryAgain(long now, long lastAttempt) {
        return lastAttempt <= 0 || now - lastAttempt >= ATTEMPT_PAUSE_MS || now < lastAttempt;
    }

    /**
     * The alarm always runs the backup unless one has already been made for the latest scheduled time.
     */
    public static boolean isBackupDueNow(Context context) {
        long last = MyPreferences.getLastAutoBackupSuccess(context);
        return last <= 0 || isBackupDue(MyPreferences.getAutoBackupTime(context), System.currentTimeMillis(), last);
    }

    /**
     * @param hhmm      the backup time, e.g. 600 for 06:00
     * @param lastSuccess when the last automatic backup succeeded, 0 when unknown (the alarm will make it)
     * @return true when the latest scheduled time (today's, or yesterday's if it is not reached yet) has passed
     * without a successful automatic backup after it
     */
    static boolean isBackupDue(int hhmm, long now, long lastSuccess) {
        if (lastSuccess <= 0) {
            return false;
        }
        int hh = hhmm / 100;
        int mm = hhmm - 100 * hh;
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, hh);
        c.set(Calendar.MINUTE, mm);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() > now) {
            c.add(Calendar.DAY_OF_MONTH, -1);
        }
        return lastSuccess < c.getTimeInMillis();
    }

    /**
     * Removes the pending alarm, so that turning the auto-backup off really stops it.
     */
    public static void cancelAutoBackup(Context context) {
        AlarmManager service = (AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        service.cancel(createPendingIntent(context));
    }
    
    DailyAutoBackupScheduler(int hh, int mm, long now) {
        this.hh = hh;
        this.mm = mm;
        this.now = now;
    }

    private void scheduleBackup(Context context) {
        AlarmManager service = (AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = createPendingIntent(context);
        Date scheduledTime = getScheduledTime();
        // may also fire while the device is in Doze, unlike a plain set()
        AlarmManagerCompat.setAndAllowWhileIdle(service, AlarmManager.RTC_WAKEUP, scheduledTime.getTime(), pendingIntent);
        Log.i("Financier", "Next auto-backup scheduled at "+scheduledTime);
    }

    private static PendingIntent createPendingIntent(Context context) {
        Intent intent = new Intent("com.agappsproduction.finanziere.SCHEDULED_BACKUP");
        intent.setClass(context, ScheduledAlarmReceiver.class);
        return PendingIntent.getBroadcast(context, -100, intent, PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    Date getScheduledTime() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, hh);
        c.set(Calendar.MINUTE, mm);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() < now) {
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return c.getTime();
    }

}
