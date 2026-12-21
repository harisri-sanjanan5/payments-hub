package com.aurenor.payments.iso20022;

/** Raised when an ISO 20022 message cannot be parsed or produced. */
public class Iso20022Exception extends RuntimeException {

    public Iso20022Exception(String message) {
        super(message);
    }

    public Iso20022Exception(String message, Throwable cause) {
        super(message, cause);
    }
}
