package com.aurenor.payments.validation;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Hard limits applied at intake, before routing.
 *
 * @param maxSingleAmount     largest single payment accepted through the channel, in the payment currency
 * @param supportedCurrencies ISO 4217 codes the hub can settle
 * @param maxDaysInFuture     how far ahead a payment may be warehoused
 */
public record PaymentLimits(BigDecimal maxSingleAmount, Set<String> supportedCurrencies, int maxDaysInFuture) {

    public static PaymentLimits defaults() {
        return new PaymentLimits(
                new BigDecimal("50000000.00"),
                Set.of("USD", "EUR", "GBP", "CAD", "CHF", "JPY", "SGD", "AED"),
                365);
    }
}
