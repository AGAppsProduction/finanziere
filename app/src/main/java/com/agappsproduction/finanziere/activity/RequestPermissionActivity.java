package com.agappsproduction.finanziere.activity;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.appcompat.widget.SwitchCompat;

import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;

import org.androidannotations.annotations.AfterViews;
import org.androidannotations.annotations.Click;
import org.androidannotations.annotations.EActivity;
import org.androidannotations.annotations.Extra;
import org.androidannotations.annotations.ViewById;

import com.agappsproduction.finanziere.BuildConfig;
import com.agappsproduction.finanziere.R;
import com.agappsproduction.finanziere.utils.MyPreferences;
import com.agappsproduction.finanziere.utils.NotificationSupport;

import static android.os.Build.VERSION.SDK_INT;
import static android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION;

@EActivity(R.layout.activity_request_permissions)
public class RequestPermissionActivity extends AppCompatActivity {

    @Extra("requestedPermission")
    String requestedPermission;

    @ViewById(R.id.toggleWriteStorageWrap)
    ViewGroup toggleWriteStorageWrap;

    @ViewById(R.id.toggleWriteStorage)
    SwitchCompat toggleWriteStorage;

    @ViewById(R.id.toggleGetAccountsWrap)
    ViewGroup toggleGetAccountsWrap;

    @ViewById(R.id.toggleGetAccounts)
    SwitchCompat toggleGetAccounts;

    @ViewById(R.id.toggleCameraWrap)
    ViewGroup toggleCameraWrap;

    @ViewById(R.id.toggleCamera)
    SwitchCompat toggleCamera;

    @ViewById(R.id.toggleNotifications)
    SwitchCompat toggleNotifications;

    @ViewById(R.id.toggleNotificationsWrap)
    ViewGroup toggleNotificationsWrap;

    private static final int NOTIFICATIONS_REQUEST = 1;

    ActivityResultLauncher<Intent> activityResultLauncher;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(MyPreferences.switchLocale(base));
    }

   /* @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if(SDK_INT >= 30) {
            activityResultLauncher = registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    new ActivityResultCallback<ActivityResult>() {
                        @Override
                        public void onActivityResult(ActivityResult result) {
                            checkAllFilesPermission();
                        }
                    });
        }
    }*/

    @AfterViews
    public void initViews() {
        checkPermissions();
        toggleWriteStorageWrap.setVisibility(View.GONE);
        toggleGetAccountsWrap.setVisibility(View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // the user may be coming back from the system notification settings
        checkNotifications();
    }

    /*private void checkAllFilesPermission() {
        enableToggle(!Environment.isExternalStorageManager(), toggleWriteStorage, toggleWriteStorageWrap);
    }*/

    private void checkPermissions() {
        //if(SDK_INT >= 30) {
        //    checkAllFilesPermission();
        //} else {
            disableToggleIfGranted(Manifest.permission.WRITE_EXTERNAL_STORAGE, toggleWriteStorage, toggleWriteStorageWrap);
        //}
        disableToggleIfGranted(Manifest.permission.GET_ACCOUNTS, toggleGetAccounts, toggleGetAccountsWrap);
        disableToggleIfGranted(Manifest.permission.CAMERA, toggleCamera, toggleCameraWrap);
        checkNotifications();
    }

    private void checkNotifications() {
        boolean enabled = NotificationSupport.areRemindersEnabled(this);
        toggleNotifications.setChecked(enabled);
        toggleNotifications.setEnabled(!enabled);
        if (enabled) {
            toggleNotificationsWrap.setBackgroundResource(0);
        }
    }

    private void disableToggleIfGranted(String permission, CompoundButton toggleButton, ViewGroup wrapLayout) {
        if (isGranted(permission)) {
            enableToggle(false, toggleButton, wrapLayout);
        } else if (permission.equals(requestedPermission)) {
            wrapLayout.setBackgroundResource(R.drawable.highlight_border);
        }
    }

    private void enableToggle(Boolean enable, CompoundButton toggleButton, ViewGroup wrapLayout) {
        toggleButton.setChecked(!enable);
        toggleButton.setEnabled(enable);
        wrapLayout.setBackgroundResource(0);
    }

    @Click(R.id.toggleWriteStorage)
    public void onGrantWriteStorage() {
        /*if(SDK_INT >= 30){
            Intent intent = new Intent(ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + BuildConfig.APPLICATION_ID));
            activityResultLauncher.launch(intent);
        } else {*/
            requestPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE, toggleWriteStorage);
        //}
    }

    @Click(R.id.toggleGetAccounts)
    public void onGrantGetAccounts() {
        requestPermission(Manifest.permission.GET_ACCOUNTS, toggleGetAccounts);
    }

    @Click(R.id.toggleCamera)
    public void onGrantCamera() {
        requestPermission(Manifest.permission.CAMERA, toggleCamera);
    }

    @Click(R.id.toggleNotifications)
    public void onGrantNotifications() {
        toggleNotifications.setChecked(false);
        if (SDK_INT >= Build.VERSION_CODES.TIRAMISU && NotificationSupport.needsPermission(this)) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATIONS_REQUEST);
        } else {
            // permission is there, but notifications are switched off in the system settings
            openNotificationSettings();
        }
    }

    private void openNotificationSettings() {
        Intent intent;
        if (SDK_INT >= Build.VERSION_CODES.O) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
        }
        startActivity(intent);
    }

    private void requestPermission(String permission, CompoundButton toggleButton) {
        toggleButton.setChecked(false);
        ActivityCompat.requestPermissions(this, new String[]{permission}, 0);
    }

    private boolean isGranted(String permission) {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        checkPermissions();
        // Android stops showing its dialog after repeated refusals, so send the user to the settings instead
        if (requestCode == NOTIFICATIONS_REQUEST && grantResults.length > 0
                && grantResults[0] != PackageManager.PERMISSION_GRANTED
                && !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)) {
            openNotificationSettings();
        }
    }

}
