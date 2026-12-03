package com.agappsproduction.finanziere.report;

import java.util.List;
import java.util.Map;

import com.agappsproduction.finanziere.db.AbstractDbTest;
import com.agappsproduction.finanziere.filter.WhereFilter;
import com.agappsproduction.finanziere.graph.GraphUnit;
import com.agappsproduction.finanziere.model.Account;
import com.agappsproduction.finanziere.model.Category;
import com.agappsproduction.finanziere.model.Currency;
import com.agappsproduction.finanziere.test.AccountBuilder;
import com.agappsproduction.finanziere.test.CategoryBuilder;
import com.agappsproduction.finanziere.test.CurrencyBuilder;
import com.agappsproduction.finanziere.utils.CurrencyCache;

import static org.junit.Assert.*;

public abstract class AbstractReportTest extends AbstractDbTest {

    Currency c1;
    Currency c2;
    Account a1;
    Account a2;
    Account a3;
    Report report;
    Map<String, Category> categories;
    WhereFilter filter = WhereFilter.empty();

    @Override
    public void setUp() throws Exception {
        super.setUp();
        c1 = CurrencyBuilder.withDb(db).name("USD").title("Dollar").symbol("$").makeDefault().create();
        c2 = CurrencyBuilder.withDb(db).name("SGD").title("Singapore Dollar").symbol("S$").create();
        a1 = AccountBuilder.createDefault(db, c1);
        a2 = AccountBuilder.createDefault(db, c1);
        a3 = AccountBuilder.createDefault(db, c2);
        categories = CategoryBuilder.createDefaultHierarchy(db);
        report = createReport();
        CurrencyCache.initialize(db);
    }

    protected abstract Report createReport();

    List<GraphUnit> assertReportReturnsData() {
        return assertReportReturnsData(IncomeExpense.BOTH);
    }

    List<GraphUnit> assertReportReturnsData(IncomeExpense incomeExpense) {
        report.setIncomeExpense(incomeExpense);
        ReportData data = report.getReport(db, filter);
        assertNotNull(data);
        List<GraphUnit> units = data.units;
        assertNotNull(units);
        return units;
    }

    void assertName(GraphUnit unit, String name) {
        assertEquals(name, unit.name);
    }

    void assertIncome(GraphUnit u, long amount) {
        assertEquals(amount, u.getIncomeExpense().income.longValue());
    }

    void assertExpense(GraphUnit u, long amount) {
        assertEquals(amount, u.getIncomeExpense().expense.longValue());
    }

}
