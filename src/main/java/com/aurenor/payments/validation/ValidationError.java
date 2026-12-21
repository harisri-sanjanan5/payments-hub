package com.aurenor.payments.validation;

/**
 * A validation failure, expressed with an ISO 20022 ExternalStatusReason1Code so that
 * the same code can be returned to the customer in a pain.002 / pacs.002 status report.
 */
public record ValidationError(String reasonCode, String field, String message) {

    /** AC01 IncorrectAccountNumber */
    public static final String INCORRECT_ACCOUNT_NUMBER = "AC01";
    /** AC04 ClosedAccountNumber */
    public static final String CLOSED_ACCOUNT = "AC04";
    /** AC06 BlockedAccount */
    public static final String BLOCKED_ACCOUNT = "AC06";
    /** AM02 NotAllowedAmount */
    public static final String NOT_ALLOWED_AMOUNT = "AM02";
    /** AM03 NotAllowedCurrency */
    public static final String NOT_ALLOWED_CURRENCY = "AM03";
    /** AM12 InvalidAmount */
    public static final String INVALID_AMOUNT = "AM12";
    /** CH16 ElementContentFormallyIncorrect */
    public static final String FORMALLY_INCORRECT = "CH16";
    /** DT01 InvalidDate */
    public static final String INVALID_DATE = "DT01";
    /** RC01 BankIdentifierIncorrect */
    public static final String BANK_IDENTIFIER_INCORRECT = "RC01";
}
