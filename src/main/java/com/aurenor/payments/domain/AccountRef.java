package com.aurenor.payments.domain;

/**
 * Identifies an account and the institution that services it.
 * Domestic accounts use account number + ABA routing number; international
 * accounts use an IBAN (or local account number) + BIC.
 */
public record AccountRef(String accountNumber, String iban, String routingNumber, String bic) {

    public static AccountRef domestic(String accountNumber, String routingNumber) {
        return new AccountRef(accountNumber, null, routingNumber, null);
    }

    public static AccountRef international(String iban, String bic) {
        return new AccountRef(null, iban, null, bic);
    }

    public boolean hasIban() {
        return iban != null && !iban.isBlank();
    }

    public boolean hasRoutingNumber() {
        return routingNumber != null && !routingNumber.isBlank();
    }

    public boolean hasBic() {
        return bic != null && !bic.isBlank();
    }

    /** The identifier presented to downstream systems: IBAN when present, otherwise the account number. */
    public String primaryIdentifier() {
        return hasIban() ? iban : accountNumber;
    }

    /** Masks all but the last four characters, for logs and audit entries. */
    public String masked() {
        String id = primaryIdentifier();
        if (id == null || id.length() <= 4) {
            return "****";
        }
        return "*".repeat(id.length() - 4) + id.substring(id.length() - 4);
    }
}
