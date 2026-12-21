package com.aurenor.payments.iso20022;

/**
 * Aurenor Bank's identifiers as an instructing agent. All values are fictional:
 * the routing number uses an unassigned ABA prefix and the BIC is a test BIC (location code ending in 0).
 */
public record BankIdentity(String name, String bic, String routingNumber) {

    public static BankIdentity aurenor() {
        return new BankIdentity("Aurenor Bank, N.A.", "AURNUS30XXX", "152073419");
    }
}
