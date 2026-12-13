/*******************************************************************************
 * Copyright (c) 2010 Denis Solonenko.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the GNU Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.gnu.org/licenses/old-licenses/gpl-2.0.html
 * <p/>
 * Contributors:
 * Denis Solonenko - initial API and implementation
 ******************************************************************************/
package com.agappsproduction.finanziere.service;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import static android.app.PendingIntent.FLAG_CANCEL_CURRENT;
import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;
import androidx.core.app.NotificationCompat;
import android.util.Log;
import java.util.Date;
import com.agappsproduction.finanziere.R;
import com.agappsproduction.finanziere.activity.AbstractTransactionActivity;
import com.agappsproduction.finanziere.activity.AccountWidget;
import com.agappsproduction.finanziere.activity.MassOpActivity;
import com.agappsproduction.finanziere.backup.DatabaseExport;
import com.agappsproduction.finanziere.blotter.BlotterFilter;
import com.agappsproduction.finanziere.db.DatabaseAdapter;
import com.agappsproduction.finanziere.export.Export;
import com.agappsproduction.finanziere.filter.WhereFilter;
import com.agappsproduction.finanziere.model.Transaction;
import com.agappsproduction.finanziere.model.TransactionInfo;
import com.agappsproduction.finanziere.model.TransactionStatus;
import com.agappsproduction.finanziere.recur.NotificationOptions;
import static com.agappsproduction.finanziere.service.DailyAutoBackupScheduler.scheduleNextAutoBackup;
import com.agappsproduction.finanziere.utils.MyPreferences;

public class FinancierService extends JobIntentService {

    private static final String TAG = "FinancierService";
    public static final int JOB_ID = 1000;

    public static final String ACTION_SCHEDULE_ALL = "com.agappsproduction.finanziere.SCHEDULE_ALL";
    public static final String ACTION_SCHEDULE_ONE = "com.agappsproduction.finanziere.SCHEDULE_ONE";
    public static final String ACTION_SCHEDULE_AUTO_BACKUP = "com.agappsproduction.finanziere.ACTION_SCHEDULE_AUTO_BACKUP";
    public static final String ACTION_AUTO_BACKUP = "com.agappsproduction.finanziere.ACTION_AUTO_BACKUP";

    public static final String ACTION_DRIVE_RETRY = "com.agappsproduction.finanziere.ACTION_DRIVE_RETRY";

    private static final int RESTORED_NOTIFICATION_ID = 0;

    private DatabaseAdapter db;
    private RecurrenceScheduler scheduler;

    public static void enqueueWork(Context context, Intent work) {
        enqueueWork(context, FinancierService.class, JOB_ID, work);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        db = new DatabaseAdapter(this);
        db.open();
        scheduler = new RecurrenceScheduler(db);
    }

    @Override
    public void onDestroy() {
        if (db != null) {
            db.close();
        }
        super.onDestroy();
    }

    @Override
    protected void onHandleWork(@NonNull Intent intent) {
        final String action = intent.getAction();
        if (action != null) {
            switch (action) {
                case ACTION_SCHEDULE_ALL:
                    scheduleAll();
                    break;
                case ACTION_SCHEDULE_ONE:
                    scheduleOne(intent);
                    break;
                case ACTION_SCHEDULE_AUTO_BACKUP:
                    scheduleNextAutoBackup(this);
                    break;
                case ACTION_AUTO_BACKUP:
                    doAutoBackup();
                    break;
                case ACTION_DRIVE_RETRY:
                    retryDriveUpload();
                    break;
            }
        }
    }

    private void scheduleAll() {
        int restoredTransactionsCount = scheduler.scheduleAll(this);
        if (restoredTransactionsCount > 0) {
            notifyUser(createRestoredNotification(restoredTransactionsCount), RESTORED_NOTIFICATION_ID);
        }
    }

    private void scheduleOne(Intent intent) {
        long scheduledTransactionId = intent.getLongExtra(RecurrenceScheduler.SCHEDULED_TRANSACTION_ID, -1);
        if (scheduledTransactionId > 0) {
            TransactionInfo transaction = scheduler.scheduleOne(this, scheduledTransactionId);
            if (transaction != null) {
                notifyUser(transaction);
                AccountWidget.updateWidgets(this);
            }
        }
    }

