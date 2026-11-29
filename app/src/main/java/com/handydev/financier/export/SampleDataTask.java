package com.handydev.financier.export;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Context;

import com.handydev.financier.R;
import com.handydev.financier.db.DatabaseAdapter;

/** Loads the sample accounts and transactions in the background. */
public class SampleDataTask extends ImportExportAsyncTask {

    public SampleDataTask(Activity activity, ProgressDialog dialog) {
        super(activity, dialog);
    }

    @Override
    protected Object work(Context context, DatabaseAdapter db, String... params) {
        return SampleDataLoader.INSTANCE.load(db);
    }

    @Override
    protected String getSuccessMessage(Object result) {
        return context.getString(R.string.load_sample_data_success);
    }
}
