package com.aurenor.payments.ach;

/**
 * One Nacha entry detail record (credit).
 *
 * @param transactionCode     22 = checking credit, 32 = savings credit
 * @param receivingRouting    RDFI ABA routing number, nine digits including check digit
 * @param accountNumber       receiver's account at the RDFI (max 17)
 * @param amountCents         amount in cents
 * @param individualId        originator's reference for the receiver (max 15)
 * @param individualName      receiver name (max 22)
 */
public record AchEntry(String transactionCode, String receivingRouting, String accountNumber,
                       long amountCents, String individualId, String individualName) {

    public static final String CHECKING_CREDIT = "22";
    public static final String SAVINGS_CREDIT = "32";
}
