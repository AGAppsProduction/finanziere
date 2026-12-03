/*
 * Copyright (c) 2011 Denis Solonenko.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the GNU Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.gnu.org/licenses/old-licenses/gpl-2.0.html
 */

package com.agappsproduction.finanziere.activity;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.webkit.WebView;

import com.agappsproduction.finanziere.utils.MyPreferences;

/**
 * Created by IntelliJ IDEA.
 * User: Denis Solonenko
 * Date: 3/24/11 10:22 PM
 */
public class WebViewActivity extends Activity {

    public static final String FILENAME = "filename";
    public static final String URL = "url";

    private WebView webView;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(MyPreferences.switchLocale(base));
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        String url = getIntent().getStringExtra(URL);
        String fileName = getIntent().getStringExtra(FILENAME);
        if (fileName != null) {
            url = "file:///android_asset/" + fileName + ".htm";

        }
        webView.getSettings().setAllowFileAccess(false); // bundled assets still load
        webView.getSettings().setAllowContentAccess(false);
        webView.loadUrl(url);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        // embedded in the tabs of AboutActivity: closing only this child would leave the dialog open
        Activity parent = getParent();
        if (parent != null) {
            parent.finish();
        } else {
            super.onBackPressed();
        }
    }

}
