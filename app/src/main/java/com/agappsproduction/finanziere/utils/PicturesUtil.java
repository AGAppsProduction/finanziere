package com.agappsproduction.finanziere.utils;

import android.content.Context;
import android.os.Environment;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PicturesUtil {

    private static final SimpleDateFormat PICTURE_FILE_NAME_FORMAT = new SimpleDateFormat("yyyyMMddHHmmssSS", Locale.US);

    /**
     * New pictures live in the app-specific external folder: it needs no storage permission and is the only place
     * that is writable with scoped storage (Android 11+).
     */
    public static File picturesDir(Context context) {
        File dir = context.getExternalFilesDir("pictures");
        if (dir == null) {
            dir = new File(context.getFilesDir(), "pictures");
        }
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static File createEmptyImageFile(Context context) {
        String name;
        synchronized (PICTURE_FILE_NAME_FORMAT) {
            name = PICTURE_FILE_NAME_FORMAT.format(new Date()) + ".jpg";
        }
        return pictureFile(context, name, false);
    }

    /**
     * @param fallbackToLegacy also look for pictures attached by older versions, which stored them in
     *                         shared storage (financier/pictures and Pictures)
     */
    @SuppressWarnings("deprecation")
    public static File pictureFile(Context context, String pictureFileName, boolean fallbackToLegacy) {
        File file = new File(picturesDir(context), pictureFileName);
        if (fallbackToLegacy && !file.exists()) {
            File[] legacyDirs = {
                    new File(Environment.getExternalStorageDirectory(), "financier/pictures"),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            };
            for (File dir : legacyDirs) {
                File legacy = new File(dir, pictureFileName);
                if (legacy.exists()) {
                    return legacy;
                }
            }
        }
        return file;
    }

    public static void showImage(Context context, ImageView imageView, String pictureFileName) {
        if (pictureFileName == null || imageView == null) return;
        Glide.with(context)
                .load(PicturesUtil.pictureFile(context, pictureFileName, true))
                .transition(new DrawableTransitionOptions().crossFade())
                //.override(320, 320)
                .into(imageView);
    }
}
