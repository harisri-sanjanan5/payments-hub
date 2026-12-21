package com.aurenor.payments.domain.identifiers;

/** ISO 13616 IBAN structural and MOD 97-10 check. */
public final class Iban {

    private Iban() {
    }

    public static boolean isValid(String value) {
        if (value == null) {
            return false;
        }
        String iban = value.replace(" ", "").toUpperCase();
        if (iban.length() < 15 || iban.length() > 34) {
            return false;
        }
        if (!iban.matches("[A-Z]{2}\\d{2}[A-Z0-9]+")) {
            return false;
        }
        String rearranged = iban.substring(4) + iban.substring(0, 4);
        int remainder = 0;
        for (int i = 0; i < rearranged.length(); i++) {
            char c = rearranged.charAt(i);
            int digitValue = Character.isDigit(c) ? c - '0' : c - 'A' + 10;
            remainder = digitValue > 9
                    ? (remainder * 100 + digitValue) % 97
                    : (remainder * 10 + digitValue) % 97;
        }
        return remainder == 1;
    }

    public static String countryCode(String value) {
        return value.replace(" ", "").substring(0, 2).toUpperCase();
    }
}
