package com.agappsproduction.finanziere.export.drive;

import android.content.Intent;

/**
 * Posted when Google Drive needs the user's consent before the operation can continue.
 * {@link #intent} is the consent screen to launch, {@link #resumeRestore} tells which
 * operation to retry once the user has granted access.
 */
public class DriveAuthRequired {

    public final Intent intent;
    public final boolean resumeRestore;

    public DriveAuthRequired(Intent intent, boolean resumeRestore) {
        this.intent = intent;
        this.resumeRestore = resumeRestore;
    }

}
