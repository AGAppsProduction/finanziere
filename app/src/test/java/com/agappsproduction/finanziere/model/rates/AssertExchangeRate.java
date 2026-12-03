package com.agappsproduction.finanziere.model.rates;

import com.agappsproduction.finanziere.db.AbstractDbTest;
import com.agappsproduction.finanziere.rates.ExchangeRate;
import com.agappsproduction.finanziere.test.DateTime;

import static org.junit.Assert.*;

public abstract class AssertExchangeRate extends AbstractDbTest {

    public static void assertRate(DateTime date, double rate, ExchangeRate r) {
        assertEquals(rate, r.rate, 0.00001d);
        assertEquals(date.atMidnight().asLong(), r.date);
    }

}
