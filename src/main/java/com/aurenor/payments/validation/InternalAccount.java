package com.aurenor.payments.validation;

/** An Aurenor Bank deposit account, as known to the account directory. */
public record InternalAccount(String accountNumber, String holderName, Status status, String currency) {

    public enum Status { ACTIVE, CLOSED, BLOCKED }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }
}
