package com.agappsproduction.finanziere.activity;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Environment;

import androidx.core.content.ContextCompat;

import static android.os.Build.VERSION.SDK_INT;

public class RequestPermission {

    public static boolean isRequestingPermission(Context context, String permission) {
        if (!checkPermission(context, permission)) {
            RequestPermissionActivity_.intent(context).requestedPermission(permission).start();
            return true;
        }
        return false;
    }

    public static boolean checkPermission(Context ctx, String permission) {
        // Files are kept in the app's own storage and Google accounts come from Google Sign-In,
        // so these legacy permissions are not needed (and cannot be granted on recent Android).
        if (Manifest.permission.WRITE_EXTERNAL_STORAGE.equals(permission)
                || Manifest.permission.READ_EXTERNAL_STORAGE.equals(permission)
                || Manifest.permission.GET_ACCOUNTS.equals(permission)) {
            return true;
        }
        return ContextCompat.checkSelfPermission(ctx, permission) == PackageManager.PERMISSION_GRANTED;
    }

    static boolean isRequestingPermissions(Context context, String... permissions) {
        for (String permission : permissions) {
            if (isRequestingPermission(context, permission)) return true;
        }
        return false;
    }

}
