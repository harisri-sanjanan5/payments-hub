package com.aurenor.payments.domain.identifiers;

/**
 * ABA routing transit number checks.
 * The ninth digit is a check digit: 3(d1+d4+d7) + 7(d2+d5+d8) + (d3+d6+d9) must be divisible by 10.
 */
public final class AbaRoutingNumber {

    private static final int[] WEIGHTS = {3, 7, 1, 3, 7, 1, 3, 7, 1};

    private AbaRoutingNumber() {
    }

    public static boolean isValid(String value) {
        if (value == null || value.length() != 9) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 9; i++) {
            char c = value.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
            sum += (c - '0') * WEIGHTS[i];
        }
        return sum != 0 && sum % 10 == 0;
    }

    /** Computes the check digit for the first eight digits of a routing number. */
    public static int checkDigit(String firstEightDigits) {
        if (firstEightDigits == null || !firstEightDigits.matches("\\d{8}")) {
            throw new IllegalArgumentException("Expected exactly eight digits");
        }
        int sum = 0;
        for (int i = 0; i < 8; i++) {
            sum += (firstEightDigits.charAt(i) - '0') * WEIGHTS[i];
        }
        return (10 - (sum % 10)) % 10;
    }
}
