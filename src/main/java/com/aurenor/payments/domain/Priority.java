package com.aurenor.payments.domain;

/** ISO 20022 instruction priority (Priority2Code). */
public enum Priority {
    NORM,
    HIGH;

    public static Priority fromIso(String code) {
        if (code == null || code.isBlank()) {
            return NORM;
        }
        return valueOf(code.trim().toUpperCase());
    }
}
