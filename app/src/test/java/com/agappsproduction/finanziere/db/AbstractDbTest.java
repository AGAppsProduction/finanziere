package com.agappsproduction.finanziere.db;

import android.Manifest;
import android.app.Application;
import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowApplication;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import com.agappsproduction.finanziere.model.Account;
import com.agappsproduction.finanziere.model.Category;
import com.agappsproduction.finanziere.model.Transaction;
import com.agappsproduction.finanziere.test.DateTime;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
public abstract class AbstractDbTest {

    private DatabaseHelper dbHelper;
    protected DatabaseAdapter db;
    protected Context context;

    @Before
    public void setUp() throws Exception {

        Application application = ApplicationProvider.getApplicationContext();
        ShadowApplication app = Shadows.shadowOf(application);
        app.grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE);

        context = application;
        resetSingletons();
        // start every test from an empty database file
        context.deleteDatabase(Database.DATABASE_NAME);
        dbHelper = new DatabaseHelper(context);
        db = new TestDatabaseAdapter(context, dbHelper);
        db.open();
    }

    @After
    public void tearDown() {
        dbHelper.close();
        context.deleteDatabase(Database.DATABASE_NAME);
    }

    /**
     * AndroidAnnotations keeps @EBean singletons in static fields, so the first test's context and
     * database would otherwise leak into every later test of the JVM.
     */
    private static void resetSingletons() {
        CategoriesCache.INSTANCE.updateCache(new java.util.ArrayList<Category>());
        for (String name : new String[]{
                "com.agappsproduction.finanziere.db.DatabaseHelper_",
                "com.agappsproduction.finanziere.db.DatabaseAdapter_"}) {
            try {
                java.lang.reflect.Field f = Class.forName(name).getDeclaredField("instance_");
                f.setAccessible(true);
                f.set(null, null);
            } catch (ReflectiveOperationException ignored) {
                // generated class or field not present
            }
        }
    }

    protected Context getContext() {
        return context;
    }

    public void assertAccountTotal(Account account, long total) {
        Account a = db.getAccount(account.id);
        assertEquals("Account " + account.id + " total", total, a.totalAmount);
    }

    public void assertLastTransactionDate(Account account, DateTime dateTime) {
        Account a = db.getAccount(account.id);
        assertEquals("Account " + account.id + " last transaction date", dateTime.asLong(), a.lastTransactionDate);
    }

    public void assertFinalBalanceForAccount(Account account, long expectedBalance) {
        long balance = db.getLastRunningBalanceForAccount(account);
        assertEquals("Account " + account.id + " final balance", expectedBalance, balance);
    }

    public void assertAccountBalanceForTransaction(Transaction t, Account a, long expectedBalance) {
        long balance = db.getAccountBalanceForTransaction(a, t);
        assertEquals(expectedBalance, balance);
    }

    public void assertTransactionsCount(Account account, long expectedCount) {
        long count = DatabaseUtils.rawFetchLongValue(db,
                "select count(*) from transactions where from_account_id=?",
                new String[]{String.valueOf(account.id)});
        assertEquals("Transaction for account " + account.id, expectedCount, count);
    }

    public void assertCategory(String name, boolean isIncome, Category c) {
        assertEquals(name, c.title);
        assertEquals(isIncome, c.isIncome());
    }

    public static <T> Set<T> asSet(T... values) {
        return new HashSet<T>(Arrays.asList(values));
    }

}
