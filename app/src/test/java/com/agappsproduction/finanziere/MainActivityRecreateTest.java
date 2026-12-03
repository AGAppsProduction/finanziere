package com.agappsproduction.finanziere;

import android.os.Looper;

import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class MainActivityRecreateTest {

    @Test
    public void should_survive_recreation_and_keep_the_selected_tab() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        idle();
        BottomNavigationView navigation = controller.get().findViewById(R.id.main_bottom_navigation);
        navigation.setSelectedItemId(R.id.main_page_budgets);
        idle();
        Object oldAdapter = pager(controller).getAdapter();

        // what a language, theme or font size change does
        controller.recreate();
        idle();

        assertNotNull(pager(controller).getAdapter());
        assertNotSame(oldAdapter, pager(controller).getAdapter());
        assertEquals(2, pager(controller).getCurrentItem());
        navigation = controller.get().findViewById(R.id.main_bottom_navigation);
        assertEquals(R.id.main_page_budgets, navigation.getSelectedItemId());
    }

    private static ViewPager2 pager(ActivityController<MainActivity> controller) {
        return controller.get().findViewById(R.id.mainViewPager);
    }

    private static void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }
}
