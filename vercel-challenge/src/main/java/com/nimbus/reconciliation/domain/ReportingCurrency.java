package com.nimbus.reconciliation.domain;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;

/**
 * Discrepancy reports and reconciliation summaries are always expressed in USD.
 */
public final class ReportingCurrency {

    public static final CurrencyCode CODE = CurrencyCode.USD;

    private ReportingCurrency() {
    }
}
