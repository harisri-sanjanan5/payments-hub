package com.aurenor.payments.domain;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * Immutable monetary amount. Amounts are always positive in a credit transfer;
 * direction is expressed by debtor and creditor, never by sign.
 */
public record Money(BigDecimal amount, Currency currency) {

    public Money {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
    }

    public static Money of(String amount, String currencyCode) {
        return new Money(new BigDecimal(amount), Currency.getInstance(currencyCode));
    }

    public static Money usd(String amount) {
        return of(amount, "USD");
    }

    public boolean isUsd() {
        return "USD".equals(currency.getCurrencyCode());
    }

    /** True when the amount carries more decimal places than the currency allows (e.g. 10.005 USD). */
    public boolean exceedsCurrencyPrecision() {
        return amount.stripTrailingZeros().scale() > currency.getDefaultFractionDigits();
    }

    /** Amount in minor units (cents for USD). Callers must check {@link #exceedsCurrencyPrecision()} first. */
    public long minorUnits() {
        return amount.movePointRight(currency.getDefaultFractionDigits()).longValueExact();
    }

    public boolean isGreaterThan(BigDecimal other) {
        return amount.compareTo(other) > 0;
    }

    public boolean isAtLeast(BigDecimal other) {
        return amount.compareTo(other) >= 0;
    }

    @Override
    public String toString() {
        return amount.toPlainString() + " " + currency.getCurrencyCode();
    }
}
