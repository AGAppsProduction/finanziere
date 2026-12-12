package com.agappsproduction.finanziere.utils;

import android.content.Context;
import android.text.format.DateUtils;

import androidx.preference.PreferenceManager;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

@RunWith(RobolectricTestRunner.class)
public class UiLanguageTest {

    private Locale original;

    @Before
    public void rememberLocale() {
        original = Locale.getDefault();
    }

    @After
    public void restoreLocale() {
        Locale.setDefault(original);
    }

    @Test
    public void should_parse_language_preference() {
        assertNull(MyPreferences.parseLocale("default"));
        assertNull(MyPreferences.parseLocale(null));
        assertEquals(new Locale("ru"), MyPreferences.parseLocale("ru"));
        assertEquals(new Locale("pt", "BR"), MyPreferences.parseLocale("pt-BR"));
    }

    @Test
    public void should_format_dates_in_app_language_even_when_system_locale_was_restored() {
        Context context = ApplicationProvider.getApplicationContext();
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString("ui_language", "ru").commit();
        long time = 1765481640000L; // 11 Dec 2025
        int flags = DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH | DateUtils.FORMAT_SHOW_WEEKDAY;

        Locale.setDefault(Locale.GERMANY); // what Android does on a configuration change
        String german = DateUtils.formatDateTime(context, time, flags);
        Locale.setDefault(Locale.GERMANY);
        String app = MyPreferences.formatDateTime(context, time, flags);

        assertNotEquals(german, app);
        assertEquals(new Locale("ru"), Locale.getDefault());
        Locale.setDefault(new Locale("ru"));
        assertEquals(DateUtils.formatDateTime(context, time, flags), app);
    }
}
