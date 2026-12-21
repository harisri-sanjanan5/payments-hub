package com.aurenor.payments.application;

/** An action was refused by a control (e.g. maker-checker, agent restrictions). */
public class PolicyViolationException extends RuntimeException {

    public PolicyViolationException(String message) {
        super(message);
    }
}
