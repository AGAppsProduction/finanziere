package com.agappsproduction.finanziere.export;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Context;
import android.net.Uri;

import com.agappsproduction.finanziere.R;
import com.agappsproduction.finanziere.backup.SettingsBackup;
import com.agappsproduction.finanziere.db.DatabaseAdapter;
import com.agappsproduction.finanziere.service.DailyAutoBackupScheduler;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

/**
 * One-time backup or restore of the settings to or from the local backup folder (or a chosen file).
 * Never touches the data backups.
 */
public class SettingsLocalTask extends ImportExportAsyncTask {

    private final boolean restore;

    public SettingsLocalTask(Activity activity, ProgressDialog dialog, boolean restore) {
        super(activity, dialog);
        this.restore = restore;
    }

    @Override
    protected Object work(Context context, DatabaseAdapter db, String... params) throws Exception {
        if (!restore) {
            return SettingsBackup.writeFile(context, Export.getBackupFolder(context)).getName();
        }
        byte[] content;
        if (params[0].startsWith("content://")) {
            try (InputStream in = context.getContentResolver().openInputStream(Uri.parse(params[0]))) {
                if (in == null) {
                    throw new IOException("Cannot open " + params[0]);
                }
                content = readAll(in);
            }
        } else {
            if (!SettingsBackup.isSettingsFileName(params[0])) {
                throw new IOException("Not a settings file");
            }
            content = java.nio.file.Files.readAllBytes(new File(Export.getBackupFolder(context), params[0]).toPath());
        }
        SettingsBackup.restore(context, content);
        DailyAutoBackupScheduler.scheduleNextAutoBackup(context);
        return Boolean.TRUE;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0 && out.size() < 1_000_000) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    @Override
    protected String getSuccessMessage(Object result) {
        return restore ? context.getString(R.string.restore_settings_success) : String.valueOf(result);
    }
}
