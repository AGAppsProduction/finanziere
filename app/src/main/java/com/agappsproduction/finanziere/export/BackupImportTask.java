/*
 * Copyright (c) 2011 Denis Solonenko.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the GNU Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.gnu.org/licenses/old-licenses/gpl-2.0.html
 */

package com.agappsproduction.finanziere.export;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Context;
import android.net.Uri;

import com.agappsproduction.finanziere.R;
import com.agappsproduction.finanziere.backup.DatabaseImport;
import com.agappsproduction.finanziere.db.DatabaseAdapter;

/**
 * Created by IntelliJ IDEA.
 * User: Denis Solonenko
 * Date: 11/9/11 2:21 AM
 */
public class BackupImportTask extends ImportExportAsyncTask {

    public BackupImportTask(final Activity activity, ProgressDialog dialog) {
        super(activity, dialog);
    }

    @Override
    protected Object work(Context context, DatabaseAdapter db, String... params) throws Exception {
        if (params[0].startsWith("content://")) {
            // a file chosen with the system file picker (Drive, Downloads, ...)
            try (java.io.InputStream in = context.getContentResolver().openInputStream(Uri.parse(params[0]))) {
                if (in == null) {
                    throw new java.io.IOException("Cannot open " + params[0]);
                }
                new DatabaseImport(context, db, in).importDatabase();
            }
        } else {
            DatabaseImport.createFromFileBackup(context, db, params[0]).importDatabase();
        }
        return true;
    }

    @Override
    protected String getSuccessMessage(Object result) {
        return context.getString(R.string.restore_database_success);
    }

}
