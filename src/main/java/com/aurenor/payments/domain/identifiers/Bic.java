package com.aurenor.payments.domain.identifiers;

import java.util.regex.Pattern;

/** ISO 9362 Business Identifier Code (BIC8 or BIC11). */
public final class Bic {

    private static final Pattern FORMAT = Pattern.compile("[A-Z]{4}[A-Z]{2}[A-Z0-9]{2}([A-Z0-9]{3})?");

    private Bic() {
    }

    public static boolean isValid(String value) {
        return value != null && FORMAT.matcher(value).matches();
    }

    public static String countryCode(String bic) {
        return bic.substring(4, 6);
    }

    /** A second location-code character of '0' marks a test and training BIC. */
    public static boolean isTestBic(String bic) {
        return isValid(bic) && bic.charAt(7) == '0';
    }
}