    private void doAutoBackup() {
        if (!MyPreferences.isAutoBackupEnabled(this)) {
            return; // turned off after the alarm was set
        }
        if (!DailyAutoBackupScheduler.isBackupDueNow(this)) {
            scheduleNextAutoBackup(this);
            return; // already made, e.g. when the app was opened before the postponed alarm
        }
        try {
            try {
                long t0 = System.currentTimeMillis();
                Log.e(TAG, "Auto-backup started at " + new Date());
                DatabaseExport export = new DatabaseExport(this, db.db(), true);
                String fileName = export.export();
                boolean successful = true;
                boolean driveUsed = MyPreferences.isGoogleDriveUploadAutoBackups(this);
                String driveError = null;
                if (MyPreferences.isGoogleDriveUploadAutoBackups(this)) {
                    try {
                        Export.uploadBackupFileToGoogleDrive(this, fileName);
                        MyPreferences.clearPendingDriveUpload(this);
                    } catch (Exception e) {
                        Log.e(TAG, "Unable to upload auto-backup to Google Drive", e);
                        MyPreferences.notifyAutobackupFailed(this, e);
                        driveError = String.valueOf(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
                        // the phone may have had no network while it was idle: repeat the upload a bit later
                        MyPreferences.setPendingDriveUpload(this, fileName, 1);
                        DailyAutoBackupScheduler.scheduleDriveRetry(this);
                        successful = false;
                    }
                }
                Log.e(TAG, "Auto-backup completed in " + (System.currentTimeMillis() - t0) + "ms");
                if (successful) {
                    MyPreferences.notifyAutobackupSucceeded(this);
                }
                MyPreferences.setLastAutoBackupSuccess(this, System.currentTimeMillis());
                MyPreferences.setLastAutoBackupResult(this, System.currentTimeMillis(), driveUsed, driveError);
            } catch (Exception e) {
                Log.e(TAG, "Auto-backup unsuccessful", e);
                MyPreferences.notifyAutobackupFailed(this, e);
            }
        } finally {
            scheduleNextAutoBackup(this);
        }
    }

    private void retryDriveUpload() {
        String fileName = MyPreferences.getPendingDriveUpload(this);
        if (fileName == null) {
            return;
        }
        int attempts = MyPreferences.getPendingDriveUploadAttempts(this);
        if (!MyPreferences.isAutoBackupEnabled(this) || !MyPreferences.isGoogleDriveUploadAutoBackups(this)
                || !Export.getBackupFile(this, fileName).exists()) {
            MyPreferences.clearPendingDriveUpload(this);
            return;
        }
        try {
            Export.uploadBackupFileToGoogleDrive(this, fileName);
            MyPreferences.clearPendingDriveUpload(this);
            MyPreferences.setLastAutoBackupDriveResult(this, null);
            MyPreferences.notifyAutobackupSucceeded(this);
            Log.i(TAG, "Auto-backup uploaded to Google Drive on retry " + (attempts + 1));
        } catch (Exception e) {
            Log.e(TAG, "Retry of the Google Drive upload failed", e);
            MyPreferences.notifyAutobackupFailed(this, e);
            MyPreferences.setLastAutoBackupDriveResult(this, e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            if (DailyAutoBackupScheduler.mayRetryDriveUpload(attempts + 1)) {
                MyPreferences.setPendingDriveUpload(this, fileName, attempts + 1);
                DailyAutoBackupScheduler.scheduleDriveRetry(this);
            } else {
                MyPreferences.clearPendingDriveUpload(this);
            }
        }
    }

    private void notifyUser(TransactionInfo transaction) {
        Notification notification = createScheduledNotification(transaction);
        notifyUser(notification, (int) transaction.id);
    }

    private void notifyUser(Notification notification, int id) {
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.notify(id, notification);
    }

    private Notification createRestoredNotification(int count) {
        long when = System.currentTimeMillis();
        String text = getString(R.string.scheduled_transactions_have_been_restored, count);
        String contentTitle = getString(R.string.scheduled_transactions_restored);

        Intent notificationIntent = new Intent(this, MassOpActivity.class);
        WhereFilter filter = new WhereFilter("");
        filter.eq(BlotterFilter.STATUS, TransactionStatus.RS.name());
        filter.toIntent(notificationIntent);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, "restored")
                .setContentIntent(contentIntent)
                .setSmallIcon(R.drawable.notification_icon_transaction)
                .setWhen(when)
                .setTicker(text)
                .setContentText(text)
                .setContentTitle(contentTitle)
                .setAutoCancel(true)
                .setDefaults(Notification.DEFAULT_ALL)
                .build();
    }

    private Notification createScheduledNotification(TransactionInfo t) {
        String tickerText = t.getNotificationTickerText(this);
        String contentTitle = t.getNotificationContentTitle(this);
        String text = t.getNotificationContentText(this);

        return generateNotification(t, tickerText, contentTitle, text);
    }

    private Notification generateNotification(TransactionInfo t, String tickerText, String contentTitle, String text) {
        Intent notificationIntent = new Intent(this, t.getActivity());
        notificationIntent.putExtra(AbstractTransactionActivity.TRAN_ID_EXTRA, t.id);
        PendingIntent contentIntent = PendingIntent.getActivity(this, (int) t.id, notificationIntent, FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE); /* https://stackoverflow.com/a/3730394/365675 */

        Notification notification = new NotificationCompat.Builder(this, "transactions")
                .setContentIntent(contentIntent)
                .setSmallIcon(t.getNotificationIcon())
                .setWhen(System.currentTimeMillis())
                .setTicker(tickerText)
                .setContentText(text)
                .setContentTitle(contentTitle)
                .setAutoCancel(true)
                .build();

        applyNotificationOptions(notification, t.notificationOptions);

        return notification;
    }

    private void applyNotificationOptions(Notification notification, String notificationOptions) {
        if (notificationOptions == null) {
            notification.defaults = Notification.DEFAULT_ALL;
        } else {
            NotificationOptions options = NotificationOptions.parse(notificationOptions);
            options.apply(notification);
        }
    }

}
