package com.aurenor.payments.domain;

import java.util.Objects;

/**
 * A debtor or creditor: the legal name used for screening and the country of residence
 * (ISO 3166-1 alpha-2).
 */
public record Party(String name, String country) {

    public Party {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Party name must not be blank");
        }
        country = country == null ? "US" : country.trim().toUpperCase();
    }

    public boolean isDomestic() {
        return "US".equals(country);
    }
}
