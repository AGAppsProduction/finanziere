/*
 * Copyright (c) 2011 Denis Solonenko.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the GNU Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.gnu.org/licenses/old-licenses/gpl-2.0.html
 */

package com.agappsproduction.finanziere.export.csv;

import android.content.Intent;
import com.agappsproduction.finanziere.activity.CsvExportActivity;
import com.agappsproduction.finanziere.filter.WhereFilter;
import com.agappsproduction.finanziere.model.Currency;
import com.agappsproduction.finanziere.utils.CurrencyCache;
import com.agappsproduction.finanziere.utils.CurrencyExportPreferences;

import java.text.NumberFormat;

/**
 * Created by IntelliJ IDEA.
 * User: Denis Solonenko
 * Date: 7/10/11 7:29 PM
 */
public class CsvExportOptions {

    public final NumberFormat amountFormat;
    public final char fieldSeparator;
    public final boolean includeHeader;
    public final boolean exportSplits;
    public final WhereFilter filter;
    public final boolean writeUtfBom;

    public CsvExportOptions(Currency currency, char fieldSeparator, boolean includeHeader,
                            boolean exportSplits,
                            WhereFilter filter, boolean writeUtfBom) {
        this.filter = filter;
        this.amountFormat = CurrencyCache.createCurrencyFormat(currency);
        this.fieldSeparator = fieldSeparator;
        this.includeHeader = includeHeader;
        this.exportSplits = exportSplits;
        this.writeUtfBom = writeUtfBom;
    }

    public static CsvExportOptions fromIntent(Intent data) {
        WhereFilter filter = WhereFilter.fromIntent(data);
        Currency currency = CurrencyExportPreferences.fromIntent(data, "csv");
        char fieldSeparator = data.getCharExtra(CsvExportActivity.CSV_EXPORT_FIELD_SEPARATOR, ',');
        boolean includeHeader = data.getBooleanExtra(CsvExportActivity.CSV_EXPORT_INCLUDE_HEADER, true);
        boolean exportSplits = data.getBooleanExtra(CsvExportActivity.CSV_EXPORT_SPLITS, false);
        return new CsvExportOptions(currency, fieldSeparator, includeHeader, exportSplits, filter, true);
    }

}
